package dev.witchassist.automation;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

public final class ProjectPhaseEngine {
    private static final Map<ProjectPhase, String> CHECKPOINTS = checkpoints();

    public PhaseDecision advance(ProjectState state, WorkContext workContext) {
        workContext.consumeStep();
        if (state.cancelled()) {
            return new PhaseDecision(ProjectPhase.CANCELLED, List.of(), "project cancelled");
        }
        if (state.complete()) {
            return new PhaseDecision(ProjectPhase.COMPLETE, List.of(), "all work completed");
        }

        String currentCheckpoint = CHECKPOINTS.get(state.phase());
        if (currentCheckpoint != null
                && isStillPending(state.phase(), state)
                && !state.completedCheckpoints().contains(currentCheckpoint)) {
            return new PhaseDecision(state.phase(), List.of(currentCheckpoint), "checkpoint pending");
        }

        ProjectPhase nextPhase = nextPendingPhase(state);
        String nextCheckpoint = CHECKPOINTS.get(nextPhase);
        List<String> required = nextCheckpoint == null || state.completedCheckpoints().contains(nextCheckpoint)
                ? List.of()
                : List.of(nextCheckpoint);
        return new PhaseDecision(nextPhase, required, "selected next pending phase");
    }

    private static ProjectPhase nextPendingPhase(ProjectState state) {
        if (state.resourcesPending()) {
            return ProjectPhase.ACQUIRE_RESOURCES;
        }
        if (state.pickupPending()) {
            return ProjectPhase.PICKUP_CONFIRMATION;
        }
        if (state.processingPending()) {
            return ProjectPhase.PROCESS_RESOURCES;
        }
        if (state.craftingPending()) {
            return ProjectPhase.CRAFT_INTERMEDIATES;
        }
        if (state.buildPending()) {
            return ProjectPhase.BUILD_STRUCTURE;
        }
        if (state.repairsPending()) {
            return ProjectPhase.REPAIR_EQUIPMENT;
        }
        if (state.depositPending()) {
            return ProjectPhase.DEPOSIT_OUTPUT;
        }
        return ProjectPhase.COMPLETE;
    }

    private static boolean isStillPending(ProjectPhase phase, ProjectState state) {
        return switch (phase) {
            case ACQUIRE_RESOURCES -> state.resourcesPending();
            case PICKUP_CONFIRMATION -> state.pickupPending();
            case PROCESS_RESOURCES -> state.processingPending();
            case CRAFT_INTERMEDIATES -> state.craftingPending();
            case BUILD_STRUCTURE -> state.buildPending();
            case REPAIR_EQUIPMENT -> state.repairsPending();
            case DEPOSIT_OUTPUT -> state.depositPending();
            default -> false;
        };
    }

    private static Map<ProjectPhase, String> checkpoints() {
        EnumMap<ProjectPhase, String> checkpoints = new EnumMap<>(ProjectPhase.class);
        checkpoints.put(ProjectPhase.ACQUIRE_RESOURCES, "resources-secured");
        checkpoints.put(ProjectPhase.PICKUP_CONFIRMATION, "pickup-confirmed");
        checkpoints.put(ProjectPhase.PROCESS_RESOURCES, "processing-complete");
        checkpoints.put(ProjectPhase.CRAFT_INTERMEDIATES, "crafting-complete");
        checkpoints.put(ProjectPhase.BUILD_STRUCTURE, "build-complete");
        checkpoints.put(ProjectPhase.REPAIR_EQUIPMENT, "repairs-resolved");
        checkpoints.put(ProjectPhase.DEPOSIT_OUTPUT, "deposit-complete");
        return Map.copyOf(checkpoints);
    }
}
