package dev.witchassist.render;

public final class HudRenderSession implements AutoCloseable {
    private final HudOwnerContract owner;
    private final RenderTargetBudget budget;
    private final GraphicsStateGuard graphicsStateGuard;
    private boolean closed;

    private HudRenderSession(HudOwnerContract owner, GraphicsStateAccess graphicsStateAccess) {
        this.owner = owner;
        this.budget = new RenderTargetBudget(owner.maxTargetsPerFrame());
        this.graphicsStateGuard = GraphicsStateGuard.capture(graphicsStateAccess);
    }

    public static HudRenderSession begin(HudOwnerContract owner, GraphicsStateAccess graphicsStateAccess) {
        if (owner == null) {
            throw new IllegalArgumentException("HUD owner contract must not be null");
        }
        if (graphicsStateAccess == null) {
            throw new IllegalArgumentException("Graphics state access must not be null");
        }
        return new HudRenderSession(owner, graphicsStateAccess);
    }

    public RenderAllocation allocate(String targetId) {
        return allocate(targetId, 1);
    }

    public RenderAllocation allocate(String targetId, int targetCost) {
        ensureOpen();
        budget.reserve(targetId, targetCost);
        return new RenderAllocation(owner.ownerId(), owner.anchor(), owner.visibility(), targetId, targetCost, budget.remainingTargets());
    }

    public HudOwnerContract owner() {
        return owner;
    }

    public RenderTargetBudget budget() {
        return budget;
    }

    private void ensureOpen() {
        if (closed) {
            throw new IllegalStateException("HUD render session is already closed");
        }
    }

    @Override
    public void close() {
        if (closed) {
            return;
        }
        graphicsStateGuard.close();
        closed = true;
    }

    public record RenderAllocation(
            String ownerId,
            HudOverlayAnchor anchor,
            HudVisibility visibility,
            String targetId,
            int targetCost,
            int remainingTargets) {
    }
}
