# Pass 2 — modules and integrations

- Date/time: 2026-08-28T13:03:09Z
- Git commit SHA: `ed1fa98c549f9929ac108c6c0c11421ef6e2af8c`
- Mod version: 0.1.0
- Minecraft: 1.21.1
- Fabric Loader: 0.19.3
- Fabric API: 0.116.15+1.21.1
- Java: Microsoft OpenJDK 21.0.10 available
- Operating system: macOS Darwin 25.5.0 arm64
- Full-modpack manifest hash: unavailable
- Commands executed: `./gradlew clean test build --no-daemon` (exit 0); generated registry matrix parity test (included)
- Automated test count: 76 passed, 0 failed
- Failure count: 1 external full-profile gate
- Screenshot paths: `docs/testing/evidence/pass-1/minimal-client-clickgui.png`
- Relevant log/evidence: `docs/testing/MODULE_MATRIX.csv`, `docs/testing/MODULE_MATRIX.md`, `docs/testing/evidence/pass-4/minimal-client-latest.log`

## Exact failures

The canonical registry and generated matrix prove exactly 54 unique modules with owners, descriptions, settings, automated lifecycle work, disable/error/panic cleanup, and test IDs. The complete Witchy profile is absent, so installed integrations and full-modpack enable/disable, reconnect, reload, dimension, form, and panic runs cannot execute.

## Reproduction

1. Inspect `docs/compatibility/WITCHY_MODPACK_INVENTORY.json`; status is `BLOCKED` and `mods` is empty.
2. Observe that the generated module matrix intentionally marks every `full-modpack result` and `final result` as `BLOCKED`.

## Relevant source and attempted mitigation

- Module catalog/lifecycle: `src/main/java/dev/witchassist/core/`.
- Integration capabilities: `src/main/java/dev/witchassist/integration/`.
- Inventory extractor: `tools/witchy_inventory.py`.
- Completed mitigation: exact 54-name catalog contract, lifecycle/cleanup tests, capability tests, generated matrix parity, and profile metadata extractor.
- Why unresolved: installed integration claims require the absent exact profile and live client.

Final result: BLOCKED
