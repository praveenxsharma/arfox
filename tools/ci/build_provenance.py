# This Source Code Form is subject to the terms of the Mozilla Public
# License, v. 2.0. If a copy of the MPL was not distributed with this
# file, You can obtain one at http://mozilla.org/MPL/2.0/.

"""Verify and record the identities of the actual APK and Mozilla inputs from this CI run."""

import argparse
import hashlib
import json
import os
import re
import subprocess
import zipfile
from pathlib import Path
from urllib.parse import unquote, urlsplit

from toolchain_lock import read_lock

SHA256 = re.compile(r"[0-9a-f]{64}\Z")
COMMIT = re.compile(r"[0-9a-f]{40}\Z")
GECKO_HOST = "firefox-ci-tc.services.mozilla.com"
TOOLTOOL_HOST = "tooltool.mozilla-releng.net"
EXPECTED_DEBUG_PACKAGE = "com.overengineer.arfox"
SUPPORTED_BUILD_TYPES = ("debug", "release")
SUPPORTED_NATIVE_ABIS = {
    "arm64-v8a": (b"\x7fELF\x02\x01", 183, "ARM64"),
    "armeabi-v7a": (b"\x7fELF\x01\x01", 40, "ARMv7"),
}
APK_OUTPUT_DIRECTORY = Path("gradle/build/mobile/android/fenix/app/outputs/apk/debug")


def apk_output_directory(build_type):
    require(build_type in SUPPORTED_BUILD_TYPES, f"Unsupported build type: {build_type}")
    return Path(f"gradle/build/mobile/android/fenix/app/outputs/apk/{build_type}")


def sha256_file(path):
    digest = hashlib.sha256()
    with path.open("rb") as stream:
        for block in iter(lambda: stream.read(1024 * 1024), b""):
            digest.update(block)
    return digest.hexdigest()


def require(condition, message):
    if not condition:
        raise ValueError(message)


def command(*args):
    result = subprocess.run(
        [str(arg) for arg in args], check=True, capture_output=True, text=True, timeout=120,
    )
    return result.stdout + result.stderr


def public_artifact_url(url):
    parts = urlsplit(url)
    require(
        parts.scheme == "https" and not parts.username and not parts.password
        and not parts.query and not parts.fragment,
        "Artifact provenance must be a public HTTPS URL without credentials or tokens",
    )
    if parts.netloc == GECKO_HOST:
        # Taskcluster's queue client percent-encodes the artifact name (including slashes).
        # Preserve the original identity in the manifest, but validate the decoded path.
        path = unquote(parts.path, errors="strict").split("/")
        require(path[:5] == ["", "api", "queue", "v1", "task"] and len(path) >= 9
                and path[6:8] == ["artifacts", "public"]
                and all(segment not in ("", ".", "..") and "%" not in segment
                        and "\\" not in segment and "\x00" not in segment for segment in path[5:]),
                "Invalid public Taskcluster artifact path")
    else:
        require(parts.netloc == TOOLTOOL_HOST and parts.path.startswith(("/sha256/", "/sha512/")),
                "Unexpected artifact provenance host")
    return url


def read_downloads(directory, revision):
    toolchains = {}
    gecko = {}
    for path in sorted(directory.glob("toolchain-*.json")):
        data = json.loads(path.read_text())
        for url, entry in data.items():
            public_artifact_url(url)
            require(SHA256.fullmatch(entry["sha256"]), "Missing toolchain SHA-256")
            previous = toolchains.setdefault(url, entry["sha256"])
            require(previous == entry["sha256"], "Toolchain bytes changed during the build")
    for path in sorted(directory.glob("gecko-*.json")):
        entry = json.loads(path.read_text())
        url = public_artifact_url(entry["url"])
        parts = unquote(urlsplit(url).path, errors="strict").split("/")
        require(urlsplit(url).netloc == GECKO_HOST and parts[5] == entry["task_id"], "Invalid Gecko task identity")
        require(entry["source_revision"] == revision, "Gecko archive did not match configured source")
        require(SHA256.fullmatch(entry["sha256"]) and entry["bytes"] > 0, "Invalid Gecko archive digest/size")
        previous = gecko.setdefault(url, entry)
        require(previous == entry, "Gecko archive changed during the build")
    require(bool(toolchains), "No actual Mozilla toolchain download manifests")
    require(bool(gecko), "No actual Gecko archive identity recorded")
    return {
        "toolchains": [{"url": url, "sha256": digest} for url, digest in sorted(toolchains.items())],
        "gecko_artifacts": [entry for _, entry in sorted(gecko.items())],
    }


