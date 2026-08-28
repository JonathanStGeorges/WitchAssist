package dev.witchassist.integration;

import java.util.ArrayList;
import java.util.List;

public final class CapabilityRegistry {
    private final ModPresenceProbe probe;
    private final List<CapabilityDefinition> definitions;

    public CapabilityRegistry(ModPresenceProbe probe) {
        this(probe, defaultDefinitions());
    }

    public CapabilityRegistry(ModPresenceProbe probe, List<CapabilityDefinition> definitions) {
        if (probe == null) {
            throw new IllegalArgumentException("Probe must not be null");
        }
        if (definitions == null || definitions.isEmpty()) {
            throw new IllegalArgumentException("Capability definitions must not be empty");
        }
        this.probe = probe;
        this.definitions = List.copyOf(definitions);
    }

    public CapabilitySnapshot snapshot() {
        List<CapabilityStatus> statuses = new ArrayList<>(definitions.size());
        for (CapabilityDefinition definition : definitions) {
            statuses.add(resolve(definition));
        }
        return new CapabilitySnapshot(statuses);
    }

    private CapabilityStatus resolve(CapabilityDefinition definition) {
        List<String> details = new ArrayList<>();
        CapabilityStatus incompatible = null;
        CapabilityStatus failed = null;
        for (CapabilityDefinition.ModCandidate candidate : definition.candidates()) {
            ModProbeResult result;
            try {
                result = probe.probe(candidate.modId());
            } catch (RuntimeException exception) {
                result = ModProbeResult.failed(exception.getMessage() == null ? exception.getClass().getSimpleName() : exception.getMessage());
            }
            if (result == null) {
                result = ModProbeResult.failed("probe returned null");
            }

            if (result.failed()) {
                details.add(candidate.modId() + ": probe failed (" + result.failureMessage() + ")");
                if (failed == null) {
                    failed = new CapabilityStatus(
                            definition,
                            CapabilityState.FAILED,
                            candidate.modId(),
                            null,
                            "Probe failed while checking " + candidate.displayName(),
                            details);
                }
                continue;
            }

            if (!result.present()) {
                details.add(candidate.modId() + ": absent");
                continue;
            }

            if (candidate.versionRule().matches(result.version())) {
                details.add(candidate.modId() + ": compatible (" + safeVersion(result.version()) + ")");
                return new CapabilityStatus(
                        definition,
                        CapabilityState.AVAILABLE,
                        candidate.modId(),
                        result.version(),
                        "Detected compatible " + candidate.displayName(),
                        details);
            }

            details.add(candidate.modId() + ": incompatible (" + safeVersion(result.version()) + ", expected " + candidate.versionRule().describe() + ")");
            if (incompatible == null) {
                incompatible = new CapabilityStatus(
                        definition,
                        CapabilityState.INCOMPATIBLE,
                        candidate.modId(),
                        result.version(),
                        "Detected " + candidate.displayName() + " " + safeVersion(result.version()) + " but expected " + candidate.versionRule().describe(),
                        details);
            }
        }

        if (incompatible != null) {
            return incompatible;
        }
        if (failed != null) {
            return failed;
        }
        return new CapabilityStatus(definition, CapabilityState.ABSENT, null, null, "No compatible candidate mods detected", details);
    }

    private static String safeVersion(String version) {
        return version == null ? "unknown" : version;
    }

    public static List<CapabilityDefinition> defaultDefinitions() {
        return List.of(
                capability("litematica", "Litematica", candidate("litematica", "Litematica", VersionRule.atLeast("0.18.0"))),
                capability("malilib", "MaLiLib", candidate("malilib", "MaLiLib", VersionRule.atLeast("0.20.0"))),
                capability("baritone", "Baritone", candidate("baritone", "Baritone", VersionRule.atLeast("1.10.0"))),
                capability(
                        "player-size",
                        "Origins / Player Size",
                        candidate("origins", "Origins", VersionRule.atLeast("1.0.0")),
                        candidate("pehkui", "Pehkui", VersionRule.atLeast("3.8.0")),
                        candidate("player-size", "Player Size", VersionRule.any())),
                capability(
                        "scriptor-linguist",
                        "Scriptor / Linguist",
                        candidate("scriptor", "Scriptor", VersionRule.any()),
                        candidate("linguist", "Linguist", VersionRule.any())),
                capability(
                        "backpacks",
                        "Backpacks",
                        candidate("travelersbackpack", "Traveler's Backpack", VersionRule.any()),
                        candidate("sophisticatedbackpacks", "Sophisticated Backpacks", VersionRule.any()),
                        candidate("inmis", "Inmis", VersionRule.any())),
                capability(
                        "recipe-compatibility",
                        "Recipe Compatibility / Polymorph",
                        candidate("polymorph", "Polymorph", VersionRule.any()),
                        candidate("recipe-book-compat", "Recipe Book Compat", VersionRule.any())),
                capability("sodium", "Sodium", candidate("sodium", "Sodium", VersionRule.atLeast("0.6.0"))),
                capability("modmenu", "Mod Menu", candidate("modmenu", "Mod Menu", VersionRule.atLeast("11.0.0"))));
    }

    private static CapabilityDefinition capability(String id, String displayName, CapabilityDefinition.ModCandidate... candidates) {
        return new CapabilityDefinition(id, displayName, List.of(candidates));
    }

    private static CapabilityDefinition.ModCandidate candidate(String modId, String displayName, VersionRule versionRule) {
        return new CapabilityDefinition.ModCandidate(modId, displayName, versionRule);
    }
}
