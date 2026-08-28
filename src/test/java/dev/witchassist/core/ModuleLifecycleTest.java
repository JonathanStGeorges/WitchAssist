package dev.witchassist.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class ModuleLifecycleTest {
    @Test
    void everyModuleProducesObservableWorkWhileEnabled() {
        ModulePlatform platform = new ModulePlatform(ModuleRegistry.instance());

        for (ModuleRuntime runtime : platform.runtimes()) {
            runtime.enable();
            runtime.tick();

            assertTrue(runtime.isEnabled(), "runtime should remain enabled for " + runtime.descriptor().name());
            assertTrue(runtime.activeResourceCount() > 0, "runtime should own resources while enabled");
            assertTrue(runtime.hasWorkType(WorkRecordType.ENABLE), "missing enable work for " + runtime.descriptor().name());
            assertTrue(runtime.hasWorkType(WorkRecordType.ACTIVE), "missing active work for " + runtime.descriptor().name());
        }
    }

    @Test
    void disableAndPanicReleaseOwnedResources() {
        ModulePlatform platform = new ModulePlatform(ModuleRegistry.instance());
        ModuleRuntime first = platform.runtime("project-automation");
        ModuleRuntime second = platform.runtime("auto-gather");

        first.enable();
        second.enable();
        first.disable();

        assertFalse(first.isEnabled());
        assertEquals(0, first.activeResourceCount());
        assertTrue(first.releasedResourceCount() > 0);
        assertTrue(first.hasWorkType(WorkRecordType.DISABLE));
        assertTrue(first.hasWorkType(WorkRecordType.CLEANUP));

        platform.panicAll("operator panic");

        assertFalse(second.isEnabled());
        assertEquals(0, second.activeResourceCount());
        assertTrue(second.releasedResourceCount() > 0);
        assertTrue(second.hasWorkType(WorkRecordType.PANIC));
        assertTrue(second.hasWorkType(WorkRecordType.CLEANUP));
    }

    @Test
    void errorCleanupDisablesRuntimeAndReleasesResources() {
        ModuleRuntime runtime = new ModulePlatform(ModuleRegistry.instance()).runtime("navigator");

        runtime.enable();
        runtime.tick();
        runtime.fail(new IllegalStateException("boom"));

        assertFalse(runtime.isEnabled());
        assertEquals(0, runtime.activeResourceCount());
        assertTrue(runtime.releasedResourceCount() > 0);
        assertTrue(runtime.hasWorkType(WorkRecordType.ERROR));
        assertTrue(runtime.hasWorkType(WorkRecordType.CLEANUP));
    }
}