def sdk_level(value, label):
    value = str(value)
    require(re.fullmatch(r"[1-9][0-9]*", value), f"Invalid numeric {label} SDK level: {value}")
    return value


def parse_badging(output):
    packages = re.findall(
        r"^package: name='([^']+)' versionCode='([0-9]+)' versionName='([^']+)'", output, re.M,
    )
    require(len(packages) == 1, "Missing or ambiguous APK package/version metadata")
    package, version_code, version_name = packages[0]
    # Android Build-Tools 37 uses minSdkVersion; older versions use sdkVersion.
    mins = re.findall(r"^(minSdkVersion|sdkVersion):[ \t]*'([^']+)'[ \t]*$", output, re.M)
    targets = re.findall(r"^targetSdkVersion:[ \t]*'([^']+)'[ \t]*$", output, re.M)
    require(mins and len(targets) == 1, "Missing or ambiguous SDK level in APK metadata")
    require(len({name for name, _ in mins}) == len(mins) and len({value for _, value in mins}) == 1,
            "Conflicting minimum SDK fields in APK metadata")
    minimum = sdk_level(mins[0][1], "minimum")
    target = sdk_level(targets[0], "target")
    require(int(minimum) <= int(target), "APK minimum SDK exceeds target SDK")
    return {
        "package_id": package,
        "version_code": version_code,
        "version_name": version_name,
        "min_sdk": minimum,
        "target_sdk": target,
    }


def parse_manifest_sdk(output):
    """Read the actual binary manifest's uses-sdk attributes from aapt2 xmltree."""
    lines = output.splitlines()
    declarations = [(index, len(line) - len(line.lstrip())) for index, line in enumerate(lines)
                    if re.fullmatch(r"\s*E: uses-sdk(?: \(line=\d+\))?\s*", line)]
    require(len(declarations) == 1, "Missing or ambiguous uses-sdk in binary AndroidManifest.xml")
    index, indent = declarations[0]
    values = {}
    ids = {"minSdkVersion": "0x0101020c", "targetSdkVersion": "0x01010270"}
    for line in lines[index + 1:]:
        if not line.strip():
            continue
        if len(line) - len(line.lstrip()) <= indent:
            break
        value = re.fullmatch(
            r"\s*A:\s+(?:http://schemas\.android\.com/apk/res/android:|android:)"
            r"(minSdkVersion|targetSdkVersion)\((0x[0-9a-fA-F]+)\)\s*=\s*(.+?)\s*", line,
        )
        if value:
            attribute, resource_id, raw = value.groups()
            require(ids[attribute] == resource_id.lower() and attribute not in values,
                    f"Unexpected or duplicate binary manifest SDK attribute {attribute}")
            # New xmltree prints a decimal scalar; older builds print typed hexadecimal integers.
            number = re.fullmatch(r"(?:\(type 0x10\)\s*)?(0[xX][0-9a-fA-F]+|[0-9]+)", raw)
            require(number, f"Non-numeric binary manifest SDK attribute {attribute}")
            literal = number[1]
            parsed = int(literal, 16 if literal.lower().startswith("0x") else 10)
            values[attribute] = sdk_level(parsed, attribute)
    require(set(values) == set(ids), "Missing SDK attributes in binary AndroidManifest.xml")
    require(int(values["minSdkVersion"]) <= int(values["targetSdkVersion"]),
            "Binary manifest minimum SDK exceeds target SDK")
    return values["minSdkVersion"], values["targetSdkVersion"]


