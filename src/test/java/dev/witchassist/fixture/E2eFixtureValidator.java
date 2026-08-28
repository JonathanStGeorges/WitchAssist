package dev.witchassist.fixture;

import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Set;

final class E2eFixtureValidator {
    private static final Set<String> ALLOWED_RESOLUTION_STATUSES = Set.of("UNRESOLVED", "RESOLVED");
    private static final Set<String> REQUIRED_BASELINE_INVARIANTS = Set.of(
            "no_stuck_movement_key",
            "no_stuck_mouse_action",
            "no_half_complete_screen_transaction",
            "no_false_completion",
            "consistent_checkpoint");
    private static final Set<String> TERMINAL_INVARIANTS = Set.of("safe_resume", "clear_stop");

    private E2eFixtureValidator() {
    }

    static void validateSchemaCompleteness(E2eFixtureSpec spec) {
        requireText(spec.schemaVersion(), "schemaVersion");
        requireText(spec.fixtureId(), "fixtureId");
        requireText(spec.executionStatus(), "executionStatus");
        require(!spec.requiredCoverageTags().isEmpty(), "Fixture spec must declare required coverage tags");
        require(!spec.supportedFaultInvariants().isEmpty(), "Fixture spec must declare supported fault invariants");
        require(spec.declaredStepCount() == spec.steps().size(), "Declared step count does not match step definitions");
        require(!spec.faults().isEmpty(), "Fixture spec must declare fault injections");
        require(!spec.externalSlots().isEmpty(), "Fixture spec must declare external slots");

        Set<Integer> stepOrders = new LinkedHashSet<>();
        Set<String> stepNames = new LinkedHashSet<>();
        for (FixtureStepSpec step : spec.steps()) {
            require(stepOrders.add(step.order()), "Duplicate fixture step order: " + step.order());
            require(stepNames.add(step.name()), "Duplicate fixture step name: " + step.name());
            requireText(step.name(), "step.name");
            requireText(step.action(), "step.action");
            require(!step.covers().isEmpty(), "Fixture step must cover at least one capability tag: " + step.name());
            require(spec.requiredCoverageTags().containsAll(step.covers()),
                    "Fixture step declares unsupported capability tags: " + step.name());
        }

        require(coveredCapabilityTags(spec).equals(spec.requiredCoverageTags()),
                "Fixture steps do not cover the exact required capability set");

        Set<String> faultNames = new LinkedHashSet<>();
        for (FaultInjectionSpec fault : spec.faults()) {
            require(faultNames.add(fault.name()), "Duplicate fault injection name: " + fault.name());
            requireText(fault.name(), "fault.name");
            requireText(fault.trigger(), "fault.trigger");
            require(!fault.requiredInvariants().isEmpty(),
                    "Fault injection must declare invariants: " + fault.name());
            require(spec.supportedFaultInvariants().containsAll(fault.requiredInvariants()),
                    "Fault injection references unsupported invariants: " + fault.name());
            require(fault.requiredInvariants().containsAll(REQUIRED_BASELINE_INVARIANTS),
                    "Fault injection is missing a baseline invariant: " + fault.name());
            long terminalInvariantCount = fault.requiredInvariants().stream()
                    .filter(TERMINAL_INVARIANTS::contains)
                    .count();
            require(terminalInvariantCount == 1,
                    "Fault injection must declare exactly one terminal invariant: " + fault.name());
        }

        Set<String> slotNames = new LinkedHashSet<>();
        for (ExternalSlotSpec slot : spec.externalSlots()) {
            require(slotNames.add(slot.name()), "Duplicate external slot name: " + slot.name());
            requireText(slot.name(), "externalSlot.name");
            requireText(slot.kind(), "externalSlot.kind");
            requireText(slot.resolutionHint(), "externalSlot.resolutionHint");
            require(ALLOWED_RESOLUTION_STATUSES.contains(slot.resolutionStatus().toUpperCase(Locale.ROOT)),
                    "Unsupported external slot resolution status: " + slot.name());
        }
    }

    static void validateLiveExecutionReadiness(E2eFixtureSpec spec) {
        validateSchemaCompleteness(spec);
        for (ExternalSlotSpec slot : spec.externalSlots()) {
            if (!slot.requiredForLiveExecution()) {
                continue;
            }
            require("RESOLVED".equalsIgnoreCase(slot.resolutionStatus()),
                    "Live execution blocked: external slot " + slot.name() + " is " + slot.resolutionStatus());
            require(!slot.resolvedIdentifier().isBlank(),
                    "Live execution blocked: external slot " + slot.name() + " has no resolved identifier");
        }
    }

    static Set<String> coveredCapabilityTags(E2eFixtureSpec spec) {
        LinkedHashSet<String> covered = new LinkedHashSet<>();
        for (FixtureStepSpec step : spec.steps()) {
            covered.addAll(step.covers());
        }
        return covered;
    }

    static Set<String> requiredBaselineInvariants() {
        return REQUIRED_BASELINE_INVARIANTS;
    }

    static Set<String> terminalInvariants() {
        return TERMINAL_INVARIANTS;
    }

    private static void require(boolean condition, String message) {
        if (!condition) {
            throw new IllegalStateException(message);
        }
    }

    private static void requireText(String value, String label) {
        require(value != null && !value.isBlank(), "Missing required text field: " + label);
    }
}
