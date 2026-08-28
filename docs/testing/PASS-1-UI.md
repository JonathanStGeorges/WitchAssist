# Pass 1 — GUI, scaling, clipping, and visual acceptance

- Date/time: 2026-08-28T13:14:31Z
- Git commit SHA (source under test): `ec6426a3872fd33b09318c47ebb5be4ad0566aa1`
- Mod version: 0.1.0
- Minecraft: 1.21.1
- Fabric Loader: 0.19.3
- Fabric API: 0.116.15+1.21.1
- Java: Microsoft OpenJDK 21.0.10 available
- Operating system: macOS Darwin 25.5.0 arm64
- Full-modpack manifest hash: unavailable
- Commands executed: `./gradlew clean test build --no-daemon` (exit 0); `./gradlew runClient -PwitchassistUiSmoke --no-daemon` (client initialized and screenshot captured, then controlled interrupt exit 130)
- Automated test count: 77 passed, 0 failed
- Failure count: 1 external live-test blocker
- Screenshot paths: `docs/testing/evidence/pass-1/minimal-client-clickgui.png`
- Relevant log/evidence: `docs/testing/evidence/pass-4/minimal-client-latest.log`

## Exact failure

The minimal Auto-scale client scenario is green, including an inspected live screenshot and uniform compact-header pixel bands. The complete pairwise live screenshot matrix, overlay coexistence, fullscreen/windowed, and player-form runs cannot be completed because the exact Witchy profile and its disposable copy do not exist on this host.

## Reproduction

1. Search `~/Library/Application Support/ModrinthApp/profiles/Witchy Modpack` and the canonical Linux paths.
2. Search the home directory and Spotlight index for `Witchy Modpack`, `.mrpack`, Modrinth, Prism, and CurseForge instances.
3. Observe zero matching profiles; only `/Applications/Minecraft.app` exists.

## Relevant source and attempted mitigation

- Geometry implementation/test surface: `src/main/java/dev/witchassist/gui/` and `src/test/java/dev/witchassist/gui/`.
- CI harness: `.github/workflows/headless-ui.yml`.
- Completed mitigation: deterministic pairwise/boundary geometry tests, compact-layout regression coverage, opt-in production-screen smoke harness, and inspected live minimal screenshot.
- Why unresolved: headless geometry cannot substitute for the required real Minecraft/profile screenshot evidence.

Final result: BLOCKED
