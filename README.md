# WitchAssist

> **Development baseline — not a completed release.** The repository currently proves deterministic contracts, lifecycle cleanup, planners, GUI geometry, and minimal Fabric startup. The 54 advertised modules do not yet have 54 distinct Minecraft execution implementations, and full Witchy-profile validation is blocked until the exact profile is available.

WitchAssist is a client-only Fabric 1.21.1 mod for project-oriented gathering, crafting, processing, building, schematic verification, movement assistance, rendering, and HUD feedback in the Witchy Modpack.

The project is designed around one safety rule: an attempted interaction is not progress. Inventory work is confirmed by observed inventory changes, and build work is confirmed by client world updates whose block state equals the expected schematic state.

## Requirements

- Minecraft 1.21.1
- Java 21
- Fabric Loader and Fabric API
- Optional integrations are detected at runtime and must remain safe when absent

Third-party mod JARs and private Minecraft/profile data are never stored in this repository.

## Controls

| Input | Action |
| --- | --- |
| Right Shift | Open or close WitchAssist |
| End | Stop all WitchAssist automation and release owned input/state |
| Left click | Toggle a module |
| Right click | Expand module settings; collapse a category header |
| Middle click | Capture a module keybind |
| Header drag | Move a category panel |
| Mouse wheel | Scroll the panel under the pointer |
| Escape | Close a modal or the GUI |

## Commands

```text
/wa gui
/wa project start|pause|resume|stop|status|replan
/wa gather schematic
/wa gather <item> <amount>
/wa craft <item> <amount>
/wa craft queue|stop
/wa build start|pause|resume|stop|repair|status
/wa schematic select|materials|verify
/wa module <module> on|off
/wa module list
/wa bind <module> <key>
/wa profile save|load <name>
/wa profile list
/wa gui reset
/wa status
/wa panic
```

Command errors are reported client-side and do not propagate as game exceptions.

## Build and test

```bash
./gradlew clean test build
```

Use Java 21. The remapped production JAR is written under `build/libs/`.

The repository separates three evidence levels:

- Domain/geometry tests prove deterministic planners, lifecycle cleanup, command parsing, and layout constraints without inventing Minecraft state.
- Minimal-client tests prove Fabric loads the built JAR.
- Full-profile tests prove installed integrations and server-accepted behavior against a disposable copy of the exact Witchy Modpack.

The release gate fails closed if the exact profile inventory or any of the four pass reports is absent or not `PASS`. Current status is recorded under [`docs/testing`](docs/testing) and [`docs/compatibility`](docs/compatibility).

## Architecture

- `core` — canonical 54-module registry, settings, lifecycle, persistence records, panic cleanup, and module matrix generation
- `automation` — confirmation-driven phase, pickup, resource, recipe, processing, build, repair, deposit, and navigation domain engines
- `runtime` — project/session state, checkpoints, command façade, bounded ticks, disconnect/reconnect, and cleanup ownership
- `gui` — scale conversion, panel geometry, hit testing, clipping, z-order, search/profile/favourite state, and the Minecraft screen adapter
- `integration` — injected, absence-safe optional capability detection
- `fabric` — real client observations and input/client-thread adapters
- `render` — bounded render/HUD ownership and graphics-state restoration guards

## Profile inventory

Once a copied profile exists, generate its sanitized metadata inventory without copying any JARs:

```bash
python3 tools/witchy_inventory.py \
  "/path/to/Witchy Modpack/mods" \
  --json-output docs/compatibility/WITCHY_MODPACK_INVENTORY.json \
  --markdown-output docs/compatibility/WITCHY_MODPACK_INVENTORY.md
```

## Safety defaults

- Destructive repair and extra-block removal are off by default.
- Containers with contents, named items/blocks, favourites, tools, food, reserved materials, enchanted items, and emergency supplies are protected.
- Resource discovery is loaded-client-data-only and work-budgeted.
- Optional adapters never become hard runtime dependencies.
- Pause, disconnect, disable, and panic release every owned key, task, transaction, and interaction handle.

## License

MIT. Optional third-party mods retain their own licenses and are not bundled.
