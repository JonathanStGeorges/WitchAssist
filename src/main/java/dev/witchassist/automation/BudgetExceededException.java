package dev.witchassist.automation;

public final class BudgetExceededException extends RuntimeException {
    public BudgetExceededException(String budgetType, int attempted, int limit) {
        super("%s budget exceeded: attempted %d, limit %d".formatted(budgetType, attempted, limit));
    }
}
