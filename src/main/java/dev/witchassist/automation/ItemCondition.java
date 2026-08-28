package dev.witchassist.automation;

public record ItemCondition(
        String itemId,
        int durabilityPercent,
        boolean repairable,
        boolean requiredForActiveWork,
        int repairMaterialCost,
        int replacementMaterialCost,
        boolean replacementAvailable
) {
    public ItemCondition {
        if (durabilityPercent < 0 || durabilityPercent > 100) {
            throw new IllegalArgumentException("durabilityPercent must be between 0 and 100");
        }
        if (repairMaterialCost < 0 || replacementMaterialCost < 0) {
            throw new IllegalArgumentException("material costs must be non-negative");
        }
    }
}
