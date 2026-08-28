package dev.witchassist.automation;

import java.util.Map;

public record RecipePlan(
        Map<String, Integer> baseRequirements,
        Map<String, Integer> recipeRuns,
        Map<String, Integer> remainingInventory
) {
    public RecipePlan {
        baseRequirements = Map.copyOf(baseRequirements);
        recipeRuns = Map.copyOf(recipeRuns);
        remainingInventory = Map.copyOf(remainingInventory);
    }
}
