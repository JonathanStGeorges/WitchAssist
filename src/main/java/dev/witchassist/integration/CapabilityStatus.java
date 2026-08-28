package dev.witchassist.integration;

import java.util.List;
import java.util.Optional;

public record CapabilityStatus(
        CapabilityDefinition definition,
        CapabilityState state,
        String activeModId,
        String activeVersion,
        String message,
        List<String> probeDetails) {
    public CapabilityStatus {
        if (definition == null) {
            throw new IllegalArgumentException("Capability definition must not be null");
        }
        if (state == null) {
            throw new IllegalArgumentException("Capability state must not be null");
        }
        if (message == null || message.isBlank()) {
            throw new IllegalArgumentException("Capability message must not be blank");
        }
        probeDetails = probeDetails == null ? List.of() : List.copyOf(probeDetails);
    }

    public Optional<String> activeModIdOptional() {
        return Optional.ofNullable(activeModId);
    }

    public Optional<String> activeVersionOptional() {
        return Optional.ofNullable(activeVersion);
    }

    public String statusLine() {
        StringBuilder builder = new StringBuilder();
        builder.append(definition.displayName()).append(": ").append(state);
        if (activeModId != null) {
            builder.append(" via ").append(activeModId);
        }
        if (activeVersion != null) {
            builder.append(" ").append(activeVersion);
        }
        builder.append(" - ").append(message);
        return builder.toString();
    }
}
