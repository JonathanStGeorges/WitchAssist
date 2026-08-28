package dev.witchassist.core;

import java.io.Serializable;
import java.util.Objects;

public record ModuleSetting(
        String id,
        String name,
        ModuleSettingType type,
        String defaultValue,
        String description) implements Serializable {

    public ModuleSetting {
        id = requireText(id, "id");
        name = requireText(name, "name");
        type = Objects.requireNonNull(type, "type");
        defaultValue = requireText(defaultValue, "defaultValue");
        description = requireText(description, "description");
    }

    private static String requireText(String value, String label) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(label + " must not be blank");
        }
        return value;
    }
}

enum ModuleSettingType {
    BOOLEAN,
    INTEGER,
    STRING
}
