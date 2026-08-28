package dev.witchassist.fabric;

import dev.witchassist.integration.ModPresenceProbe;
import dev.witchassist.integration.ModProbeResult;
import java.util.Objects;
import java.util.Optional;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.metadata.ModMetadata;

public final class FabricModPresenceProbe implements ModPresenceProbe {
    private final MetadataLookup metadataLookup;

    public FabricModPresenceProbe() {
        this(FabricLoader.getInstance());
    }

    public FabricModPresenceProbe(FabricLoader fabricLoader) {
        this(modId -> Objects.requireNonNull(fabricLoader, "fabricLoader").getModContainer(modId).map(container -> container.getMetadata()));
    }

    FabricModPresenceProbe(MetadataLookup metadataLookup) {
        this.metadataLookup = Objects.requireNonNull(metadataLookup, "metadataLookup");
    }

    @Override
    public ModProbeResult probe(String modId) {
        String actualModId = requireModId(modId);
        try {
            Optional<ModMetadata> metadata = metadataLookup.find(actualModId);
            if (metadata.isEmpty()) {
                return ModProbeResult.absent();
            }
            return ModProbeResult.present(normalizeVersion(metadata.get().getVersion() == null
                    ? null
                    : metadata.get().getVersion().getFriendlyString()));
        } catch (RuntimeException exception) {
            String message = exception.getMessage();
            return ModProbeResult.failed(message == null || message.isBlank() ? exception.getClass().getSimpleName() : message);
        }
    }

    static String normalizeVersion(String version) {
        if (version == null) {
            return null;
        }
        String normalized = version.trim();
        return normalized.isEmpty() ? null : normalized;
    }

    private static String requireModId(String modId) {
        if (modId == null || modId.isBlank()) {
            throw new IllegalArgumentException("modId must not be blank");
        }
        return modId;
    }

    @FunctionalInterface
    interface MetadataLookup {
        Optional<ModMetadata> find(String modId);
    }
}
