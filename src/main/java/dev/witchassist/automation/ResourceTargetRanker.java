package dev.witchassist.automation;

import java.util.Comparator;
import java.util.List;

public final class ResourceTargetRanker {
    private static final Comparator<ResourceTarget> RANKING = Comparator
            .comparing(ResourceTarget::preferred).reversed()
            .thenComparing(ResourceTarget::availableUnits, Comparator.reverseOrder())
            .thenComparing(ResourceTarget::distance)
            .thenComparing(ResourceTarget::hazardScore)
            .thenComparing(ResourceTarget::id);

    public ResourceTargetRanking rank(List<ResourceTarget> candidates, ResourceScanSpec scanSpec, WorkContext workContext) {
        List<ResourceTarget> scanned = candidates.stream()
                .limit(scanSpec.maxTargetsToScan())
                .toList();
        workContext.consumeScans(scanned.size());
        List<ResourceTarget> ranked = scanned.stream()
                .filter(target -> !scanSpec.loadedOnly() || target.loaded())
                .filter(target -> target.distance() <= scanSpec.maxDistance())
                .sorted(RANKING)
                .toList();
        return new ResourceTargetRanking(ranked, scanned.size(), candidates.size() > scanned.size());
    }
}
