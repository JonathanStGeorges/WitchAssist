package dev.witchassist.automation;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

public final class ProcessingPlanner {
    public ProcessingPlan plan(
            List<ProcessingRecipe> recipes,
            List<ProcessingOrder> orders,
            Map<String, Integer> availableInputs,
            FuelSpec fuelSpec,
            WorkContext workContext
    ) {
        Objects.requireNonNull(recipes, "recipes");
        Objects.requireNonNull(orders, "orders");
        Objects.requireNonNull(availableInputs, "availableInputs");
        Objects.requireNonNull(fuelSpec, "fuelSpec");
        Objects.requireNonNull(workContext, "workContext");

        Map<String, ProcessingRecipe> recipesById = recipes.stream()
                .collect(HashMap::new, (map, recipe) -> map.put(recipe.id(), recipe), HashMap::putAll);
        Map<String, Integer> inputs = new HashMap<>(availableInputs);
        List<ProcessingJobPlan> jobPlans = new ArrayList<>();
        int requiredFuelTicks = 0;

        for (ProcessingOrder order : orders) {
            workContext.consumeStep();
            ProcessingRecipe recipe = recipesById.get(order.recipeId());
            if (recipe == null) {
                throw new IllegalArgumentException("Unknown processing recipe: " + order.recipeId());
            }

            int desiredJobs = Math.ceilDiv(order.requestedOutputUnits(), recipe.outputPerJob());
            int availableJobs = inputs.getOrDefault(recipe.inputItemId(), 0) / recipe.inputPerJob();
            int readyJobs = Math.min(desiredJobs, availableJobs);
            int delayedJobs = desiredJobs - readyJobs;
            int consumedInputs = readyJobs * recipe.inputPerJob();

            if (consumedInputs > 0) {
                inputs.put(recipe.inputItemId(), inputs.get(recipe.inputItemId()) - consumedInputs);
            }

            requiredFuelTicks += readyJobs * recipe.processingTicksPerJob();
            jobPlans.add(new ProcessingJobPlan(
                    recipe.id(),
                    desiredJobs,
                    readyJobs,
                    delayedJobs,
                    readyJobs * recipe.outputPerJob()
            ));
        }

        int fuelUnits = Math.ceilDiv(requiredFuelTicks, fuelSpec.burnTicksPerUnit());
        return new ProcessingPlan(jobPlans, fuelUnits, requiredFuelTicks);
    }
}
