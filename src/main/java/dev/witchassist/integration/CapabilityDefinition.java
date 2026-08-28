package dev.witchassist.integration;

import java.util.List;

public record CapabilityDefinition(String id, String displayName, List<ModCandidate> candidates) {
    public CapabilityDefinition {
        if (id == null || id.isBlank()) {
            throw new IllegalArgumentException("Capability id must not be blank");
        }
        if (displayName == null || displayName.isBlank()) {
            throw new IllegalArgumentException("Capability display name must not be blank");
        }
        if (candidates == null || candidates.isEmpty()) {
            throw new IllegalArgumentException("Capability candidates must not be empty");
        }
        candidates = List.copyOf(candidates);
    }

    public record ModCandidate(String modId, String displayName, VersionRule versionRule) {
        public ModCandidate {
            if (modId == null || modId.isBlank()) {
                throw new IllegalArgumentException("Candidate mod id must not be blank");
            }
            if (displayName == null || displayName.isBlank()) {
                throw new IllegalArgumentException("Candidate display name must not be blank");
            }
            versionRule = versionRule == null ? VersionRule.any() : versionRule;
        }
    }
}
