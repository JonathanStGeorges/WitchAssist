package dev.witchassist.automation;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public final class DepositPlanner {
    public DepositPlan plan(String itemId, int inventoryUnits, int reservedUnits, List<DepositTarget> targets, WorkContext workContext) {
        workContext.consumeStep();
        if (inventoryUnits < 0 || reservedUnits < 0) {
            throw new IllegalArgumentException("inventoryUnits and reservedUnits must be non-negative");
        }

        int preservedUnits = Math.min(inventoryUnits, reservedUnits);
        int remainingToDeposit = Math.max(0, inventoryUnits - preservedUnits);
        List<DepositAllocation> allocations = new ArrayList<>();

        for (DepositTarget target : targets.stream()
                .sorted(Comparator.comparingInt(DepositTarget::priority).thenComparing(DepositTarget::id))
                .toList()) {
            if (remainingToDeposit == 0) {
                break;
            }
            if (!target.loaded() || !target.accepts(itemId) || target.freeCapacity() == 0) {
                continue;
            }

            int allocation = Math.min(remainingToDeposit, target.freeCapacity());
            allocations.add(new DepositAllocation(target.id(), allocation));
            remainingToDeposit -= allocation;
        }

        int depositedUnits = allocations.stream().mapToInt(DepositAllocation::quantity).sum();
        int carriedUnits = inventoryUnits - depositedUnits;
        return new DepositPlan(preservedUnits, depositedUnits, carriedUnits, allocations);
    }
}
