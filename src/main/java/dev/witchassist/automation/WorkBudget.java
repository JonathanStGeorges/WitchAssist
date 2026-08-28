package dev.witchassist.automation;

public record WorkBudget(int maxSteps, int maxScans, int maxRecipeExpansions) {
    public WorkBudget {
        if (maxSteps <= 0) {
            throw new IllegalArgumentException("maxSteps must be positive");
        }
        if (maxScans <= 0) {
            throw new IllegalArgumentException("maxScans must be positive");
        }
        if (maxRecipeExpansions <= 0) {
            throw new IllegalArgumentException("maxRecipeExpansions must be positive");
        }
    }

    public static WorkBudget unlimited() {
        return new WorkBudget(Integer.MAX_VALUE, Integer.MAX_VALUE, Integer.MAX_VALUE);
    }
}
