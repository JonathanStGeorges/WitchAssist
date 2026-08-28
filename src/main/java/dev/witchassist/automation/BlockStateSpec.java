package dev.witchassist.automation;

import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;

public record BlockStateSpec(String blockId, Map<String, String> properties) {
    public BlockStateSpec {
        blockId = Objects.requireNonNull(blockId, "blockId");
        properties = Map.copyOf(new TreeMap<>(properties));
    }
}
