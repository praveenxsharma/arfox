"""Resolve the currently advertised Firefox Android stable release for CI (never a branch tip)."""

import argparse
import json
import os
import re
import subprocess
import urllib.request
from pathlib import Path

FEED = "https://product-details.mozilla.org/1.0/mobile_versions.json"
UPSTREAM = "https://github.com/mozilla-firefox/firefox.git"
VERSION_PATTERN = re.compile(r"[1-9][0-9]*\.[0-9]+(?:\.[0-9]+)?\Z")
SHA_PATTERN = re.compile(r"[0-9a-f]{40}\Z")


def stable_version(feed, expected=""):
    version = feed.get("version")
    if not isinstance(version, str) or not VERSION_PATTERN.fullmatch(version):
        raise ValueError("Mozilla Android feed did not advertise a numeric stable version")
    if expected and version != expected:
        raise ValueError(f"Expected stable Firefox {expected}, but Mozilla now advertises {version}")
    return version


def resolve_tag(lines, tag):
    """Resolve an exact lightweight or annotated tag; reject missing/ambiguous output."""
    ref = "refs/tags/" + tag
    refs = {}
    for line in lines.splitlines():
        parts = line.split()
        if len(parts) != 2:
            raise ValueError("Malformed Git reference record")
        sha, name = parts
        if name not in (ref, ref + "^{}") or not SHA_PATTERN.fullmatch(sha) or name in refs:
            raise ValueError("Unexpected, duplicate, or invalid upstream tag record")
        refs[name] = sha
    if ref not in refs:
        raise ValueError(f"Official release tag {tag} is not yet available")
    return refs.get(ref + "^{}", refs[ref])


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--expected-version", default="")
    parser.add_argument("--github-env", required=True, type=Path)
    args = parser.parse_args()
    request = urllib.request.Request(FEED, headers={"User-Agent": "Arfox-CI-Stable-Check/1.0"})
    with urllib.request.urlopen(request, timeout=30) as response:
        feed = json.load(response)
    version = stable_version(feed, args.expected_version)
    tag = "FIREFOX_" + version.replace(".", "_") + "_RELEASE"
    ref = "refs/tags/" + tag
    result = subprocess.run(
        ["git", "ls-remote", "--tags", UPSTREAM, ref, ref + "^{}"],
        check=True,
        text=True,
        capture_output=True,
        timeout=60,
    )
    sha = resolve_tag(result.stdout, tag)
    build_type = os.environ.get("ARFOX_BUILD_TYPE", "debug")
    if build_type not in ("debug", "release"):
        raise ValueError(f"Unsupported ARFOX_BUILD_TYPE: {build_type}")
    with args.github_env.open("a", encoding="utf-8") as stream:
        stream.write(f"ARFOX_STABLE_VERSION={version}\nARFOX_STABLE_TAG={tag}\nARFOX_TARGET_SHA={sha}\n")
        stream.write(f"ARFOX_APK_ARTIFACT_NAME=fenix-{build_type}-stable-{version}\n")
    print(f"Mozilla Android stable {version}, {tag}, immutable commit {sha}")


if __name__ == "__main__":
    main()
