package dev.witchassist.fabric;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.witchassist.integration.ModProbeResult;
import java.lang.reflect.Proxy;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.fabricmc.loader.api.Version;
import net.fabricmc.loader.api.metadata.ContactInformation;
import net.fabricmc.loader.api.metadata.CustomValue;
import net.fabricmc.loader.api.metadata.ModDependency;
import net.fabricmc.loader.api.metadata.ModEnvironment;
import net.fabricmc.loader.api.metadata.ModMetadata;
import net.fabricmc.loader.api.metadata.Person;
import org.junit.jupiter.api.Test;

class FabricModPresenceProbeTest {
    @Test
    void probeReturnsAbsentWhenModIsMissing() {
        FabricModPresenceProbe probe = new FabricModPresenceProbe(modId -> Optional.empty());

        ModProbeResult result = probe.probe("missing-mod");

        assertFalse(result.present());
        assertFalse(result.failed());
        assertNull(result.version());
    }

    @Test
    void probeNormalizesFriendlyVersions() {
        FabricModPresenceProbe probe = new FabricModPresenceProbe(modId -> Optional.of(metadata("example", " 1.2.3+fabric ")));

        ModProbeResult result = probe.probe("example");

        assertTrue(result.present());
        assertEquals("1.2.3+fabric", result.version());
    }

    @Test
    void probeTurnsBlankFriendlyVersionIntoUnknownVersion() {
        FabricModPresenceProbe probe = new FabricModPresenceProbe(modId -> Optional.of(metadata("example", "   ")));

        ModProbeResult result = probe.probe("example");

        assertTrue(result.present());
        assertNull(result.version());
        assertNull(FabricModPresenceProbe.normalizeVersion("   "));
    }

    @Test
    void probeReturnsFailureWhenLookupThrows() {
        FabricModPresenceProbe probe = new FabricModPresenceProbe(modId -> {
            throw new IllegalStateException("loader offline");
        });

        ModProbeResult result = probe.probe("broken-mod");

        assertTrue(result.failed());
        assertEquals("loader offline", result.failureMessage());
    }

    private static ModMetadata metadata(String modId, String friendlyVersion) {
        return (ModMetadata) Proxy.newProxyInstance(
                ModMetadata.class.getClassLoader(),
                new Class<?>[] {ModMetadata.class},
                (proxy, method, args) -> switch (method.getName()) {
                    case "getId" -> modId;
                    case "getVersion" -> version(friendlyVersion);
                    case "getType" -> "fabric";
                    case "getProvides", "getDependencies", "getAuthors", "getContributors", "getLicense" -> List.of();
                    case "getEnvironment" -> ModEnvironment.UNIVERSAL;
                    case "getName" -> modId;
                    case "getDescription" -> "";
                    case "getContact" -> ContactInformation.EMPTY;
                    case "getIconPath" -> Optional.empty();
                    case "containsCustomValue", "containsCustomElement" -> false;
                    case "getCustomValue" -> null;
                    case "getCustomValues" -> Map.<String, CustomValue>of();
                    case "toString" -> "ModMetadata[" + modId + "]";
                    default -> throw new UnsupportedOperationException(method.getName());
                });
    }

    private static Version version(String friendlyVersion) {
        return (Version) Proxy.newProxyInstance(
                Version.class.getClassLoader(),
                new Class<?>[] {Version.class},
                (proxy, method, args) -> switch (method.getName()) {
                    case "getFriendlyString", "toString" -> friendlyVersion;
                    case "compareTo" -> 0;
                    default -> throw new UnsupportedOperationException(method.getName());
                });
    }
}
