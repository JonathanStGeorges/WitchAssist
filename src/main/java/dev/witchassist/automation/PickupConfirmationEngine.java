package dev.witchassist.automation;

public final class PickupConfirmationEngine {
    public PickupSequence observe(PickupSequence sequence, PickupObservation observation, WorkContext workContext) {
        workContext.consumeStep();
        if (sequence.terminal()) {
            return sequence;
        }

        int elapsedTicks = sequence.elapsedTicks() + 1;
        if (elapsedTicks > sequence.timeoutTicks()) {
            return new PickupSequence(
                    sequence.baselineInventoryCount(),
                    sequence.requestedQuantity(),
                    sequence.timeoutTicks(),
                    sequence.confirmationStableTicks(),
                    elapsedTicks,
                    sequence.lastObservedGain(),
                    sequence.stableGainTicks(),
                    PickupStatus.FAILED_TIMEOUT
            );
        }

        int observedGain = Math.max(0, observation.inventoryCount() - sequence.baselineInventoryCount());
        int stableGainTicks = observedGain == sequence.lastObservedGain() ? sequence.stableGainTicks() + 1 : 1;

        PickupStatus status = observedGain >= sequence.requestedQuantity()
                && (!observation.targetStillVisible() || stableGainTicks >= sequence.confirmationStableTicks())
                ? PickupStatus.CONFIRMED
                : observedGain > 0 ? PickupStatus.OBSERVED_INCREASE : PickupStatus.WAITING_FOR_PICKUP;

        return new PickupSequence(
                sequence.baselineInventoryCount(),
                sequence.requestedQuantity(),
                sequence.timeoutTicks(),
                sequence.confirmationStableTicks(),
                elapsedTicks,
                observedGain,
                stableGainTicks,
                status
        );
    }
}
