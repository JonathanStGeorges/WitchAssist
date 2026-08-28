package dev.witchassist.automation;

import java.util.Objects;
import java.util.Set;

public record DepositTarget(String id, int freeCapacity, boolean loaded, int priority, Set<String> acceptedItemIds) {
    public DepositTarget {
        id = Objects.requireNonNull(id, "id");
        if (freeCapacity < 0) {
            throw new IllegalArgumentException("freeCapacity must be non-negative");
        }
        acceptedItemIds = Set.copyOf(acceptedItemIds);
    }

    public boolean accepts(String itemId) {
        return acceptedItemIds.isEmpty() || acceptedItemIds.contains(itemId);
    }
}
