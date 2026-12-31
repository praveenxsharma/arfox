# This Source Code Form is subject to the terms of the Mozilla Public
# License, v. 2.0. If a copy of the MPL was not distributed with this
# file, You can obtain one at http://mozilla.org/MPL/2.0/.

"""Check the bounded build policy without weakening the focused JVM success gate."""

import os
import re
from pathlib import Path
import subprocess
import tempfile
import textwrap
import unittest


WORKFLOW = Path(__file__).resolve().parents[2] / ".github/workflows/build.yml"
JOB_TIMEOUT_MINUTES = 75
FOCUSED_STEP = "Run focused Arfox JVM regression tests"
POST_ASSEMBLY_TIMEOUTS = {
    "Record configured Android tools before tests": 3,
    "Verify test-pending APK identity and provenance": 5,
    "Upload test-pending APK (diagnostics only)": 5,
    "Stop idle Gradle daemons before tests": 1,
    FOCUSED_STEP: 30,
    "Record configured Android tools": 3,
    "Verify build identity and generate APK provenance": 5,
    "Upload APK": 5,
    "Upload reviewed stable overlay candidate": 5,
    "Clean up release signing keystore": 1,
}


class WorkflowTimeoutTests(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        text = WORKFLOW.read_text()
        header, step_text = text.split("\n    steps:\n", 1)
        cls.header = header
        cls.steps = {}
        for name, body in re.findall(
            r"^      - name: ([^\n]+)\n(.*?)(?=^      - name: |\Z)",
            step_text,
            flags=re.M | re.S,
        ):
            if name in cls.steps:
                raise AssertionError(f"Duplicate workflow step: {name}")
            cls.steps[name] = body

    def test_overall_job_timeout_is_exact_positive_integer(self):
        values = re.findall(r"^    timeout-minutes: (\d+)$", self.header, re.M)
        self.assertEqual([str(JOB_TIMEOUT_MINUTES)], values)
        self.assertGreater(JOB_TIMEOUT_MINUTES, POST_ASSEMBLY_TIMEOUTS[FOCUSED_STEP])

    def test_every_post_assembly_step_is_explicitly_bounded(self):
        names = list(self.steps)
        build = names.index("Build Fenix APK")
        self.assertEqual(list(POST_ASSEMBLY_TIMEOUTS), names[build + 1 :])
        for name, limit in POST_ASSEMBLY_TIMEOUTS.items():
            with self.subTest(step=name):
                actual = re.findall(r"^        timeout-minutes: (\d+)$", self.steps[name], re.M)
                self.assertEqual([str(limit)], actual)
                self.assertTrue(0 < limit <= JOB_TIMEOUT_MINUTES)

    def test_matrix_builds_arm64_and_armv7_with_arm64_tests(self):
        self.assertIn("fail-fast: false", self.header)
        self.assertIn("abi: arm64-v8a", self.header)
        self.assertIn("moz_target: aarch64", self.header)
        self.assertIn("run_tests: true", self.header)
        self.assertIn("abi: armeabi-v7a", self.header)
        self.assertIn("moz_target: arm-linux-androideabi", self.header)
        self.assertIn("run_tests: false", self.header)
        self.assertIn("ARFOX_EXPECTED_ABI: ${{ matrix.abi }}", self.header)
        self.assertIn("ARFOX_MOZ_TARGET: ${{ matrix.moz_target }}", self.header)
        self.assertIn("ac_add_options --target=$ARFOX_MOZ_TARGET", self.steps["Configure Android build"])

    def test_diagnostics_only_for_pinned_and_no_success_bypass(self):
        self.assertNotRegex(self.header, r"(?m)^    continue-on-error:")
        pending_names = list(POST_ASSEMBLY_TIMEOUTS)[:3]
        for name in pending_names:
            self.assertEqual(
                ["env.ARFOX_STABLE_RUN != 'true' && matrix.run_tests"],
                re.findall(r"^        if: (.+)$", self.steps[name], re.M),
            )
        self.assertEqual(
            ["env.ARFOX_STABLE_RUN != 'true' && matrix.run_tests"],
            re.findall(r"^        if: (.+)$", self.steps["Stop idle Gradle daemons before tests"], re.M),
        )
        self.assertEqual(
            ["matrix.run_tests"],
            re.findall(r"^        if: (.+)$", self.steps[FOCUSED_STEP], re.M),
        )
        for name in (
            "Record configured Android tools",
            "Verify build identity and generate APK provenance",
            "Upload APK",
        ):
            with self.subTest(step=name):
                self.assertNotRegex(self.steps[name], r"(?m)^        if:")
        self.assertEqual(
            ["env.ARFOX_STABLE_RUN == 'true' && matrix.abi == 'arm64-v8a'"],
            re.findall(r"^        if: (.+)$", self.steps["Upload reviewed stable overlay candidate"], re.M),
        )
        self.assertEqual(
            ["always()"],
            re.findall(r"^        if: (.+)$", self.steps["Clean up release signing keystore"], re.M),
        )
        self.assertIn("ARFOX_STORE_FILE_BASE64", self.steps["Prepare release signing keystore"])
        self.assertIn("Partial release signing secrets", self.steps["Prepare release signing keystore"])
        for name, body in self.steps.items():
            with self.subTest(step=name):
                self.assertNotRegex(body, r"(?m)^        (?:continue-on-error|background):")
        self.assertIn('exit "$test_status"', self.steps[FOCUSED_STEP])

    def test_daemon_maintenance_is_bounded_and_does_not_replace_tests(self):
        stop = self.steps["Stop idle Gradle daemons before tests"]
        gate = self.steps[FOCUSED_STEP]
        self.assertIn("timeout --signal=TERM --kill-after=5s 40s ./mach gradle --stop", stop)
        self.assertIn("mandatory tests still run", stop)
        self.assertLess(stop.index("--once before-stop"), stop.index("./mach gradle --stop"))
        self.assertLess(stop.index("./mach gradle --stop"), stop.index("--once after-stop"))
        self.assertIn('export MOZ_GRADLE_MAX_HEAP=""', gate)
        self.assertIn("-Pkotlin.daemon.jvmargs=-Xmx2g --max-workers=2", gate)
        self.assertIn("-Xmx3g -Xms512m", gate)
        self.assertIn("runner_resources.py", gate)
        self.assertIn("trap stop_sampler EXIT", gate)

    def test_gradle_stop_control_failure_is_advisory_only(self):
        step = self.steps["Stop idle Gradle daemons before tests"]
        script = textwrap.dedent(step.split("        run: |\n", 1)[1])
        with tempfile.TemporaryDirectory() as directory:
            fixture = Path(directory) / "mach"
            sampler = Path(directory) / "fork/tools/ci/runner_resources.py"
            sampler.parent.mkdir(parents=True)
            sampler.write_text("import sys\nprint(sys.argv[-1])\n")
            for code in (0, 17):
                with self.subTest(code=code):
                    fixture.write_text(f"#!/usr/bin/env bash\n[ \"$*\" = 'gradle --stop' ] || exit 31\nexit {code}\n")
                    fixture.chmod(0o700)
                    result = subprocess.run(
                        ["bash", "-e", "-o", "pipefail", "-c", script],
                        cwd=directory, text=True, capture_output=True, timeout=5,
                        env={**os.environ, "GITHUB_WORKSPACE": directory},
                    )
                    self.assertEqual(0, result.returncode, result.stderr)
                    self.assertIn("before-stop", result.stdout)
                    self.assertIn("after-stop", result.stdout)
                    if code:
                        self.assertIn("exited 17; mandatory tests still run", result.stdout)
                    else:
                        self.assertIn("Gradle daemon stop completed", result.stdout)

    def test_checkpoint_remains_before_hard_gate_and_canonical_upload_after(self):
        names = list(self.steps)
        pending = names.index("Upload test-pending APK (diagnostics only)")
        gate = names.index(FOCUSED_STEP)
        provenance = names.index("Verify build identity and generate APK provenance")
        canonical = names.index("Upload APK")
        stop = names.index("Stop idle Gradle daemons before tests")
        self.assertLess(pending, stop)
        self.assertLess(stop, gate)
        self.assertLess(gate, provenance)
        self.assertLess(provenance, canonical)
        pending_step = self.steps["Upload test-pending APK (diagnostics only)"]
        canonical_step = self.steps["Upload APK"]
        self.assertIn("name: ${{ env.ARFOX_APK_ARTIFACT_NAME }}-${{ matrix.abi }}-test-pending", pending_step)
        self.assertIn("${{ steps.pending_apk_provenance.outputs.apk_path }}", pending_step)
        self.assertIn("test-pending-build-provenance.json", pending_step)
        self.assertIn("retention-days: 1", pending_step)
        self.assertIn("name: ${{ env.ARFOX_APK_ARTIFACT_NAME }}-${{ matrix.abi }}\n", canonical_step)
        self.assertIn("${{ steps.apk_provenance.outputs.apk_path }}", canonical_step)
        self.assertIn("build-provenance.json", canonical_step)
        self.assertNotIn("test-pending", canonical_step)
        self.assertIn("tools/ci/verify_checkpoint.py", self.steps["Verify build identity and generate APK provenance"])


if __name__ == "__main__":
    unittest.main()
