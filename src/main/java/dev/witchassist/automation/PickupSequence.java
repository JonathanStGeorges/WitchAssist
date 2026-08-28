package dev.witchassist.automation;

public record PickupSequence(
        int baselineInventoryCount,
        int requestedQuantity,
        int timeoutTicks,
        int confirmationStableTicks,
        int elapsedTicks,
        int lastObservedGain,
        int stableGainTicks,
        PickupStatus status
) {
    public PickupSequence {
        if (requestedQuantity <= 0) {
            throw new IllegalArgumentException("requestedQuantity must be positive");
        }
        if (timeoutTicks <= 0) {
            throw new IllegalArgumentException("timeoutTicks must be positive");
        }
        if (confirmationStableTicks <= 0) {
            throw new IllegalArgumentException("confirmationStableTicks must be positive");
        }
    }

    public static PickupSequence start(int baselineInventoryCount, int requestedQuantity, int timeoutTicks, int confirmationStableTicks) {
        return new PickupSequence(
                baselineInventoryCount,
                requestedQuantity,
                timeoutTicks,
                confirmationStableTicks,
                0,
                0,
                0,
                PickupStatus.WAITING_FOR_PICKUP
        );
    }

    public boolean terminal() {
        return status == PickupStatus.CONFIRMED
                || status == PickupStatus.FAILED_TIMEOUT
                || status == PickupStatus.CANCELLED;
    }
}
