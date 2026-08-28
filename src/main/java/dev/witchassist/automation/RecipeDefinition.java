package dev.witchassist.automation;

import java.util.List;
import java.util.Objects;

public record RecipeDefinition(String id, String outputItemId, int outputQuantity, List<RecipeIngredient> ingredients) {
    public RecipeDefinition {
        id = Objects.requireNonNull(id, "id");
        outputItemId = Objects.requireNonNull(outputItemId, "outputItemId");
        if (outputQuantity <= 0) {
            throw new IllegalArgumentException("outputQuantity must be positive");
        }
        ingredients = List.copyOf(ingredients);
    }
}
