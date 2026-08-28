package dev.witchassist.automation;

import java.util.List;
import java.util.Objects;

public record PhaseDecision(ProjectPhase phase, List<String> requiredCheckpoints, String reason) {
    public PhaseDecision {
        phase = Objects.requireNonNull(phase, "phase");
        requiredCheckpoints = List.copyOf(requiredCheckpoints);
        reason = Objects.requireNonNull(reason, "reason");
    }
}
