package dev.witchassist.automation;

import java.util.Map;
import java.util.Objects;

public record RecipeRequest(
        String targetItemId,
        int quantity,
        Map<String, Integer> inventory,
        Map<String, Integer> reservations,
        Map<String, String> pinnedRecipes
) {
    public RecipeRequest {
        targetItemId = Objects.requireNonNull(targetItemId, "targetItemId");
        if (quantity <= 0) {
            throw new IllegalArgumentException("quantity must be positive");
        }
        inventory = Map.copyOf(inventory);
        reservations = Map.copyOf(reservations);
        pinnedRecipes = Map.copyOf(pinnedRecipes);
    }
}
