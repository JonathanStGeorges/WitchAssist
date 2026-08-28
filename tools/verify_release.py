#!/usr/bin/env python3
"""Fail-closed verification for a WitchAssist release directory."""

from __future__ import annotations

import argparse
import hashlib
import re
import subprocess
import sys
from pathlib import Path


ROOT = Path(__file__).resolve().parents[1]
DIST = ROOT / "dist"
REPORTS = [
    ROOT / "docs/testing/PASS-1-UI.md",
    ROOT / "docs/testing/PASS-2-MODULES.md",
    ROOT / "docs/testing/PASS-3-END-TO-END.md",
    ROOT / "docs/testing/PASS-4-COMPATIBILITY-STABILITY.md",
]


def file_sha256(path: Path) -> str:
    digest = hashlib.sha256()
    with path.open("rb") as source:
        for chunk in iter(lambda: source.read(1024 * 1024), b""):
            digest.update(chunk)
    return digest.hexdigest()


def version() -> str:
    properties = (ROOT / "gradle.properties").read_text(encoding="utf-8")
    match = re.search(r"(?m)^mod_version\s*=\s*(\S+)\s*$", properties)
    if not match:
        raise ValueError("gradle.properties has no mod_version")
    return match.group(1)


def main() -> int:
    parser = argparse.ArgumentParser()
    parser.add_argument("--allow-ci-tree", action="store_true")
    args = parser.parse_args()
    failures: list[str] = []

    if not args.allow_ci_tree:
        status = subprocess.run(
            ["git", "status", "--porcelain"], cwd=ROOT, text=True, capture_output=True, check=True
        ).stdout.strip()
        if status:
            failures.append("Git worktree is not clean")

    try:
        release_version = version()
    except (OSError, ValueError) as error:
        failures.append(str(error))
        release_version = "unknown"

    for report in REPORTS:
        if not report.is_file():
            failures.append(f"Missing report: {report.relative_to(ROOT)}")
            continue
        text = report.read_text(encoding="utf-8")
        if not re.search(r"(?mi)^Final result:\s*PASS\s*$", text):
            failures.append(f"Report is not PASS: {report.relative_to(ROOT)}")

    inventory = ROOT / "docs/compatibility/WITCHY_MODPACK_INVENTORY.json"
    if not inventory.is_file() or '"status": "PASS"' not in inventory.read_text(encoding="utf-8"):
        failures.append("Exact Witchy Modpack inventory is not PASS")

    expected = [
        DIST / f"WitchAssist-Fabric-1.21.1-{release_version}.jar",
        DIST / f"WitchAssist-Fabric-1.21.1-{release_version}.jar.sha256",
        DIST / f"WitchAssist-source-{release_version}.zip",
        DIST / f"WitchAssist-test-evidence-{release_version}.zip",
        DIST / f"WitchAssist-release-{release_version}.zip",
        DIST / "CHANGELOG.md",
        DIST / "RELEASE_NOTES.md",
        DIST / "FINAL_VERIFICATION.md",
    ]
    for path in expected:
        if not path.is_file():
            failures.append(f"Missing release artifact: {path.relative_to(ROOT)}")

    jar = expected[0]
    checksum = expected[1]
    if jar.is_file() and checksum.is_file():
        recorded = checksum.read_text(encoding="utf-8").split()[0]
        actual = file_sha256(jar)
        if recorded != actual:
            failures.append(f"JAR checksum mismatch: recorded {recorded}, actual {actual}")

    if failures:
        print("release verification failed:", file=sys.stderr)
        for failure in failures:
            print(f"- {failure}", file=sys.stderr)
        return 1
    print(f"release verification passed for {release_version}")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
