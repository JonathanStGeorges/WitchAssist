package dev.witchassist.automation;

public record ProcessingOrder(String recipeId, int requestedOutputUnits) {
    public ProcessingOrder {
        if (requestedOutputUnits <= 0) {
            throw new IllegalArgumentException("requestedOutputUnits must be positive");
        }
    }
}
