# Test specification: WitchAssist final completion

## Evidence policy

- Every result records UTC time, commit SHA, mod/Minecraft/Fabric/Java/OS versions, profile-manifest hash, command, exit code, test/failure counts, and evidence/log paths.
- Reports are generated from machine-readable results; `PASS` is forbidden when the corresponding evidence command did not succeed.
- GUI screenshots and contact sheets must originate from the tested GUI commit.

## Automated unit and property suite

- Module inventory: exact names/categories/count, uniqueness, execution owner, description, settings, test ID, functional-work signal.
- Lifecycle: enable, active tick/render/event behavior, disable, repeated toggle, error cleanup, panic cleanup, world/disconnect/dimension/resource-reload cleanup.
- Persistence: settings, version migration, corrupted config recovery, keybinds, favourites, profiles, layout, selected profile, checkpoint consistency.
- GUI geometry: resolution/scale pairwise matrix plus 640×360 and 3840×2160 boundaries; clamping, reflow, scroll extent, scissor validity, scale conversion, z-order, hit tests, ellipsis, tooltip/modal containment.
- Search/profile/notification state and reset-layout behavior.
- Project state transitions, conditional regression to gather/craft/deposit/repair/replan, pause/resume/stop/panic, disconnect checkpoint/resume, confirmation-only counters.
- Pickup state machine: normal, stacks, moving water drop, stolen, despawn, full inventory, backpack receipt, inventory filtering.
- Recipe graph: shaped/shapeless/tags/alternatives/alternative recipes/pinned selection/components/container returns/cycles/rounding/batches/capacity/reservations/stable ordering.
- Processing: furnace/blast/smoker/stonecutter/smithing/campfire adapter contracts, fuel math, existing contents, blocked output, delayed completion, collection receipt, temporary workstation policy.
- Building: all support groups, placement modes, block-state comparison, multiblock/directional/waterlogged/count properties, cluster reachability, hotbar restock, owned scaffolding, checkpoint, external mutation.
- Repair: six classifications, protected containers/names/block entities/redstone/water/modded/correct blocks/other-player blocks, destructive confirmation.
- Deposit: supported container types, full/inaccessible/removed, preservation rules, multi-target fallback, accepted slot confirmation, interrupted-task return.
- Player capability bounds: default, small, large, swimming, crawling, slabs/stairs/scaffolding/water/climb; impossible corridors rejected.
- Render/HUD: owner produces render work, visibility rules, graphics state restored, bounded target counts, overlap anchors.
- Optional capability detection: installed, absent, incompatible-version, reflection failure, disabled adapter.
- Performance budgets: scanner per tick, planner batch size/time, task generation, config save, bounded render targets.

## Pass 1 — GUI/UI

- Pairwise rows cover all 11 resolutions, 7 Minecraft GUI scales, and 9 WitchAssist scales.
- Full scenario harness covers fresh/expanded/collapsed/long/overlap/offscreen/resize/search/modal/tooltip/profile/notification/HUD/project/inventory/chat/overlay/pause/fullscreen/player-form states.
- Automated assertions cover every item in section 18 of the master request.
- Real render screenshots are mandatory for final live PASS; deterministic headless geometry evidence alone is labelled automated PASS, live pending.

## Pass 2 — Modules/integrations

- Produce one result record per 54 modules with required fields and exact evidence links.
- Run in minimal Fabric and copied full profile; fresh survival/creative/integrated server; default/small/non-default form; repeated toggles, persistence, world/reconnect/reload/dimension/GUI/panic.
- Installed integrations must pass; absent integrations may be unavailable only with manifest proof.

## Pass 3 — End-to-end

- Fixture includes every specified block/state/material/workstation/deposit/scaffolding characteristic.
- Run exact 23-step sequence and each separate fault injection.
- Assert released inputs, no half transaction, no false completion, safe resume/stop, consistent checkpoint after each interruption.

## Pass 4 — compatibility/stability/performance

- Parse launch/log warnings for dependencies, mixins, keys, commands, rendering, recipe, slots, origins/player sizes, integrations, and Mod Menu.
- Benchmark each requested metric over small/medium/large/dense/entity/container/ESP fixtures with explicit budgets.
- Extended real-client soak includes automation, GUI cycles, resize, dimension, pause/resume, render toggles, config save, exit/re-enter; capture crashes/exceptions/warnings/memory/stuck/progress/input/transactions.

## Verification commands

1. `./gradlew clean test build`
2. `./gradlew runClient` against minimal test config.
3. Copied Witchy profile launch using the exact built JAR.
4. Evidence-integrity and source scans.
5. Packaging verification including version consistency, clean tree, SHA-256, source/evidence/release archives.
6. GitHub Actions on Ubuntu, Windows, macOS and Linux virtual-display UI job.

## Release gate

Release is blocked by any failed test/check, dirty source tree, missing report/evidence, placeholder production marker, unavailable core module, untested installed integration, absent JAR/archive/checksum, mismatched SHA/version, failed copied-profile smoke, or non-green required GitHub check.
