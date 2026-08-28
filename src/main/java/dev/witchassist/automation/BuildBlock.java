package dev.witchassist.automation;

import java.util.Objects;
import java.util.Set;

public record BuildBlock(String id, BlockStateSpec desiredState, Set<String> supportIds, PlacementMode placementMode) {
    public BuildBlock {
        id = Objects.requireNonNull(id, "id");
        desiredState = Objects.requireNonNull(desiredState, "desiredState");
        supportIds = Set.copyOf(supportIds);
        placementMode = Objects.requireNonNull(placementMode, "placementMode");
    }
}
