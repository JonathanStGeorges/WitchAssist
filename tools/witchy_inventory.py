#!/usr/bin/env python3
"""Extract a deterministic Fabric mod inventory without copying third-party JARs."""

from __future__ import annotations

import argparse
import hashlib
import json
import sys
import zipfile
from dataclasses import asdict, dataclass
from datetime import datetime, timezone
from pathlib import Path
from typing import Any


@dataclass(frozen=True)
class ModRecord:
    jar: str
    sha256: str
    mod_id: str
    name: str
    version: str
    environment: str
    required_dependencies: dict[str, Any]
    optional_dependencies: dict[str, Any]
    incompatibilities: dict[str, Any]
    mixins: list[Any]
    client_entrypoints: list[Any]


def sha256(path: Path) -> str:
    digest = hashlib.sha256()
    with path.open("rb") as source:
        for chunk in iter(lambda: source.read(1024 * 1024), b""):
            digest.update(chunk)
    return digest.hexdigest()


def normalise_mapping(value: Any) -> dict[str, Any]:
    return value if isinstance(value, dict) else {}


def normalise_list(value: Any) -> list[Any]:
    if value is None:
        return []
    return value if isinstance(value, list) else [value]


def read_fabric_metadata(jar: Path) -> list[ModRecord]:
    try:
        with zipfile.ZipFile(jar) as archive:
            raw = json.loads(archive.read("fabric.mod.json"))
    except (KeyError, json.JSONDecodeError, zipfile.BadZipFile, OSError) as error:
        print(f"warning: cannot read Fabric metadata from {jar.name}: {error}", file=sys.stderr)
        return []

    entries = raw if isinstance(raw, list) else [raw]
    result: list[ModRecord] = []
    for entry in entries:
        if not isinstance(entry, dict) or not entry.get("id"):
            continue
        entrypoints = normalise_mapping(entry.get("entrypoints"))
        result.append(
            ModRecord(
                jar=jar.name,
                sha256=sha256(jar),
                mod_id=str(entry["id"]),
                name=str(entry.get("name", entry["id"])),
                version=str(entry.get("version", "unknown")),
                environment=str(entry.get("environment", "*")),
                required_dependencies=normalise_mapping(entry.get("depends")),
                optional_dependencies={
                    **normalise_mapping(entry.get("recommends")),
                    **normalise_mapping(entry.get("suggests")),
                },
                incompatibilities={
                    **normalise_mapping(entry.get("conflicts")),
                    **normalise_mapping(entry.get("breaks")),
                },
                mixins=normalise_list(entry.get("mixins")),
                client_entrypoints=normalise_list(entrypoints.get("client")),
            )
        )
    return result


def manifest_hash(records: list[ModRecord]) -> str:
    canonical = [asdict(record) for record in sorted(records, key=lambda item: (item.jar, item.mod_id))]
    encoded = json.dumps(canonical, sort_keys=True, separators=(",", ":")).encode()
    return hashlib.sha256(encoded).hexdigest()


def markdown(payload: dict[str, Any]) -> str:
    records = payload["mods"]
    lines = [
        "# Witchy Modpack inventory",
        "",
        f"- Generated: {payload['generated_at']}",
        f"- Profile: `{payload['profile_name']}`",
        f"- Status: **{payload['status']}**",
        f"- Manifest SHA-256: `{payload['manifest_sha256']}`",
        f"- Fabric metadata entries: {len(records)}",
        "",
        "This report contains metadata and hashes only; no third-party JAR is copied into the repository.",
        "",
    ]
    if not records:
        lines.extend(
            [
                "No Fabric mod JAR metadata was discovered. This is not a compatibility PASS.",
                "",
            ]
        )
        return "\n".join(lines)

    lines.extend(
        [
            "| JAR | Mod ID | Name | Version | Environment | Required | Optional | Incompatible | Mixins | Client entrypoints |",
            "| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |",
        ]
    )
    for record in records:
        cells = [
            record["jar"],
            record["mod_id"],
            record["name"],
            record["version"],
            record["environment"],
            json.dumps(record["required_dependencies"], sort_keys=True),
            json.dumps(record["optional_dependencies"], sort_keys=True),
            json.dumps(record["incompatibilities"], sort_keys=True),
            json.dumps(record["mixins"], sort_keys=True),
            json.dumps(record["client_entrypoints"], sort_keys=True),
        ]
        lines.append("| " + " | ".join(cell.replace("|", "\\|") for cell in cells) + " |")
    lines.append("")
    return "\n".join(lines)


def main() -> int:
    parser = argparse.ArgumentParser()
    parser.add_argument("mods_directory", type=Path)
    parser.add_argument("--profile-name", default="Witchy Modpack")
    parser.add_argument("--json-output", type=Path, required=True)
    parser.add_argument("--markdown-output", type=Path, required=True)
    args = parser.parse_args()

    if not args.mods_directory.is_dir():
        parser.error(f"mods directory does not exist: {args.mods_directory}")

    records = [
        record
        for jar in sorted(args.mods_directory.glob("*.jar"), key=lambda path: path.name.casefold())
        for record in read_fabric_metadata(jar)
    ]
    records.sort(key=lambda item: (item.mod_id, item.jar))
    payload = {
        "schema_version": 1,
        "generated_at": datetime.now(timezone.utc).isoformat(),
        "profile_name": args.profile_name,
        "status": "PASS" if records else "BLOCKED",
        "manifest_sha256": manifest_hash(records),
        "mods": [asdict(record) for record in records],
    }

    args.json_output.parent.mkdir(parents=True, exist_ok=True)
    args.markdown_output.parent.mkdir(parents=True, exist_ok=True)
    args.json_output.write_text(json.dumps(payload, indent=2, sort_keys=True) + "\n", encoding="utf-8")
    args.markdown_output.write_text(markdown(payload), encoding="utf-8")
    print(f"inventory: {len(records)} Fabric entries, manifest {payload['manifest_sha256']}")
    return 0 if records else 2


if __name__ == "__main__":
    raise SystemExit(main())
