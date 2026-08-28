package dev.witchassist.core;

import java.io.Serializable;
import java.util.List;
import java.util.Objects;

public record ModuleInventoryEntry(
        String name,
        String slug,
        ModuleCategory category,
        String description,
        String ownerId,
        String testId,
        List<String> settingIds) implements Serializable {

    public ModuleInventoryEntry {
        name = requireText(name, "name");
        slug = requireText(slug, "slug");
        category = Objects.requireNonNull(category, "category");
        description = requireText(description, "description");
        ownerId = requireText(ownerId, "ownerId");
        testId = requireText(testId, "testId");
        settingIds = List.copyOf(settingIds);
        if (settingIds.isEmpty()) {
            throw new IllegalArgumentException("settingIds must not be empty");
        }
    }

    private static String requireText(String value, String label) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(label + " must not be blank");
        }
        return value;
    }
}

record ModuleInventorySnapshot(
        int schemaVersion,
        long generatedAtEpochMillis,
        List<ModuleInventoryEntry> entries) implements Serializable {

    ModuleInventorySnapshot {
        if (schemaVersion < 1) {
            throw new IllegalArgumentException("schemaVersion must be positive");
        }
        if (generatedAtEpochMillis < 0) {
            throw new IllegalArgumentException("generatedAtEpochMillis must not be negative");
        }
        entries = List.copyOf(entries);
    }
}
