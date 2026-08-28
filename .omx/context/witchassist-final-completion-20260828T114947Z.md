# WitchAssist final-completion context

- Captured: 2026-08-28T11:49:47Z
- Task: Build, test, package, and publish a client-only Fabric 1.21.1 WitchAssist mod with the 54 specified functional modules, responsive ClickGUI, commands, automation pipeline, compatibility adapters, four evidence-backed verification passes, CI, and release artifacts.
- Desired outcome: A verified release in `JonathanStGeorges/WitchAssist`, developed on `witchassist/final-completion`, with a green pull request, release JAR and SHA-256, source/evidence archives, and honest evidence for every acceptance item.

## Known facts and evidence

- `/Users/jonathanst-georges/WitchAssist` was empty and not a Git repository at intake.
- Exhaustive local filename/directory searches found no prior WitchAssist source, `.git` worktree, `fabric.mod.json`, Witchy Modpack directory, Modrinth profile, Prism/CurseForge instance, or `.mrpack`.
- `gh repo view JonathanStGeorges/WitchAssist` returned not found; authenticated GitHub search found no WitchAssist repository or code.
- GitHub CLI is authenticated as `JonathanStGeorges` with `repo` and `workflow` scopes.
- Host is macOS arm64; default `java` is Java 23, so builds must use/provision Java 21 explicitly.
- A new local Git repository was initialized with `main` and working branch `witchassist/final-completion`.

## Constraints

- No fabricated PASS status or recycled evidence.
- No secrets, account data, worlds, server addresses, third-party mod JARs, run directories, caches, or personal-path crash dumps in Git.
- Java 21, Minecraft/Fabric 1.21.1, client environment only; optional integrations must fail safely.
- All 54 modules require unique registration, functional execution ownership, settings, lifecycle cleanup, descriptions, tests, and evidence.
- Destructive repair remains off by default and requires explicit confirmation.
- Live profile and game evidence can only be marked PASS after a real profile/client is available and run.
- All commits must use Lore trailers.

## Unknowns / external gaps

- Exact Witchy Modpack manifest, mod versions, loader/API versions, and profile path are unavailable on this machine.
- Minecraft authentication and an installed Modrinth instance are unavailable from discovered local state.
- Actual APIs/versions for Litematica, MaLiLib, Baritone, Scriptor Linguist, backpacks, recipe viewers, Origins, Sodium, and other profile mods cannot be fixed until the real manifest is obtained.
- Live screenshots, end-to-end survival-world evidence, profile smoke test, and soak evidence cannot be truthfully produced without the profile and a launchable authenticated client.

## Likely codebase touchpoints

- Gradle/Fabric bootstrap and metadata
- Core module registry, lifecycle, settings, persistence, profiles, keybinds, panic cleanup
- Project state machine, checkpointing, task budgets, inventory/world confirmation contracts
- Gathering, pickup, recipe graph, processing, build ordering/state verification, repair policy, deposit policy
- Dynamic player dimensions/navigation contracts
- ClickGUI geometry, scaling, clipping, z-order, persistence, search, favourites, profiles, notifications
- Client command dispatcher and optional integration capability adapters
- Render/HUD execution owners and graphics-state guards
- Unit/property/UI-harness tests, module matrix generation, compatibility inventory generator
- CI workflows, reports, evidence manifests, packaging and release scripts

## Execution decision

Proceed with a test-first, capability-oriented implementation that can be compiled and verified without optional mods. Keep optional integrations reflection/capability-gated. Build deterministic headless harnesses for logic and GUI geometry, then run real-client/profile passes when the required external profile becomes available.
