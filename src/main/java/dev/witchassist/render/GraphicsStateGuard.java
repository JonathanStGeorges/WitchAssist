package dev.witchassist.render;

public final class GraphicsStateGuard implements AutoCloseable {
    private final GraphicsStateAccess graphicsStateAccess;
    private final GraphicsStateSnapshot snapshot;
    private boolean closed;

    private GraphicsStateGuard(GraphicsStateAccess graphicsStateAccess) {
        this.graphicsStateAccess = graphicsStateAccess;
        this.snapshot = graphicsStateAccess.snapshot();
    }

    public static GraphicsStateGuard capture(GraphicsStateAccess graphicsStateAccess) {
        if (graphicsStateAccess == null) {
            throw new IllegalArgumentException("Graphics state access must not be null");
        }
        return new GraphicsStateGuard(graphicsStateAccess);
    }

    public GraphicsStateSnapshot snapshot() {
        return snapshot;
    }

    @Override
    public void close() {
        if (closed) {
            return;
        }
        graphicsStateAccess.restore(snapshot);
        closed = true;
    }
}
