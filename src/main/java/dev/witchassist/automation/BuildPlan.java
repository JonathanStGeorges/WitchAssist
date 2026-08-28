package dev.witchassist.automation;

import java.util.List;

public record BuildPlan(List<BuildBlock> orderedBlocks) {
    public BuildPlan {
        orderedBlocks = List.copyOf(orderedBlocks);
    }
}
