# Pass 1 — GUI, scaling, clipping, and visual acceptance

- Date/time: 2026-08-28T11:49:47Z
- Git commit SHA: unborn branch (no intake source existed)
- Mod version: 0.1.0-development
- Minecraft: 1.21.1 (declared, not launched)
- Fabric Loader: 0.19.3 (declared, not launched)
- Fabric API: 0.116.15+1.21.1 (declared, not launched)
- Java: Microsoft OpenJDK 21.0.10 available
- Operating system: macOS Darwin 25.5.0 arm64
- Full-modpack manifest hash: unavailable
- Commands executed: canonical/indexed profile search (exit 0, zero matches); application search (exit 0, Minecraft launcher only)
- Automated test count: 0 at ledger creation
- Failure count: 1 external live-test blocker
- Screenshot paths: none; no current-commit client render exists
- Relevant log/evidence: `.omx/context/witchassist-final-completion-20260828T114947Z.md`

## Exact failure

The requested installed Modrinth profile and disposable copy do not exist on this host, so no truthful Minecraft UI screenshot matrix, overlay coexistence run, fullscreen/windowed run, or player-form render can be captured yet.

## Reproduction

1. Search `~/Library/Application Support/ModrinthApp/profiles/Witchy Modpack` and the canonical Linux paths.
2. Search the home directory and Spotlight index for `Witchy Modpack`, `.mrpack`, Modrinth, Prism, and CurseForge instances.
3. Observe zero matching profiles; only `/Applications/Minecraft.app` exists.

## Relevant source and attempted mitigation

- Geometry implementation/test surface: `src/main/java/dev/witchassist/gui/` and `src/test/java/dev/witchassist/gui/`.
- CI harness: `.github/workflows/headless-ui.yml`.
- Mitigation in progress: deterministic pairwise/boundary geometry tests and Xvfb UI-harness workflow.
- Why unresolved: headless geometry cannot substitute for the required real Minecraft/profile screenshot evidence.

Final result: BLOCKED
