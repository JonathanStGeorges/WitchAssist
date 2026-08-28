package dev.witchassist.fixture;

import java.util.List;
import java.util.Set;

record E2eFixtureSpec(
        String schemaVersion,
        String fixtureId,
        String executionStatus,
        int declaredStepCount,
        Set<String> requiredCoverageTags,
        Set<String> supportedFaultInvariants,
        List<FixtureStepSpec> steps,
        List<FaultInjectionSpec> faults,
        List<ExternalSlotSpec> externalSlots) {

    E2eFixtureSpec withExternalSlots(List<ExternalSlotSpec> replacementExternalSlots) {
        return new E2eFixtureSpec(
                schemaVersion,
                fixtureId,
                executionStatus,
                declaredStepCount,
                requiredCoverageTags,
                supportedFaultInvariants,
                steps,
                faults,
                replacementExternalSlots);
    }
}

record FixtureStepSpec(
        int order,
        String name,
        String action,
        Set<String> covers) {
}

record FaultInjectionSpec(
        String name,
        String trigger,
        Set<String> requiredInvariants) {
}

record ExternalSlotSpec(
        String name,
        String kind,
        boolean requiredForLiveExecution,
        String resolutionStatus,
        String resolvedIdentifier,
        String resolutionHint) {
}
