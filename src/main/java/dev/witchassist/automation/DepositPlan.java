package dev.witchassist.automation;

import java.util.List;

public record DepositPlan(int preservedUnits, int depositedUnits, int carriedUnits, List<DepositAllocation> allocations) {
    public DepositPlan {
        allocations = List.copyOf(allocations);
    }
}
