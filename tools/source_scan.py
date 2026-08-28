#!/usr/bin/env python3
"""Reject unfinished production code and common sensitive/generated files."""

from __future__ import annotations

import re
import sys
from pathlib import Path


ROOT = Path(__file__).resolve().parents[1]
PRODUCTION = ROOT / "src" / "main"
FORBIDDEN_SOURCE = re.compile(
    r"\b(?:TODO|FIXME|placeholder|stub|mock implementation|UnsupportedOperationException)\b",
    re.IGNORECASE,
)
FORBIDDEN_PATH_PARTS = {
    ".gradle",
    "run",
    "crash-reports",
    "saves",
}
FORBIDDEN_SUFFIXES = {".jar", ".log"}
ALLOWED_REPOSITORY_BINARIES = {Path("gradle/wrapper/gradle-wrapper.jar")}


def repository_files() -> list[Path]:
    """Return tracked and non-ignored candidate files, excluding local build state."""
    import subprocess

    result = subprocess.run(
        ["git", "ls-files", "--cached", "--others", "--exclude-standard", "-z"],
        cwd=ROOT,
        check=True,
        capture_output=True,
    )
    return [ROOT / raw.decode() for raw in result.stdout.split(b"\0") if raw]


def main() -> int:
    failures: list[str] = []
    if PRODUCTION.exists():
        for path in sorted(PRODUCTION.rglob("*")):
            if not path.is_file():
                continue
            text = path.read_text(encoding="utf-8", errors="replace")
            for line_number, line in enumerate(text.splitlines(), start=1):
                if FORBIDDEN_SOURCE.search(line):
                    failures.append(f"{path.relative_to(ROOT)}:{line_number}: unfinished marker")

    for path in repository_files():
        if not path.is_file():
            continue
        relative = path.relative_to(ROOT)
        if FORBIDDEN_PATH_PARTS.intersection(relative.parts):
            failures.append(f"{relative}: generated/private directory content")
        if (
            path.suffix.lower() in FORBIDDEN_SUFFIXES
            and "dist" not in relative.parts
            and relative not in ALLOWED_REPOSITORY_BINARIES
            and relative.parts[:3] != ("docs", "testing", "evidence")
        ):
            failures.append(f"{relative}: binary/log outside release output")

    if failures:
        print("source integrity scan failed:", file=sys.stderr)
        for failure in failures:
            print(f"- {failure}", file=sys.stderr)
        return 1
    print("source integrity scan passed")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
