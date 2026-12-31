# This Source Code Form is subject to the terms of the Mozilla Public
# License, v. 2.0. If a copy of the MPL was not distributed with this
# file, You can obtain one at http://mozilla.org/MPL/2.0/.

import copy
import json
import subprocess
import sys
import tempfile
import unittest
from pathlib import Path

from verify_checkpoint import verify_checkpoint


def manifest():
    return {
        "kind": "pinned-debug",
        "fork_commit": "a" * 40,
        "overlay_base": "b" * 40,
        "upstream_commit": "b" * 40,
        "expected_native_abi": "arm64-v8a",
        "files": [{
            "path": "gradle/build/fenix-arm64-v8a-debug.apk",
            "bytes": 161000000,
            "sha256": "c" * 64,
            "package_id": "com.overengineer.arfox",
            "version_code": "1",
            "version_name": "test",
            "min_sdk": "28",
            "target_sdk": "37",
            "native_abis": ["arm64-v8a"],
            "signer_certificate_sha256": ["d" * 64],
        }],
    }


class CheckpointTests(unittest.TestCase):
    def test_matching_verified_records(self):
        pending = manifest()
        final = copy.deepcopy(pending)
        # Toolchain logs can acquire extra entries during tests; final provenance
        # still verifies them independently. Freeze the source/APK record.
        final["mozilla_downloads"] = {"toolchains": []}
        verify_checkpoint(pending, final)

    def test_source_and_mode_changes_are_rejected(self):
        for key, changed in (
            ("kind", "stable-candidate"), ("fork_commit", "e" * 40),
            ("overlay_base", "e" * 40), ("upstream_commit", "e" * 40),
            ("expected_native_abi", "x86_64"),
        ):
            with self.subTest(key=key):
                pending = manifest()
                final = copy.deepcopy(pending)
                final[key] = changed
                with self.assertRaises(ValueError):
                    verify_checkpoint(pending, final)
        stable = manifest()
        stable["kind"] = "stable-candidate"
        with self.assertRaisesRegex(ValueError, "Only pinned-debug or pinned-release"):
            verify_checkpoint(stable, stable)
        release_pending = manifest()
        release_pending["kind"] = "pinned-release"
        verify_checkpoint(release_pending, copy.deepcopy(release_pending))
        with self.assertRaisesRegex(ValueError, "source identities differ"):
            verify_checkpoint(manifest(), release_pending)

    def test_every_apk_record_difference_is_rejected(self):
        for key, changed in (
            ("path", "other.apk"), ("bytes", 1), ("sha256", "e" * 64),
            ("package_id", "other.package"), ("version_code", "2"),
            ("version_name", "other"), ("min_sdk", "29"), ("target_sdk", "36"),
            ("native_abis", ["x86_64"]), ("signer_certificate_sha256", ["e" * 64]),
        ):
            with self.subTest(key=key):
                pending = manifest()
                final = copy.deepcopy(pending)
                final["files"][0][key] = changed
                with self.assertRaisesRegex(ValueError, "APK identities differ"):
                    verify_checkpoint(pending, final)

    def test_malformed_or_ambiguous_records_are_rejected_even_if_equal(self):
        for files in (None, {}, [], [{}], [None], manifest()["files"] * 2):
            with self.subTest(files=files):
                bad = manifest()
                bad["files"] = files
                with self.assertRaisesRegex(ValueError, "one complete verified APK"):
                    verify_checkpoint(bad, bad)
        for key in ("fork_commit", "files"):
            with self.subTest(key=key):
                bad = manifest()
                del bad[key]
                with self.assertRaises(ValueError):
                    verify_checkpoint(bad, bad)

    def test_cli_fails_closed_on_missing_or_bad_json(self):
        script = Path(__file__).with_name("verify_checkpoint.py")
        with tempfile.TemporaryDirectory() as directory:
            pending = Path(directory) / "pending.json"
            final = Path(directory) / "final.json"
            pending.write_text(json.dumps(manifest()), encoding="utf-8")
            final.write_text(json.dumps(manifest()), encoding="utf-8")
            argv = [sys.executable, str(script), str(pending), str(final)]
            result = subprocess.run(argv, capture_output=True, text=True, timeout=10)
            self.assertEqual(result.returncode, 0, result.stderr)
            final.write_text("{", encoding="utf-8")
            result = subprocess.run(argv, capture_output=True, text=True, timeout=10)
            self.assertNotEqual(result.returncode, 0)
            self.assertIn("Checkpoint verification failed:", result.stderr)
            final.unlink()
            result = subprocess.run(argv, capture_output=True, text=True, timeout=10)
            self.assertNotEqual(result.returncode, 0)


if __name__ == "__main__":
    unittest.main()