def parse_signers(output):
    require(re.search(r"^Verifies[ \t]*$", output, re.M), "APK signature did not verify")
    counts = re.findall(r"^Number of signers:[ \t]*(\d+)[ \t]*$", output, re.M)
    require(counts == ["1"], "Expected exactly one verified debug APK signer")
    signers = sorted({
        match.lower().replace(":", "")
        for match in re.findall(r"certificate SHA-256 digest:[ \t]*([0-9A-Fa-f:]+)[ \t]*$", output, re.M)
    })
    require(len(signers) == 1 and all(SHA256.fullmatch(digest) for digest in signers),
            "Missing, ambiguous or invalid APK signing certificate SHA-256")
    return signers


def apk_abis(apk):
    with zipfile.ZipFile(apk) as archive:
        return sorted({
            parts[1]
            for name in archive.namelist()
            if len(parts := name.split("/")) >= 3 and parts[0] == "lib" and name.endswith(".so")
        })


def select_apk(object_root, expected_abi, build_type="debug"):
    require(expected_abi in SUPPORTED_NATIVE_ABIS, f"Unsupported native ABI for this build workflow: {expected_abi}")
    directory = object_root / apk_output_directory(build_type)
    intended = directory / f"fenix-{expected_abi}-{build_type}.apk"
    require(directory.resolve().is_relative_to(object_root.resolve()), "Unexpected APK output directory")
    matches = sorted(directory.rglob(intended.name))
    require(matches == [intended] and intended.is_file() and not intended.is_symlink()
            and intended.resolve().is_relative_to(object_root.resolve()),
            f"Expected exactly one {intended.name} at the configured {build_type} output path")
    return intended


def select_debug_apk(object_root, expected_abi):
    return select_apk(object_root, expected_abi, build_type="debug")


def verify_native_gecko(apk, expected_abi):
    require(expected_abi in SUPPORTED_NATIVE_ABIS, f"Unsupported native ABI for this build: {expected_abi}")
    elf_prefix, expected_machine, abi_label = SUPPORTED_NATIVE_ABIS[expected_abi]
    abis = apk_abis(apk)
    require(abis == [expected_abi], f"APK native ABIs do not match the intended {abi_label} split: {abis}")
    with zipfile.ZipFile(apk) as archive:
        for library in ("libmozglue.so", "libxul.so"):
            path = f"lib/{expected_abi}/{library}"
            matches = [entry for entry in archive.infolist() if entry.filename == path]
            require(len(matches) == 1 and matches[0].file_size >= 20,
                    f"Missing or duplicate native Gecko library: {path}")
            with archive.open(matches[0]) as stream:
                header = stream.read(20)
            # Verify ELF class, endianness, and e_machine bytes (not only path names).
            require(header[:6] == elf_prefix and int.from_bytes(header[18:20], "little") == expected_machine,
                    f"Native Gecko library is not a {abi_label} ELF: {path}")
    return abis


def verify_apk(
    apk, object_root, tools, expected_abi, expected_min_sdk, expected_target_sdk,
    build_type="debug", expected_signer_sha256=None,
):
    require(apk.is_file(), "APK not found")
    require(build_type in SUPPORTED_BUILD_TYPES, f"Unsupported build type: {build_type}")
    abis = verify_native_gecko(apk, expected_abi)
    badging = command(tools / "aapt2", "dump", "badging", apk)
    metadata = parse_badging(badging)
    require(metadata["package_id"] == EXPECTED_DEBUG_PACKAGE, "Unexpected Arfox package identity")
    is_debuggable = bool(re.search(r"^application-debuggable[ \t]*$", badging, re.M))
    if build_type == "debug":
        require(is_debuggable, "Expected a debuggable Fenix APK")
    else:
        require(not is_debuggable, "Release APK must not be debuggable")
    native_codes = re.findall(r"^native-code:[ \t]*(.+?)[ \t]*$", badging, re.M)
    require(native_codes == [f"'{expected_abi}'"], "AAPT2 native-code does not match expected ABI")
    manifest_min, manifest_target = parse_manifest_sdk(
        command(tools / "aapt2", "dump", "xmltree", "--file", "AndroidManifest.xml", apk)
    )
    require((metadata["min_sdk"], metadata["target_sdk"]) == (manifest_min, manifest_target),
            "APK badging SDK levels disagree with binary manifest")
    require((manifest_min, manifest_target) == (expected_min_sdk, expected_target_sdk),
            f"APK SDK levels do not match configured Mozilla min/target: {manifest_min}/{manifest_target}")
    certs = parse_signers(command(tools / "apksigner", "verify", "--verbose", "--print-certs", apk))
    if expected_signer_sha256 is not None:
        normalized_expected = expected_signer_sha256.strip().lower().replace(":", "")
        require(SHA256.fullmatch(normalized_expected), "Invalid expected signing certificate SHA-256")
        require(certs == [normalized_expected], "APK signing certificate does not match expected release key")
    return {
        "path": str(apk.relative_to(object_root)),
        "bytes": apk.stat().st_size,
        "sha256": sha256_file(apk),
        **metadata,
        "debuggable": is_debuggable,
        "native_abis": abis,
        "signer_certificate_sha256": certs,
    }

