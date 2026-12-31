# This Source Code Form is subject to the terms of the Mozilla Public
# License, v. 2.0. If a copy of the MPL was not distributed with this
# file, You can obtain one at http://mozilla.org/MPL/2.0/.

import json
from pathlib import Path
import tempfile
import unittest
from unittest.mock import patch
import zipfile

from build_provenance import (
    apk_abis,
    parse_badging,
    parse_manifest_sdk,
    parse_signers,
    select_apk,
    select_debug_apk,
    verify_native_gecko,
    verify_apk,
    APK_OUTPUT_DIRECTORY,
    apk_output_directory,
    public_artifact_url,
    read_downloads,
)

SHA = "a" * 64
REV = "b" * 40
GECKO_URL = "https://firefox-ci-tc.services.mozilla.com/api/queue/v1/task/gecko-task/artifacts/public/build/target.apk"
TOOL_URL = "https://firefox-ci-tc.services.mozilla.com/api/queue/v1/task/tool-task/artifacts/public%2Fbuild%2Ftool.tar.zst"


class BuildProvenanceTest(unittest.TestCase):
    def test_apk_metadata_and_signer_are_parsed(self):
        actual = parse_badging(
            "package: name='com.overengineer.arfox' versionCode='5' versionName='162.0.2'\n"
            "sdkVersion:'26'\ntargetSdkVersion:'36'\n"
        )
        self.assertEqual(actual["package_id"], "com.overengineer.arfox")
        self.assertEqual(actual["version_name"], "162.0.2")
        self.assertEqual(actual["min_sdk"], "26")
        self.assertEqual(parse_signers("Verifies\nNumber of signers: 1\nSigner #1 certificate SHA-256 digest: " + SHA), [SHA])
        with self.assertRaises(ValueError):
            parse_signers("no signer")
        with self.assertRaises(ValueError):
            parse_badging("not an APK")

    def test_real_build_tools_37_min_field_and_legacy_alias(self):
        package = "package: name='com.overengineer.arfox' versionCode='1' versionName='1.0.2652'\n"
        # Extracted from an authentic Fenix ARM64 APK using Build-Tools 37.0.0.
        fields = "minSdkVersion:'26'\ntargetSdkVersion:'37'\n"
        result = parse_badging(package + fields)
        self.assertEqual((result["min_sdk"], result["target_sdk"]), ("26", "37"))
        self.assertEqual(parse_badging(package + fields.replace("minSdkVersion", "sdkVersion")), result)
        self.assertEqual(parse_badging(package + "sdkVersion:'26'\n" + fields), result)
        for bad in (
            "targetSdkVersion:'37'\n",
            "minSdkVersion:'26'\n",
            "minSdkVersion:'26'\nsdkVersion:'27'\ntargetSdkVersion:'37'\n",
            "minSdkVersion:'26'\nminSdkVersion:'26'\ntargetSdkVersion:'37'\n",
            "minSdkVersion:'26'\ntargetSdkVersion:'37'\ntargetSdkVersion:'37'\n",
            "minSdkVersion:'26'\ntargetSdkVersion:'preview'\n",
            "minSdkVersion:'37'\ntargetSdkVersion:'26'\n",
        ):
            with self.subTest(bad=bad), self.assertRaises(ValueError):
                parse_badging(package + bad)

    def test_actual_binary_manifest_sdk_formats_and_conflicts(self):
        # Exact attribute layout from aapt2 37.0.0 on the prior signed ARM64 Fenix build.
        modern = (
            "      E: uses-sdk (line=12)\n"
            "        A: http://schemas.android.com/apk/res/android:minSdkVersion(0x0101020c)=26\n"
            "        A: http://schemas.android.com/apk/res/android:targetSdkVersion(0x01010270)=37\n"
            "      E: uses-permission (line=16)\n"
        )
        legacy = (modern.replace("http://schemas.android.com/apk/res/android:", "android:")
                  .replace("=26", "=(type 0x10)0x1a").replace("=37", "=(type 0x10)0x25"))
        self.assertEqual(parse_manifest_sdk(modern), ("26", "37"))
        self.assertEqual(parse_manifest_sdk(legacy), ("26", "37"))
        for bad in (
            modern.replace("targetSdkVersion(0x01010270)=37", "name(0x01010003)=37"),
            modern.replace("minSdkVersion(0x0101020c)", "minSdkVersion(0x01010270)"),
            modern.replace("=37", '="preview"'),
            modern + modern,
        ):
            with self.subTest(bad=bad), self.assertRaises(ValueError):
                parse_manifest_sdk(bad)

    def test_actual_apksigner_37_single_signer_and_fail_closed(self):
        output = ("Verifies\nVerified using v2 scheme (APK Signature Scheme v2): true\n"
                  "Number of signers: 1\nV2 Signer: certificate SHA-256 digest: " + SHA + "\n")
        self.assertEqual(parse_signers(output), [SHA])
        for bad in (output.replace("Verifies", "DOES NOT VERIFY"),
                    output.replace("Number of signers: 1", "Number of signers: 2"),
                    output.replace(SHA, "1234"),
                    output + "V3 Signer: certificate SHA-256 digest: " + "c" * 64):
            with self.subTest(bad=bad), self.assertRaises(ValueError):
                parse_signers(bad)

    def test_exact_supported_abi_split_selection_never_uploads_other_splits(self):
        with tempfile.TemporaryDirectory() as directory:
            root = Path(directory)
            out = root / APK_OUTPUT_DIRECTORY
            out.mkdir(parents=True)
            (out / "fenix-x86_64-debug.apk").touch()
            with self.assertRaises(ValueError):
                select_debug_apk(root, "arm64-v8a")
            arm64 = out / "fenix-arm64-v8a-debug.apk"
            armv7 = out / "fenix-armeabi-v7a-debug.apk"
            arm64.touch()
            armv7.touch()
            self.assertEqual(select_debug_apk(root, "arm64-v8a"), arm64)
            self.assertEqual(select_debug_apk(root, "armeabi-v7a"), armv7)
            with self.assertRaises(ValueError):
                select_debug_apk(root, "x86_64")
            nested = out / "extra"
            nested.mkdir()
            (nested / arm64.name).touch()
            with self.assertRaises(ValueError):
                select_debug_apk(root, "arm64-v8a")

    def test_native_split_rejects_missing_gecko_or_wrong_elf(self):
        arm64_header = b"\x7fELF\x02\x01" + b"\x00" * 12 + (183).to_bytes(2, "little")
        armv7_header = b"\x7fELF\x01\x01" + b"\x00" * 12 + (40).to_bytes(2, "little")
        with tempfile.TemporaryDirectory() as directory:
            apk = Path(directory) / "fixture.apk"

            def fixture(abi, libraries):
                with zipfile.ZipFile(apk, "w") as archive:
                    for name, data in libraries.items():
                        archive.writestr(f"lib/{abi}/{name}", data)

            fixture("arm64-v8a", {"libxul.so": arm64_header, "libmozglue.so": arm64_header})
            self.assertEqual(verify_native_gecko(apk, "arm64-v8a"), ["arm64-v8a"])
            fixture("armeabi-v7a", {"libxul.so": armv7_header, "libmozglue.so": armv7_header})
            self.assertEqual(verify_native_gecko(apk, "armeabi-v7a"), ["armeabi-v7a"])
            for expected_abi, abi, libs in (
                ("arm64-v8a", "x86_64", {"libxul.so": arm64_header, "libmozglue.so": arm64_header}),
                ("arm64-v8a", "arm64-v8a", {"libmozglue.so": arm64_header}),
                ("arm64-v8a", "arm64-v8a", {"libxul.so": b"x" * 20, "libmozglue.so": arm64_header}),
                ("arm64-v8a", "arm64-v8a", {"libxul.so": arm64_header[:-2] + (62).to_bytes(2, "little"), "libmozglue.so": arm64_header}),
                ("armeabi-v7a", "armeabi-v7a", {"libxul.so": arm64_header, "libmozglue.so": armv7_header}),
                ("armeabi-v7a", "armeabi-v7a", {"libxul.so": armv7_header[:-2] + (183).to_bytes(2, "little"), "libmozglue.so": armv7_header}),
            ):
                with self.subTest(expected=expected_abi, abi=abi, libs=libs.keys()), self.assertRaises(ValueError):
                    fixture(abi, libs)
                    verify_native_gecko(apk, expected_abi)

    def test_complete_verifier_rejects_identity_sdk_and_signature_disagreement(self):
        badging = (
            "package: name='com.overengineer.arfox' versionCode='1' versionName='1.0.2652'\n"
            "minSdkVersion:'26'\ntargetSdkVersion:'37'\n"
            "application-debuggable\nnative-code: 'arm64-v8a'\n"
        )
        manifest = (
            "      E: uses-sdk (line=12)\n"
            "        A: http://schemas.android.com/apk/res/android:minSdkVersion(0x0101020c)=26\n"
            "        A: http://schemas.android.com/apk/res/android:targetSdkVersion(0x01010270)=37\n"
        )
        signer = "Verifies\nNumber of signers: 1\nV2 Signer: certificate SHA-256 digest: " + SHA + "\n"
        header = b"\x7fELF\x02\x01" + b"\x00" * 12 + (183).to_bytes(2, "little")
        with tempfile.TemporaryDirectory() as directory:
            root = Path(directory)
            apk = root / "fenix-arm64-v8a-debug.apk"
            with zipfile.ZipFile(apk, "w") as archive:
                for library in ("libxul.so", "libmozglue.so"):
                    archive.writestr(f"lib/arm64-v8a/{library}", header)

            def verify(outputs, minimum="26", target="37"):
                def tools(*args):
                    if args[2] == "badging":
                        return outputs[0]
                    if args[2] == "xmltree":
                        return outputs[1]
                    return outputs[2]
                with patch("build_provenance.command", side_effect=tools):
                    return verify_apk(apk, root, root, "arm64-v8a", minimum, target)

            record = verify((badging, manifest, signer))
            self.assertEqual(record["native_abis"], ["arm64-v8a"])
            self.assertEqual(record["signer_certificate_sha256"], [SHA])
            for changed_badging, changed_manifest, changed_signer, error in (
                (badging.replace("com.overengineer.arfox", "invalid.package"), manifest, signer, "package identity"),
                (badging.replace("application-debuggable\n", ""), manifest, signer, "debuggable"),
                (badging.replace("'arm64-v8a'", "'x86_64'"), manifest, signer, "native-code"),
                (badging, manifest.replace("=37", "=36"), signer, "SDK levels disagree"),
                (badging, manifest, signer.replace("Verifies", "DOES NOT VERIFY"), "did not verify"),
            ):
                with self.subTest(error=error), self.assertRaisesRegex(ValueError, error):
                    verify((changed_badging, changed_manifest, changed_signer))
            with self.assertRaisesRegex(ValueError, "configured Mozilla"):
                verify((badging, manifest, signer), target="36")

    def test_release_apk_selection_non_debuggable_and_expected_signer(self):
        with tempfile.TemporaryDirectory() as directory:
            root = Path(directory)
            release_out = root / apk_output_directory("release")
            release_out.mkdir(parents=True)
            arm64 = release_out / "fenix-arm64-v8a-release.apk"
            armv7 = release_out / "fenix-armeabi-v7a-release.apk"
            header64 = b"\x7fELF\x02\x01" + b"\x00" * 12 + (183).to_bytes(2, "little")
            with zipfile.ZipFile(arm64, "w") as archive:
                for library in ("libxul.so", "libmozglue.so"):
                    archive.writestr(f"lib/arm64-v8a/{library}", header64)
            armv7.touch()
            self.assertEqual(select_apk(root, "arm64-v8a", build_type="release"), arm64)
            self.assertEqual(select_apk(root, "armeabi-v7a", build_type="release"), armv7)

            badging = (
                "package: name='com.overengineer.arfox' versionCode='8' versionName='0.2.4'\n"
                "minSdkVersion:'26'\ntargetSdkVersion:'37'\nnative-code: 'arm64-v8a'\n"
            )
            manifest = (
                "      E: uses-sdk (line=12)\n"
                "        A: http://schemas.android.com/apk/res/android:minSdkVersion(0x0101020c)=26\n"
                "        A: http://schemas.android.com/apk/res/android:targetSdkVersion(0x01010270)=37\n"
            )
            signer = "Verifies\nNumber of signers: 1\nV2 Signer: certificate SHA-256 digest: " + SHA + "\n"

            def verify_rel(b_out, expected_signer=SHA):
                def tools(*args):
                    if args[2] == "badging":
                        return b_out
                    if args[2] == "xmltree":
                        return manifest
                    return signer
                with patch("build_provenance.command", side_effect=tools):
                    return verify_apk(
                        arm64, root, root, "arm64-v8a", "26", "37",
                        build_type="release", expected_signer_sha256=expected_signer,
                    )

            record = verify_rel(badging)
            self.assertFalse(record["debuggable"])
            self.assertEqual(record["signer_certificate_sha256"], [SHA])
            with self.assertRaisesRegex(ValueError, "must not be debuggable"):
                verify_rel(badging + "application-debuggable\n")
            with self.assertRaisesRegex(ValueError, "expected release key"):
                verify_rel(badging, expected_signer="c" * 64)

    def test_actual_zip_members_not_config_name_identify_native_abi(self):
        with tempfile.TemporaryDirectory() as directory:
            apk = Path(directory) / "fake.apk"
            with zipfile.ZipFile(apk, "w") as archive:
                archive.writestr("lib/arm64-v8a/libxul.so", "test")
                archive.writestr("lib/arm64-v8a/libmozglue.so", "test")
                archive.writestr("res/not-native.so", "test")
            self.assertEqual(apk_abis(apk), ["arm64-v8a"])

    def test_private_or_unexpected_artifact_urls_are_rejected(self):
        self.assertEqual(public_artifact_url(GECKO_URL), GECKO_URL)
        self.assertEqual(public_artifact_url(TOOL_URL), TOOL_URL)
        for url in (
            GECKO_URL + "?token=secret",
            GECKO_URL.replace("https://", "http://"),
            GECKO_URL.replace("/public/", "/private/"),
            TOOL_URL.replace("public%2F", "private%2F"),
            TOOL_URL.replace("build%2F", "%2E%2E%2F"),
            TOOL_URL.replace("%2F", "%252F"),
            GECKO_URL.replace("firefox-ci-tc.services.mozilla.com", "example.com"),
        ):
            with self.subTest(url=url), self.assertRaises(ValueError):
                public_artifact_url(url)

    def test_download_identity_and_source_revision_fail_closed(self):
        with tempfile.TemporaryDirectory() as directory:
            root = Path(directory)
            with self.assertRaises(ValueError):
                read_downloads(root, REV)
            toolchains = root / "toolchain-1.json"
            toolchains.write_text(json.dumps({TOOL_URL: {"sha256": SHA}}))
            gecko = root / "gecko-1.json"
            record = {
                "url": GECKO_URL, "task_id": "gecko-task", "sha256": SHA,
                "bytes": 123, "source_revision": REV,
            }
            gecko.write_text(json.dumps(record))
            self.assertEqual(read_downloads(root, REV)["gecko_artifacts"], [record])
            with self.assertRaisesRegex(ValueError, "configured source"):
                read_downloads(root, "c" * 40)
            (root / "toolchain-2.json").write_text(json.dumps({TOOL_URL: {"sha256": "c" * 64}}))
            with self.assertRaisesRegex(ValueError, "changed during"):
                read_downloads(root, REV)
