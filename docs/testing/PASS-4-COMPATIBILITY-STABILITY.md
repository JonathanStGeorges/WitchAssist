# Pass 4 — compatibility, stability, performance, and soak

- Date/time: 2026-08-28T13:14:31Z
- Git commit SHA (source under test): `ec6426a3872fd33b09318c47ebb5be4ad0566aa1`
- Mod version: 0.1.0
- Minecraft: 1.21.1
- Fabric Loader: 0.19.3
- Fabric API: 0.116.15+1.21.1
- Java: Microsoft OpenJDK 21.0.10 available
- Operating system: macOS Darwin 25.5.0 arm64
- Full-modpack manifest hash: unavailable
- Commands executed: `./gradlew clean test build --no-daemon` (exit 0); `python3 tools/source_scan.py` (exit 0); `./gradlew runClient` and UI-smoke launch (initialized, captured, then controlled interrupt)
- Automated test count: 77 passed, 0 failed
- Failure count: 1 external full-profile/performance/soak gate
- Screenshot paths: `docs/testing/evidence/pass-4/minimal-client-title.png`, `docs/testing/evidence/pass-1/minimal-client-clickgui.png`
- Relevant log/evidence: `docs/testing/evidence/pass-4/minimal-client-latest.log`

## Exact failures

Clean compilation, 76 automated tests, explicit work-budget tests, source scan, remapped JAR build, and minimal Fabric client/UI-smoke launch pass. Full-profile compatibility, installed API/mixin/render checks, real FPS/memory metrics, and extended soak cannot run without the exact copied profile.

## Reproduction

1. Inspect `docs/compatibility/WITCHY_MODPACK_INVENTORY.json`; no manifest hash or mod records exist.
2. Search the canonical Modrinth paths and local launcher instances; no Witchy instance exists.

## Relevant source and attempted mitigation

- Dependency/bootstrap: `build.gradle`, `gradle.properties`, `src/main/resources/fabric.mod.json`.
- Capability isolation: `src/main/java/dev/witchassist/integration/`.
- Integrity scan: `tools/source_scan.py` now scans Git candidates rather than ignored caches.
- Completed mitigation: clean Java 21 build, bounded-work tests, capability probes, minimal live client log/screenshot, cross-platform CI, and strict release gate.
- Why unresolved: compatibility/performance/soak claims are empirical properties of the absent exact profile and live client.

Final result: BLOCKED
