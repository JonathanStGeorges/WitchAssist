package dev.witchassist.automation;

import java.util.Objects;

public final class WorkContext {
    private final WorkBudget budget;
    private final CancellationToken cancellationToken;
    private int stepsUsed;
    private int scansUsed;
    private int recipeExpansionsUsed;

    public WorkContext(WorkBudget budget, CancellationToken cancellationToken) {
        this.budget = Objects.requireNonNull(budget, "budget");
        this.cancellationToken = Objects.requireNonNull(cancellationToken, "cancellationToken");
    }

    public void consumeStep() {
        ensureActive();
        int attempted = stepsUsed + 1;
        if (attempted > budget.maxSteps()) {
            throw new BudgetExceededException("step", attempted, budget.maxSteps());
        }
        stepsUsed = attempted;
    }

    public void consumeScans(int count) {
        ensureActive();
        if (count < 0) {
            throw new IllegalArgumentException("count must be non-negative");
        }
        int attempted = scansUsed + count;
        if (attempted > budget.maxScans()) {
            throw new BudgetExceededException("scan", attempted, budget.maxScans());
        }
        scansUsed = attempted;
    }

    public void consumeRecipeExpansion() {
        ensureActive();
        int attempted = recipeExpansionsUsed + 1;
        if (attempted > budget.maxRecipeExpansions()) {
            throw new BudgetExceededException("recipe expansion", attempted, budget.maxRecipeExpansions());
        }
        recipeExpansionsUsed = attempted;
    }

    public WorkUsage usage() {
        return new WorkUsage(stepsUsed, scansUsed, recipeExpansionsUsed);
    }

    private void ensureActive() {
        if (cancellationToken.isCancelled()) {
            throw new WorkCancelledException();
        }
    }
}
