package dev.witchassist.core;

import java.io.Serializable;
import java.util.Objects;

public record WorkRecord(
        long sequence,
        String moduleName,
        String ownerId,
        WorkRecordType type,
        String detail) implements Serializable {

    public WorkRecord {
        if (sequence < 1) {
            throw new IllegalArgumentException("sequence must be positive");
        }
        moduleName = requireText(moduleName, "moduleName");
        ownerId = requireText(ownerId, "ownerId");
        type = Objects.requireNonNull(type, "type");
        detail = requireText(detail, "detail");
    }

    private static String requireText(String value, String label) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(label + " must not be blank");
        }
        return value;
    }
}

enum WorkRecordType {
    ENABLE,
    ACTIVE,
    DISABLE,
    ERROR,
    PANIC,
    CLEANUP
}
