# Product requirements: WitchAssist final completion

## Product goal

Deliver a safe, client-only Fabric 1.21.1 assistant for the Witchy Modpack that exposes exactly 54 functional modules, provides a responsive Meteor-style original ClickGUI and client commands, orchestrates verified gather/craft/process/build workflows, and never reports progress without confirmed world or inventory state.

## Release invariants

1. The project builds from a clean checkout with the Gradle wrapper and Java 21.
2. Fabric metadata declares Minecraft 1.21.1 and client-only execution.
3. The canonical generated inventory contains exactly 54 unique advertised modules and rejects missing logic, owner, description, category, or test coverage.
4. Every enabled module performs a measurable action through a concrete execution owner; disable and panic release all input, interaction, render, screen, and queued-task state.
5. Project transitions follow the required state machine and require confirmations rather than attempted interactions.
6. Optional integrations are capability-gated and do not crash when absent.
7. GUI geometry remains operable, clipped, hit-test aligned, recoverable, and persistent across specified scales and viewport changes.
8. Destructive repair and deposit behavior preserve protected resources by default.
9. CI blocks publication on test, inventory, source-scan, evidence-integrity, or packaging failure.
10. Reports distinguish automated PASS, live PASS, unavailable optional integration, and externally BLOCKED status.

## Delivery stories

### US-001 — Reproducible Fabric bootstrap

- Configure Fabric Loom, mappings, Fabric API, Mod Menu integration, Java 21 toolchain, wrapper, metadata, licenses, and clean repository hygiene.
- Acceptance: `./gradlew clean test build` succeeds from the branch with a remapped client-only JAR.

### US-002 — Canonical module platform and inventory

- Define all 54 modules once with category, description, owner, settings, lifecycle, and functional-work signal.
- Generate CSV/Markdown matrices from the same registry contract.
- Acceptance: inventory test fails on any missing, duplicate, unowned, undescribed, untested, or no-op module.

### US-003 — Safe lifecycle, settings, profiles, and commands

- Persist settings, keybinds, favourites, layout, selected profile, and checkpoints with migration/recovery.
- Implement every `/wa` command and clear client-side errors.
- Acceptance: lifecycle, serialization, migration, bind/profile, repeated enable/disable, pause/resume/stop, disconnect/reconnect, and panic tests pass.

### US-004 — Responsive original ClickGUI

- Implement scalable draggable/collapsible panels, module/settings expansion, search, favourites, profiles, modals, tooltips, notifications, z-order, clamping, scrolling, and reset.
- Acceptance: deterministic pairwise/boundary harness proves all geometry assertions and produces current-commit evidence metadata.

### US-005 — Confirmed project automation

- Implement the full project state machine, dynamic replanning, bounded work budgets, checkpoints, interruption recovery, and explicit confirmation events.
- Acceptance: transition and fault-injection tests prove no attempted interaction increments confirmed progress.

### US-006 — Gather and pickup

- Implement loaded-chunk-only incremental target observation/ranking, safety/durability/hunger gates, tool selection, and the BREAK→OBSERVED→NAVIGATE→DELTA/EVENT→CONFIRMED pickup sequence.
- Acceptance: normal, stacked, water-motion, stolen, despawned, full, backpack, and filtered cases pass.

### US-007 — Craft and process

- Implement recursive recipe planning, deterministic priority, tags/alternatives/cycles/rounding/reservations/capacity, legitimate transaction intents, processing/fuel/workstation lifecycle, and inventory confirmation.
- Acceptance: recipe graph, cycle, ambiguity, quantities, reservations, fuel, blocked output, delayed return, and receipt tests pass.

### US-008 — Support-aware build and repair

- Implement build grouping/order, block-state equality, restock/gather/craft escalation, scaffolding ownership, checkpoints, obstacle/reach/player-shape adaptation, and conservative repair classification/policy.
- Acceptance: ordering/state/policy/multiblock/directional/interruption tests pass and unsafe destructive actions are denied by default.

### US-009 — Movement, player forms, rendering, HUD

- Model player dimensions/capabilities dynamically, provide dimension-aware path bounds, implement render/HUD owners with explicit graphics-state cleanup, and avoid unbounded scans.
- Acceptance: player-size bounds and render-state restoration tests pass; live profile checks remain required for installed stack compatibility.

### US-010 — Integrations and actual profile inventory

- Add absence-safe capability adapters and an inventory extractor for Fabric JAR metadata, mixins, entrypoints, dependencies, incompatibilities, and environment.
- Acceptance: minimal environment tests pass; exact-profile inventory and installed-integration tests pass only against the copied real profile.

### US-011 — Four-pass QA and release evidence

- Provide executable harnesses, timestamp/SHA/version/environment manifests, reports, contact-sheet tooling, fault injection, performance budgets, soak capture, and sanitized logs.
- Acceptance: no report can claim PASS without machine-readable successful evidence tied to the tested commit.

### US-012 — CI, packaging, and publication

- Add cross-platform build, Linux UI, release verification, archives, checksums, PR, and release automation.
- Acceptance: repository exists under `JonathanStGeorges`, branch and PR exist, checks are green, release artifacts match SHA, and release is published only after all gates pass.

## Non-goals

- Anti-cheat bypasses, server-side authority, fabricated inventory/world mutation, bundled third-party JARs, destructive repair by default, or claiming unseen chunks are known.

## Execution order

Bootstrap → contracts/tests → module platform → automation engines → GUI/commands → integrations/rendering → generated evidence → clean build/client → copied-profile live passes → package → publish → CI/PR/release → architect/deslop/reverify.
