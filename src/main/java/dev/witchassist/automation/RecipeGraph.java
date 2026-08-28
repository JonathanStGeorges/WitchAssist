package dev.witchassist.automation;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

public final class RecipeGraph {
    private final Map<String, List<RecipeDefinition>> recipesByOutput;

    public RecipeGraph(Collection<RecipeDefinition> recipes) {
        Objects.requireNonNull(recipes, "recipes");
        this.recipesByOutput = recipes.stream()
                .collect(Collectors.groupingBy(RecipeDefinition::outputItemId))
                .entrySet()
                .stream()
                .collect(Collectors.toUnmodifiableMap(Map.Entry::getKey, entry -> List.copyOf(entry.getValue())));
    }

    public List<RecipeDefinition> recipesFor(String outputItemId) {
        return recipesByOutput.getOrDefault(outputItemId, List.of());
    }
}
