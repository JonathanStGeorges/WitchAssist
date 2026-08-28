package dev.witchassist.fixture;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class E2eFixtureValidatorTest {
    private static final String RESOURCE_PATH = "fixtures/witchassist-e2e-fixture.properties";
    private static final Set<String> CANONICAL_FAULT_NAMES = Set.of(
            "target_block_removed",
            "item_taken_before_pickup",
            "full_inventory",
            "tool_reaches_minimum_durability",
            "tool_breaks",
            "player_takes_damage",
            "hunger_below_threshold",
            "hostile_mob_approaches",
            "lava_blocks_route",
            "workstation_removed",
            "workstation_output_full",
            "recipe_ambiguous",
            "ingredient_protected",
            "chest_full",
            "player_manually_moved",
            "build_position_obstructed",
            "required_chunk_unloads",
            "disconnect",
            "reconnect",
            "dimension_change",
            "window_loses_focus",
            "gui_opened_during_automation",
            "wa_pause",
            "wa_resume",
            "wa_stop",
            "wa_panic");
    private static final Set<String> CANONICAL_SUPPORTED_INVARIANTS = Set.of(
            "no_stuck_movement_key",
            "no_stuck_mouse_action",
            "no_half_complete_screen_transaction",
            "no_false_completion",
            "consistent_checkpoint",
            "safe_resume",
            "clear_stop");

    @Test
    void loadsFixtureSpecWithTwentyThreeDeterministicSteps() {
        E2eFixtureSpec spec = E2eFixtureSpecLoader.load(RESOURCE_PATH);

        assertEquals(23, spec.steps().size());
    }

    @Test
    void schemaCompletenessValidationAcceptsTheCanonicalFixtureSpec() {
        E2eFixtureSpec spec = E2eFixtureSpecLoader.load(RESOURCE_PATH);

        assertDoesNotThrow(() -> E2eFixtureValidator.validateSchemaCompleteness(spec));
    }

    @Test
    void fixtureStepsCoverEveryRequestedCapabilityTag() {
        E2eFixtureSpec spec = E2eFixtureSpecLoader.load(RESOURCE_PATH);

        assertEquals(
                spec.requiredCoverageTags(),
                E2eFixtureValidator.coveredCapabilityTags(spec));
    }

    @Test
    void canonicalFixtureSpecDeclaresTheExactFaultSet() {
        E2eFixtureSpec spec = E2eFixtureSpecLoader.load(RESOURCE_PATH);

        assertEquals(
                CANONICAL_FAULT_NAMES,
                spec.faults().stream().map(FaultInjectionSpec::name).collect(java.util.stream.Collectors.toSet()));
    }

    @Test
    void canonicalFixtureSpecDeclaresTheExactSupportedInvariantSet() {
        E2eFixtureSpec spec = E2eFixtureSpecLoader.load(RESOURCE_PATH);

        assertEquals(CANONICAL_SUPPORTED_INVARIANTS, spec.supportedFaultInvariants());
    }

    @Test
    void everyFaultInjectionDefinesTheRequiredBaselineInvariants() {
        E2eFixtureSpec spec = E2eFixtureSpecLoader.load(RESOURCE_PATH);

        assertTrue(spec.faults().stream()
                .allMatch(fault -> fault.requiredInvariants().containsAll(E2eFixtureValidator.requiredBaselineInvariants())));
    }

    @Test
    void everyFaultInjectionDefinesExactlyOneTerminalInvariant() {
        E2eFixtureSpec spec = E2eFixtureSpecLoader.load(RESOURCE_PATH);

        assertTrue(spec.faults().stream()
                .allMatch(fault -> fault.requiredInvariants().stream()
                        .filter(E2eFixtureValidator.terminalInvariants()::contains)
                        .count() == 1));
    }

    @Test
    void liveExecutionValidationRejectsUnresolvedExternalSlots() {
        E2eFixtureSpec spec = E2eFixtureSpecLoader.load(RESOURCE_PATH);

        IllegalStateException error = assertThrows(
                IllegalStateException.class,
                () -> E2eFixtureValidator.validateLiveExecutionReadiness(spec));

        assertTrue(error.getMessage().contains("UNRESOLVED"));
    }

    @Test
    void liveExecutionValidationRejectsBlankResolvedSlotIdentifiers() {
        E2eFixtureSpec spec = E2eFixtureSpecLoader.load(RESOURCE_PATH)
                .withExternalSlots(List.of(
                        new ExternalSlotSpec("modded_block", "block_state", true, "RESOLVED", "   ", "replace-with-modpack-block-id"),
                        new ExternalSlotSpec("modded_crafted_ingredient", "ingredient", true, "RESOLVED", "resolved:item", "replace-with-modpack-crafted-ingredient-id")
                ));

        IllegalStateException error = assertThrows(
                IllegalStateException.class,
                () -> E2eFixtureValidator.validateLiveExecutionReadiness(spec));

        assertTrue(error.getMessage().contains("resolved identifier"));
    }

    @Test
    void liveExecutionValidationAcceptsResolvedExternalSlots() {
        E2eFixtureSpec spec = E2eFixtureSpecLoader.load(RESOURCE_PATH)
                .withExternalSlots(List.of(
                        new ExternalSlotSpec("modded_block", "block_state", true, "RESOLVED", "resolved:block", "replace-with-modpack-block-id"),
                        new ExternalSlotSpec("modded_crafted_ingredient", "ingredient", true, "RESOLVED", "resolved:ingredient", "replace-with-modpack-crafted-ingredient-id")
                ));

        assertDoesNotThrow(() -> E2eFixtureValidator.validateLiveExecutionReadiness(spec));
    }
}
