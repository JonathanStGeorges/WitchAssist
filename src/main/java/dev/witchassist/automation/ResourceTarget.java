package dev.witchassist.automation;

public record ResourceTarget(
        String id,
        int availableUnits,
        int distance,
        boolean loaded,
        int hazardScore,
        boolean preferred
) {
}
