package dev.witchassist.automation;

import java.util.Objects;
import java.util.Set;

public record ProjectState(
        ProjectPhase phase,
        Set<String> completedCheckpoints,
        boolean resourcesPending,
        boolean pickupPending,
        boolean processingPending,
        boolean craftingPending,
        boolean buildPending,
        boolean repairsPending,
        boolean depositPending,
        boolean cancelled
) {
    public ProjectState {
        phase = Objects.requireNonNull(phase, "phase");
        completedCheckpoints = Set.copyOf(completedCheckpoints);
    }

    public boolean complete() {
        return !resourcesPending
                && !pickupPending
                && !processingPending
                && !craftingPending
                && !buildPending
                && !repairsPending
                && !depositPending
                && !cancelled;
    }
}
