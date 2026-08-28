package dev.witchassist.automation;

public record RepairPolicy(int repairBelowPercent, int replaceBelowPercent, int maxRepairMaterialCost) {
    public RepairPolicy {
        if (repairBelowPercent < 0 || repairBelowPercent > 100) {
            throw new IllegalArgumentException("repairBelowPercent must be between 0 and 100");
        }
        if (replaceBelowPercent < 0 || replaceBelowPercent > repairBelowPercent) {
            throw new IllegalArgumentException("replaceBelowPercent must be between 0 and repairBelowPercent");
        }
        if (maxRepairMaterialCost < 0) {
            throw new IllegalArgumentException("maxRepairMaterialCost must be non-negative");
        }
    }

    public RepairDisposition classify(ItemCondition condition) {
        if (!condition.requiredForActiveWork() && condition.durabilityPercent() >= repairBelowPercent) {
            return RepairDisposition.IGNORE;
        }
        if (!condition.repairable()) {
            return condition.replacementAvailable() && condition.durabilityPercent() <= replaceBelowPercent
                    ? RepairDisposition.REPLACE
                    : RepairDisposition.DEFER;
        }
        if (condition.durabilityPercent() > repairBelowPercent) {
            return condition.requiredForActiveWork() ? RepairDisposition.DEFER : RepairDisposition.IGNORE;
        }
        if (condition.repairMaterialCost() > maxRepairMaterialCost) {
            return condition.replacementAvailable()
                    && condition.replacementMaterialCost() <= condition.repairMaterialCost()
                    ? RepairDisposition.REPLACE
                    : RepairDisposition.DEFER;
        }
        return condition.requiredForActiveWork() ? RepairDisposition.REPAIR_NOW : RepairDisposition.DEFER;
    }
}
