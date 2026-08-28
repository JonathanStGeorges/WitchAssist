package dev.witchassist.render;

public interface GraphicsStateAccess {
    GraphicsStateSnapshot snapshot();

    void restore(GraphicsStateSnapshot snapshot);
}
