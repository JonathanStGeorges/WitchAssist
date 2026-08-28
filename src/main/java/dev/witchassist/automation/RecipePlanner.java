package dev.witchassist.automation;

import java.util.ArrayDeque;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

public final class RecipePlanner {
    public RecipePlan plan(RecipeGraph graph, RecipeRequest request, WorkContext workContext) {
        Objects.requireNonNull(graph, "graph");
        Objects.requireNonNull(request, "request");
        Objects.requireNonNull(workContext, "workContext");

        PlanningState state = PlanningState.initial(request.inventory(), request.reservations());
        planRequirement(graph, request, request.targetItemId(), request.quantity(), new ArrayDeque<>(), state, workContext);
        return new RecipePlan(state.baseRequirements, state.recipeRuns, state.inventory);
    }

    private void planRequirement(
            RecipeGraph graph,
            RecipeRequest request,
            String itemId,
            int quantity,
            ArrayDeque<String> stack,
            PlanningState state,
            WorkContext workContext
    ) {
        workContext.consumeRecipeExpansion();
        int remaining = state.takeFromInventory(itemId, quantity);
        if (remaining == 0) {
            return;
        }
        if (stack.contains(itemId)) {
            throw new RecipeCycleException("Recipe cycle detected for " + itemId);
        }

        List<RecipeDefinition> recipes = orderedRecipes(graph, request, itemId);
        if (recipes.isEmpty()) {
            state.baseRequirements.merge(itemId, remaining, Integer::sum);
            return;
        }

        boolean pinned = request.pinnedRecipes().containsKey(itemId);
        RecipeCycleException cycleFailure = null;
        for (RecipeDefinition recipe : recipes) {
            PlanningState snapshot = state.copy();
            try {
                int batches = Math.ceilDiv(remaining, recipe.outputQuantity());
                state.recipeRuns.merge(recipe.id(), batches, Integer::sum);
                int leftover = batches * recipe.outputQuantity() - remaining;
                if (leftover > 0) {
                    state.inventory.merge(itemId, leftover, Integer::sum);
                }

                stack.addLast(itemId);
                for (RecipeIngredient ingredient : recipe.ingredients()) {
                    planRequirement(
                            graph,
                            request,
                            ingredient.itemId(),
                            ingredient.quantity() * batches,
                            stack,
                            state,
                            workContext
                    );
                }
                stack.removeLast();
                return;
            } catch (RecipeCycleException cycleException) {
                restore(state, snapshot);
                cycleFailure = cycleException;
                if (pinned) {
                    throw cycleException;
                }
            }
        }

        if (cycleFailure != null) {
            throw cycleFailure;
        }
        throw new RecipePlanningException("No viable recipe path for " + itemId);
    }

    private static List<RecipeDefinition> orderedRecipes(RecipeGraph graph, RecipeRequest request, String itemId) {
        List<RecipeDefinition> recipes = graph.recipesFor(itemId);
        String pinnedRecipeId = request.pinnedRecipes().get(itemId);
        if (pinnedRecipeId == null) {
            return recipes.stream()
                    .sorted(Comparator.comparing(RecipeDefinition::id))
                    .toList();
        }

        return recipes.stream()
                .filter(recipe -> recipe.id().equals(pinnedRecipeId))
                .findFirst()
                .map(List::of)
                .orElseThrow(() -> new RecipePlanningException("Pinned recipe not found: " + pinnedRecipeId));
    }

    private static void restore(PlanningState target, PlanningState snapshot) {
        target.baseRequirements.clear();
        target.baseRequirements.putAll(snapshot.baseRequirements);
        target.recipeRuns.clear();
        target.recipeRuns.putAll(snapshot.recipeRuns);
        target.inventory.clear();
        target.inventory.putAll(snapshot.inventory);
    }

    private static final class PlanningState {
        private final Map<String, Integer> baseRequirements;
        private final Map<String, Integer> recipeRuns;
        private final Map<String, Integer> inventory;

        private PlanningState(Map<String, Integer> baseRequirements, Map<String, Integer> recipeRuns, Map<String, Integer> inventory) {
            this.baseRequirements = baseRequirements;
            this.recipeRuns = recipeRuns;
            this.inventory = inventory;
        }

        private static PlanningState initial(Map<String, Integer> inventory, Map<String, Integer> reservations) {
            Map<String, Integer> effectiveInventory = new HashMap<>();
            for (Map.Entry<String, Integer> entry : inventory.entrySet()) {
                int reserved = reservations.getOrDefault(entry.getKey(), 0);
                int available = Math.max(0, entry.getValue() - reserved);
                if (available > 0) {
                    effectiveInventory.put(entry.getKey(), available);
                }
            }
            return new PlanningState(new HashMap<>(), new HashMap<>(), effectiveInventory);
        }

        private PlanningState copy() {
            return new PlanningState(
                    new HashMap<>(baseRequirements),
                    new HashMap<>(recipeRuns),
                    new HashMap<>(inventory)
            );
        }

        private int takeFromInventory(String itemId, int quantity) {
            int available = inventory.getOrDefault(itemId, 0);
            int consumed = Math.min(available, quantity);
            if (consumed > 0) {
                int remainingAvailable = available - consumed;
                if (remainingAvailable == 0) {
                    inventory.remove(itemId);
                } else {
                    inventory.put(itemId, remainingAvailable);
                }
            }
            return quantity - consumed;
        }
    }
}
