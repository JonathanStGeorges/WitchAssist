package dev.witchassist.automation;

public record ResourceScanSpec(boolean loadedOnly, int maxTargetsToScan, int maxDistance) {
    public ResourceScanSpec {
        if (maxTargetsToScan <= 0) {
            throw new IllegalArgumentException("maxTargetsToScan must be positive");
        }
        if (maxDistance < 0) {
            throw new IllegalArgumentException("maxDistance must be non-negative");
        }
    }
}
