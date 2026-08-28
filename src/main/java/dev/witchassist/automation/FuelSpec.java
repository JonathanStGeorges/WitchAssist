package dev.witchassist.automation;

public record FuelSpec(String fuelItemId, int burnTicksPerUnit) {
    public FuelSpec {
        if (burnTicksPerUnit <= 0) {
            throw new IllegalArgumentException("burnTicksPerUnit must be positive");
        }
    }
}
