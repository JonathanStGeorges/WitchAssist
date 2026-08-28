package dev.witchassist.integration;

import java.util.Comparator;
import java.util.List;

public record CapabilitySnapshot(List<CapabilityStatus> statuses) {
    public CapabilitySnapshot {
        if (statuses == null) {
            throw new IllegalArgumentException("Capability statuses must not be null");
        }
        statuses = List.copyOf(statuses);
    }

    public List<CapabilityStatus> sortedStatuses() {
        return statuses.stream()
                .sorted(Comparator.comparing(status -> status.definition().displayName()))
                .toList();
    }

    public long count(CapabilityState state) {
        return statuses.stream().filter(status -> status.state() == state).count();
    }
}
