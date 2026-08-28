# Pass 4 — compatibility, stability, performance, and soak

- Date/time: 2026-08-28T11:49:47Z
- Git commit SHA: unborn branch (no intake source existed)
- Mod version: 0.1.0-development
- Minecraft: 1.21.1 (declared, not launched)
- Fabric Loader: 0.19.3 (declared, not launched)
- Fabric API: 0.116.15+1.21.1 (declared, not launched)
- Java: Microsoft OpenJDK 21.0.10 available
- Operating system: macOS Darwin 25.5.0 arm64
- Full-modpack manifest hash: unavailable
- Commands executed: JDK/application/profile inventory (exit 0); initial source scan (failed on ignored-cache false positives), corrected source scan (exit 0)
- Automated test count: 0 at ledger creation
- Failure count: 2 incomplete gates
- Screenshot paths: none
- Relevant log/evidence: `.omx/context/witchassist-final-completion-20260828T114947Z.md`

## Exact failures

1. Clean compilation, unit/performance budgets, and minimal client launch have not completed on the integrated source.
2. Full-profile compatibility, installed API/mixin/render checks, real FPS/memory metrics, and extended soak cannot run without the exact copied profile.

## Reproduction

1. Inspect `docs/compatibility/WITCHY_MODPACK_INVENTORY.json`; no manifest hash or mod records exist.
2. Search the canonical Modrinth paths and local launcher instances; no Witchy instance exists.

## Relevant source and attempted mitigation

- Dependency/bootstrap: `build.gradle`, `gradle.properties`, `src/main/resources/fabric.mod.json`.
- Capability isolation: `src/main/java/dev/witchassist/integration/`.
- Integrity scan: `tools/source_scan.py` now scans Git candidates rather than ignored caches.
- Mitigation in progress: clean Java 21 build, bounded-work tests, capability probes, cross-platform CI, and strict release gate.
- Why unresolved: compatibility/performance/soak claims are empirical properties of the absent exact profile and live client.

Final result: BLOCKED
