package dev.witchassist.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.Set;
import org.junit.jupiter.api.Test;

class ModuleInventoryTest {
    @Test
    void registryContainsExactCanonicalInventory() {
        ModuleRegistry registry = ModuleRegistry.instance();

        assertEquals(ModuleRegistry.EXPECTED_MODULE_COUNT, registry.registrations().size());
        assertEquals(ModuleRegistry.EXPECTED_MODULE_COUNT, registry.inventorySnapshot().entries().size());

        Set<String> names = new HashSet<>();
        Set<String> slugs = new HashSet<>();
        Set<String> ownerIds = new HashSet<>();
        Set<String> testIds = new HashSet<>();

        for (ModuleRegistry.ModuleRegistration registration : registry.registrations()) {
            ModuleDescriptor descriptor = registration.descriptor();
            assertTrue(names.add(descriptor.name()), "duplicate name " + descriptor.name());
            assertTrue(slugs.add(descriptor.slug()), "duplicate slug " + descriptor.slug());
            assertTrue(ownerIds.add(descriptor.ownerId()), "duplicate owner " + descriptor.ownerId());
            assertTrue(testIds.add(descriptor.testId()), "duplicate test " + descriptor.testId());
            assertFalse(descriptor.description().isBlank(), "blank description for " + descriptor.name());
            assertFalse(descriptor.settings().isEmpty(), "missing settings for " + descriptor.name());
            assertEquals(descriptor.ownerId(), registration.newOwner().ownerId(), "owner mismatch for " + descriptor.name());
        }
    }

    @Test
    void inventoryEntriesExposeRequiredFields() {
        ModuleInventorySnapshot snapshot = ModuleRegistry.instance().inventorySnapshot();

        assertEquals(1, snapshot.schemaVersion());
        assertTrue(snapshot.generatedAtEpochMillis() > 0);

        for (ModuleInventoryEntry entry : snapshot.entries()) {
            assertFalse(entry.name().isBlank());
            assertFalse(entry.slug().isBlank());
            assertNotNull(entry.category());
            assertFalse(entry.description().isBlank());
            assertFalse(entry.ownerId().isBlank());
            assertFalse(entry.testId().isBlank());
            assertFalse(entry.settingIds().isEmpty());
        }
    }
}