def sdk_inventory(sdk):
    packages = {}
    for category in ("build-tools", "platforms", "platform-tools", "cmdline-tools"):
        directory = sdk / category
        if not directory.is_dir():
            continue
        properties = [directory / "source.properties"] + sorted(directory.glob("*/source.properties"))
        for source in properties:
            if source.is_file():
                values = {}
                for line in source.read_text(errors="strict").splitlines():
                    key, separator, value = line.partition("=")
                    if separator and key.strip() in ("Pkg.Revision", "AndroidVersion.ApiLevel"):
                        values[key.strip()] = value.strip()
                if values:
                    packages[str(source.parent.relative_to(sdk))] = values
    return packages


def configured_android_tools(environment):
    substitutions = environment["substs"]
    sdk = Path(substitutions["ANDROID_SDK_ROOT"])
    version = substitutions["ANDROID_BUILD_TOOLS_VERSION"]
    require(isinstance(version, str) and re.fullmatch(r"[0-9]+(?:\.[0-9]+){1,3}", version),
            "Unexpected configured Android build-tools version")
    tools = sdk / "build-tools" / version
    require((tools / "aapt2").is_file() and (tools / "apksigner").is_file(),
            "Configured Android build-tools are not installed")
    packages = sdk_inventory(sdk)
    require(packages.get(f"build-tools/{version}", {}).get("Pkg.Revision") == version,
            "Installed Android build-tools metadata does not match configuration")
    return tools, version, packages, substitutions


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--source", type=Path, required=True)
    parser.add_argument("--fork", type=Path, required=True)
    parser.add_argument("--mach-environment", type=Path, required=True)
    parser.add_argument("--downloads", type=Path, required=True)
    parser.add_argument("--output", type=Path, required=True)
    parser.add_argument("--github-output", type=Path)
    args = parser.parse_args()
    source = args.source.resolve()
    fork = args.fork.resolve()
    revision = os.environ["MOZILLA_CENTRAL_REV"]
    base = os.environ["ARFOX_OVERLAY_BASE"]
    fork_commit = os.environ["GITHUB_SHA"]
    require(all(COMMIT.fullmatch(sha) for sha in (revision, base, fork_commit)), "Invalid immutable source ID")
    require(command("git", "-C", source, "rev-parse", "HEAD").strip() == revision, "Unexpected Mozilla checkout")
    require(command("git", "-C", fork, "rev-parse", "HEAD").strip() == fork_commit, "Unexpected fork checkout")
    require(os.environ["MOZ_ARTIFACT_REVISION"] == revision, "Gecko target revision mismatch")
    android_version = (source / "mobile/android/version.txt").read_text().strip()
    stable = os.environ["ARFOX_STABLE_RUN"] == "true"
    if stable:
        require(revision == os.environ["ARFOX_TARGET_SHA"] and android_version == os.environ["ARFOX_STABLE_VERSION"],
                "Stable candidate did not build the selected version")
        require(os.environ["ARFOX_STABLE_TAG"] == "FIREFOX_" + android_version.replace(".", "_") + "_RELEASE",
                "Stable tag mismatch")
    else:
        require(revision == base, "Pinned build drifted from the imported source base")
    environment = json.loads(args.mach_environment.read_text())
    tools, build_tools_version, sdk_packages, substitutions = configured_android_tools(environment)
    object_root = Path(environment["topobjdir"]).resolve()
    require(object_root.is_relative_to(source), "Unexpected object directory")
    expected_abi = os.environ["ARFOX_EXPECTED_ABI"]
    build_type = os.environ.get("ARFOX_BUILD_TYPE", "debug")
    require(build_type in SUPPORTED_BUILD_TYPES, f"Unsupported build type: {build_type}")
    expected_signer = os.environ.get("ARFOX_EXPECTED_SIGNER_SHA256") or None
    apk = select_apk(object_root, expected_abi, build_type=build_type)
    minimum = sdk_level(substitutions["MOZ_ANDROID_MIN_SDK_VERSION"], "configured minimum")
    target = sdk_level(substitutions["ANDROID_TARGET_SDK"], "configured target")
    require(int(minimum) <= int(target), "Configured minimum SDK exceeds target SDK")
    dependency_files = ["gradle/libs.versions.toml",
                        "mobile/android/android-components/gradle/wrapper/gradle-wrapper.properties"]
    verified = {}
    for relative in dependency_files:
        candidate = source / relative
        require(candidate.is_file(), f"Missing dependency metadata {relative}")
        verified[relative] = sha256_file(candidate)
    downloads = read_downloads(args.downloads, revision)
    lock_path = os.environ.get("ARFOX_PINNED_TOOLCHAIN_LOCK")
    lock_sha256 = None
    if stable:
        require(lock_path is None, "Pinned toolchain lock must not be reused in stable mode")
    else:
        require(lock_path is not None, "Missing reviewed toolchain lock")
        locked = read_lock(Path(lock_path), revision)
        actual = {entry["url"]: entry["sha256"] for entry in downloads["toolchains"]}
        for label, entry in locked.items():
            require(actual.get(entry["url"]) == entry["sha256"],
                    f"Missing exact downloaded toolchain provenance for {label}")
        lock_sha256 = sha256_file(Path(lock_path))
    manifest = {
        "kind": f"stable-{build_type}-candidate" if stable else f"pinned-{build_type}",
        "build_type": build_type,
        "fork_commit": fork_commit,
        "overlay_base": base,
        "upstream_commit": revision,
        "android_version": android_version,
        "stable_tag": os.environ.get("ARFOX_STABLE_TAG"),
        "expected_native_abi": expected_abi,
        "expected_package_id": EXPECTED_DEBUG_PACKAGE,
        "expected_min_sdk": minimum,
        "expected_target_sdk": target,
        "android_build_tools": build_tools_version,
        "android_sdk_packages": sdk_packages,
        "java_version": command(substitutions["JAVA"], "-version").strip(),
        "dependency_file_sha256": verified,
        "toolchain_selection": "hash-index" if stable else "reviewed-source-lock",
        "pinned_toolchain_lock_sha256": lock_sha256,
        "mozilla_downloads": downloads,
        "files": [verify_apk(
            apk, object_root, tools, expected_abi, minimum, target,
            build_type=build_type, expected_signer_sha256=expected_signer,
        )],
    }
    args.output.write_text(json.dumps(manifest, indent=2, sort_keys=True) + "\n")
    if args.github_output is not None:
        # The upload step receives exactly the one verified file, not a wildcard of ABI splits.
        verified_path = str(apk.resolve())
        require("\n" not in verified_path and "\r" not in verified_path, "Invalid verified APK path")
        with args.github_output.open("a", encoding="utf-8") as output:
            output.write(f"apk_path={verified_path}\n")
    print(f"Verified one {expected_abi} signed {build_type} APK, exact source and actual Mozilla artifact metadata")


if __name__ == "__main__":
    main()
