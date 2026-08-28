# Pass 2 — modules and integrations

- Date/time: 2026-08-28T13:14:31Z
- Git commit SHA (source under test): `ec6426a3872fd33b09318c47ebb5be4ad0566aa1`
- Mod version: 0.1.0
- Minecraft: 1.21.1
- Fabric Loader: 0.19.3
- Fabric API: 0.116.15+1.21.1
- Java: Microsoft OpenJDK 21.0.10 available
- Operating system: macOS Darwin 25.5.0 arm64
- Full-modpack manifest hash: unavailable
- Commands executed: `./gradlew clean test build --no-daemon` (exit 0); generated registry matrix parity test (included)
- Automated test count: 77 passed, 0 failed
- Failure count: 1 external full-profile gate
- Screenshot paths: `docs/testing/evidence/pass-1/minimal-client-clickgui.png`
- Relevant log/evidence: `docs/testing/MODULE_MATRIX.csv`, `docs/testing/MODULE_MATRIX.md`, `docs/testing/evidence/pass-4/minimal-client-latest.log`

## Exact failures

The canonical registry proves exactly 54 unique advertised entries with owner IDs, descriptions, setting declarations, lifecycle toggling, generic cleanup, and test IDs. It does not prove 54 distinct Minecraft behaviors: every entry currently uses the shared lifecycle heartbeat owner, so settings and active-behavior rows are `BLOCKED`. The complete Witchy profile is also absent, so installed integration and full-modpack behavior runs cannot execute.

## Reproduction

1. Inspect `docs/compatibility/WITCHY_MODPACK_INVENTORY.json`; status is `BLOCKED` and `mods` is empty.
2. Observe that the generated module matrix marks `settings tested`, `active-behaviour result`, `full-modpack result`, and `final result` as `BLOCKED`; lifecycle-only checks are labelled `CONTRACT_PASS`.

## Relevant source and attempted mitigation

- Module catalog/lifecycle: `src/main/java/dev/witchassist/core/`.
- Integration capabilities: `src/main/java/dev/witchassist/integration/`.
- Inventory extractor: `tools/witchy_inventory.py`.
- Completed mitigation: exact 54-name catalog contract, generic lifecycle/cleanup tests, capability detection tests, honest generated matrix parity, and profile metadata extractor.
- Unresolved source boundary: `src/main/java/dev/witchassist/core/ModuleRegistry.java` registers every module with `ScriptedExecutionOwner`; module-specific Minecraft execution owners remain to be implemented.
- Why unresolved: installed integration claims require the absent exact profile and live client.

Final result: BLOCKED
