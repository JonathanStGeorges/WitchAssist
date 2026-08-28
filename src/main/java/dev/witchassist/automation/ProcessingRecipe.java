package dev.witchassist.automation;

import java.util.Objects;

public record ProcessingRecipe(
        String id,
        String inputItemId,
        int inputPerJob,
        String outputItemId,
        int outputPerJob,
        int processingTicksPerJob
) {
    public ProcessingRecipe {
        id = Objects.requireNonNull(id, "id");
        inputItemId = Objects.requireNonNull(inputItemId, "inputItemId");
        outputItemId = Objects.requireNonNull(outputItemId, "outputItemId");
        if (inputPerJob <= 0 || outputPerJob <= 0 || processingTicksPerJob <= 0) {
            throw new IllegalArgumentException("job counts and ticks must be positive");
        }
    }
}
