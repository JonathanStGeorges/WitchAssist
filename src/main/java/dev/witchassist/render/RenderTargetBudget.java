package dev.witchassist.render;

public final class RenderTargetBudget {
    private final int maxTargets;
    private int consumedTargets;

    public RenderTargetBudget(int maxTargets) {
        if (maxTargets <= 0) {
            throw new IllegalArgumentException("Render target budget must be positive");
        }
        this.maxTargets = maxTargets;
    }

    public void reserve(String targetId) {
        reserve(targetId, 1);
    }

    public void reserve(String targetId, int amount) {
        if (targetId == null || targetId.isBlank()) {
            throw new IllegalArgumentException("Render target id must not be blank");
        }
        if (amount <= 0) {
            throw new IllegalArgumentException("Render target reservation amount must be positive");
        }
        if (consumedTargets + amount > maxTargets) {
            throw new RenderBudgetExceededException(
                    "Render budget exceeded for target '" + targetId + "'. Requested " + amount + " of " + maxTargets + " remaining " + remainingTargets() + ".");
        }
        consumedTargets += amount;
    }

    public int maxTargets() {
        return maxTargets;
    }

    public int consumedTargets() {
        return consumedTargets;
    }

    public int remainingTargets() {
        return maxTargets - consumedTargets;
    }

    public static final class RenderBudgetExceededException extends RuntimeException {
        private RenderBudgetExceededException(String message) {
            super(message);
        }
    }
}
