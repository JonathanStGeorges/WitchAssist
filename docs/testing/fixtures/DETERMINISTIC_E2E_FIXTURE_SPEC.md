# Deterministic E2E fixture specification

- Date: 2026-08-28
- Status: `EXTERNAL_DEPENDENCIES_REQUIRED`
- Machine-readable source: `src/test/resources/fixtures/witchassist-e2e-fixture.properties`
- Validator coverage: `src/test/java/dev/witchassist/fixture/E2eFixtureValidatorTest.java`

## Scope

This fixture spec defines a deterministic, test-only end-to-end scenario for the automation pass that exercises:

- full blocks, multi-axis logs, stairs, slabs, doors, trapdoors, fences, walls, torches, lanterns, glass, gravity blocks, waterlogging, redstone, bed-style multiblocks, and directional placement
- direct, crafted, and smelted material acquisition
- crafting table, furnace, and alternative valid ingredient inputs
- runs that exceed hotbar capacity and require deposit or restock
- owned scaffolding requirements for upper placements

## External slots

Two required externally resolved slots are intentionally left unresolved in the canonical fixture:

- `modded_block`
- `modded_crafted_ingredient`

The validator rejects live execution while either slot remains unresolved or lacks a concrete identifier. No mod IDs are invented here, and this spec does not claim a live pass result.

## Deterministic sequence

The canonical sequence contains 23 ordered steps:

1. place full-block foundation
2. orient multi-axis logs
3. place stair corners
4. place slab transitions
5. hang door pair
6. toggle trapdoor pair
7. connect fence run
8. connect wall run
9. attach wall torch
10. hang lantern support
11. fill glass window
12. settle gravity column
13. waterlog stair channel
14. lay redstone stub
15. assemble bed multiblock
16. gather direct build materials
17. craft alternative planks at table
18. smelt furnace outputs
19. craft alternative torches
20. restock beyond hotbar capacity
21. deposit bulk overflow
22. place owned scaffolding
23. resume after deposit cycle

## Fault injections

The validator enforces the following exact canonical fault set:

- `target_block_removed`
- `item_taken_before_pickup`
- `full_inventory`
- `tool_reaches_minimum_durability`
- `tool_breaks`
- `player_takes_damage`
- `hunger_below_threshold`
- `hostile_mob_approaches`
- `lava_blocks_route`
- `workstation_removed`
- `workstation_output_full`
- `recipe_ambiguous`
- `ingredient_protected`
- `chest_full`
- `player_manually_moved`
- `build_position_obstructed`
- `required_chunk_unloads`
- `disconnect`
- `reconnect`
- `dimension_change`
- `window_loses_focus`
- `gui_opened_during_automation`
- `wa_pause`
- `wa_resume`
- `wa_stop`
- `wa_panic`

Each fault must declare the baseline invariants:

- `no_stuck_movement_key`
- `no_stuck_mouse_action`
- `no_half_complete_screen_transaction`
- `no_false_completion`
- `consistent_checkpoint`

Each fault must also declare exactly one terminal invariant:

- `safe_resume`
- `clear_stop`

Supported invariant set:

- `no_stuck_movement_key`
- `no_stuck_mouse_action`
- `no_half_complete_screen_transaction`
- `no_false_completion`
- `consistent_checkpoint`
- `safe_resume`
- `clear_stop`

The machine-readable fixture rejects drift from this exact fault-name set or invariant vocabulary.
