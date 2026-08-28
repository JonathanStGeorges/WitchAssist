package dev.witchassist.render;

import java.util.Map;

public record GraphicsStateSnapshot(Map<String, String> values) {
    public GraphicsStateSnapshot {
        if (values == null) {
            throw new IllegalArgumentException("Graphics state snapshot must not be null");
        }
        values = Map.copyOf(values);
    }
}
