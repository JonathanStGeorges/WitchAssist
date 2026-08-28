package dev.witchassist.core;

import java.io.Serializable;
import java.util.List;
import java.util.Objects;

public record ModuleDescriptor(
        String name,
        ModuleCategory category,
        String description,
        String ownerId,
        String testId,
        List<ModuleSetting> settings) implements Serializable {

    public ModuleDescriptor {
        name = requireText(name, "name");
        category = Objects.requireNonNull(category, "category");
        description = requireText(description, "description");
        ownerId = requireText(ownerId, "ownerId");
        testId = requireText(testId, "testId");
        settings = List.copyOf(settings);
        if (settings.isEmpty()) {
            throw new IllegalArgumentException("settings must not be empty");
        }
    }

    public String slug() {
        return ModuleIds.slug(name);
    }

    public ModuleInventoryEntry toInventoryEntry() {
        return new ModuleInventoryEntry(
                name,
                slug(),
                category,
                description,
                ownerId,
                testId,
                settings.stream().map(ModuleSetting::id).toList());
    }

    private static String requireText(String value, String label) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(label + " must not be blank");
        }
        return value;
    }
}
