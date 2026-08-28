package dev.witchassist.automation;

import java.util.List;

public record ResourceTargetRanking(List<ResourceTarget> rankedTargets, int scannedTargets, boolean scanLimitReached) {
    public ResourceTargetRanking {
        rankedTargets = List.copyOf(rankedTargets);
    }
}
