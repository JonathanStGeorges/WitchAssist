package dev.witchassist.runtime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.witchassist.automation.ProjectPhase;
import dev.witchassist.command.WaCommand;
import dev.witchassist.command.WaCommandDispatcher;
import dev.witchassist.core.ModulePlatform;
import dev.witchassist.core.ModuleRegistry;
import dev.witchassist.integration.CapabilityRegistry;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;

class WitchAssistRuntimeTest {
    @Test
    void facadeHandlesEveryCommandBranch() {
        WitchAssistRuntime runtime = runtime(8);
        runtime.openProject("Hut");
        runtime.selectSchematic("altar");

        assertTrue(runtime.handleGui(new WaCommand.GuiCommand(WaCommand.GuiCommand.Action.OPEN)).success());
        assertTrue(runtime.handleProject(new WaCommand.ProjectCommand(WaCommand.ProjectCommand.Action.START)).success());
        assertTrue(runtime.handleProject(new WaCommand.ProjectCommand(WaCommand.ProjectCommand.Action.STATUS)).message().contains("state="));
        assertTrue(runtime.handleGatherItem(new WaCommand.GatherItemCommand("clay", 3)).success());
        assertTrue(runtime.handleGatherSchematic(new WaCommand.GatherSchematicCommand()).success());
        assertTrue(runtime.handleCraftItem(new WaCommand.CraftItemCommand("brick", 2)).success());
        assertTrue(runtime.handleCraftQueue(new WaCommand.CraftQueueCommand()).message().contains("brick"));
        assertTrue(runtime.handleBuild(new WaCommand.BuildCommand(WaCommand.BuildCommand.Action.START)).success());
        assertTrue(runtime.handleBuild(new WaCommand.BuildCommand(WaCommand.BuildCommand.Action.REPAIR)).success());
        assertTrue(runtime.handleBuild(new WaCommand.BuildCommand(WaCommand.BuildCommand.Action.STATUS)).message().contains("state="));
        assertTrue(runtime.handleSchematic(new WaCommand.SchematicCommand(WaCommand.SchematicCommand.Action.SELECT)).success());
        assertTrue(runtime.handleSchematic(new WaCommand.SchematicCommand(WaCommand.SchematicCommand.Action.MATERIALS)).success());
        assertTrue(runtime.handleSchematic(new WaCommand.SchematicCommand(WaCommand.SchematicCommand.Action.VERIFY)).success());
        assertTrue(runtime.handleModuleSet(new WaCommand.ModuleSetCommand("Navigator", true)).success());
        assertTrue(runtime.handleModuleList(new WaCommand.ModuleListCommand()).message().contains("navigator="));
        assertTrue(runtime.handleBind(new WaCommand.BindCommand("gather", "G")).success());
        assertTrue(runtime.handleProfileSave(new WaCommand.ProfileSaveCommand("builder")).success());
        assertTrue(runtime.handleProfileList(new WaCommand.ProfileListCommand()).message().contains("builder"));
        assertTrue(runtime.handleProfileLoad(new WaCommand.ProfileLoadCommand("builder")).success());
        assertTrue(runtime.handleStatus(new WaCommand.StatusCommand()).message().contains("state="));
        assertTrue(runtime.handleCraftStop(new WaCommand.CraftStopCommand()).success());
        assertTrue(runtime.handleProject(new WaCommand.ProjectCommand(WaCommand.ProjectCommand.Action.PAUSE)).success());
        assertTrue(runtime.handleProject(new WaCommand.ProjectCommand(WaCommand.ProjectCommand.Action.RESUME)).success());
        assertTrue(runtime.handleProject(new WaCommand.ProjectCommand(WaCommand.ProjectCommand.Action.REPLAN)).success());
        assertTrue(runtime.handleBuild(new WaCommand.BuildCommand(WaCommand.BuildCommand.Action.STOP)).success());
        assertTrue(runtime.handleProject(new WaCommand.ProjectCommand(WaCommand.ProjectCommand.Action.STOP)).success());
        assertTrue(runtime.handleGui(new WaCommand.GuiCommand(WaCommand.GuiCommand.Action.RESET)).success());
        assertTrue(runtime.handlePanic(new WaCommand.PanicCommand()).success());

        assertEquals(WitchAssistRuntime.RuntimeSessionState.PANICKED, runtime.snapshot().sessionState());
    }

    @Test
    void dispatcherDrivesRuntimeFacadeWithoutMinecraftDependencies() {
        WitchAssistRuntime runtime = runtime(8);
        runtime.openProject("Quarry");
        WaCommandDispatcher dispatcher = new WaCommandDispatcher(runtime);

        assertTrue(dispatcher.dispatch("/wa project start").success());
        assertTrue(dispatcher.dispatch("/wa gather clay 2").success());

        WitchAssistRuntime.RuntimeStatusSnapshot status = runtime.snapshot();
        assertEquals("Quarry", status.projectName());
        assertEquals(ProjectPhase.ACQUIRE_RESOURCES, status.projectPhase());
    }

    @Test
    void progressAdvancesOnlyFromConfirmedInventoryAndWorldObservations() {
        WitchAssistRuntime runtime = runtime(8);
        runtime.openProject("Tower");
        runtime.handleProject(new WaCommand.ProjectCommand(WaCommand.ProjectCommand.Action.START));
        runtime.handleGatherItem(new WaCommand.GatherItemCommand("clay", 2));
        runtime.handleCraftItem(new WaCommand.CraftItemCommand("brick", 2));
        runtime.handleBuild(new WaCommand.BuildCommand(WaCommand.BuildCommand.Action.START));

        runtime.observe(snapshot("session-a", Map.of("clay", 1, "brick", 1), 1, Set.of("clay"), Set.of()));
        assertEquals(ProjectPhase.ACQUIRE_RESOURCES, runtime.snapshot().projectPhase());
        assertTrue(runtime.snapshot().completedCheckpoints().isEmpty());

        runtime.observe(snapshot("session-a", Map.of("clay", 2, "brick", 1), 2, Set.of("clay"), Set.of()));
        assertTrue(runtime.snapshot().completedCheckpoints().contains("resources-secured"));
        assertEquals(ProjectPhase.PICKUP_CONFIRMATION, runtime.snapshot().projectPhase());

        runtime.observe(snapshot("session-a", Map.of("clay", 2, "brick", 2), 2, Set.of("clay"), Set.of()));
        assertTrue(runtime.snapshot().completedCheckpoints().contains("pickup-confirmed"));
        assertTrue(runtime.snapshot().completedCheckpoints().contains("crafting-complete"));
        assertEquals(ProjectPhase.BUILD_STRUCTURE, runtime.snapshot().projectPhase());

        runtime.observe(snapshot("session-a", Map.of("clay", 2, "brick", 2), 2, Set.of(), Set.of("build-complete")));
        assertTrue(runtime.snapshot().completedCheckpoints().contains("build-complete"));
        assertEquals(ProjectPhase.COMPLETE, runtime.snapshot().projectPhase());
    }

    @Test
    void pauseResumeStopAndReconnectPreserveCheckpointPolicy() {
        WitchAssistRuntime runtime = runtime(8);
        runtime.openProject("Shrine");
        runtime.handleProject(new WaCommand.ProjectCommand(WaCommand.ProjectCommand.Action.START));
        runtime.handleGatherItem(new WaCommand.GatherItemCommand("stone", 2));

        runtime.observe(snapshot("session-a", Map.of("stone", 2), 2, Set.of("stone"), Set.of()));
        assertTrue(runtime.snapshot().completedCheckpoints().contains("resources-secured"));

        runtime.pause("manual");
        assertEquals(WitchAssistRuntime.RuntimeSessionState.PAUSED, runtime.snapshot().sessionState());

        runtime.resume();
        assertEquals(WitchAssistRuntime.RuntimeSessionState.RUNNING, runtime.snapshot().sessionState());

        runtime.disconnectWorld("link-loss");
        assertEquals(WitchAssistRuntime.RuntimeSessionState.DISCONNECTED, runtime.snapshot().sessionState());
        assertEquals(0, runtime.snapshot().modules().get("project-automation").activeResourceCount());

        runtime.observe(snapshot("session-b", Map.of("stone", 2), 2, Set.of(), Set.of()));
        assertTrue(runtime.snapshot().completedCheckpoints().contains("resources-secured"));
        assertEquals(ProjectPhase.COMPLETE, runtime.snapshot().projectPhase());
        assertEquals(WitchAssistRuntime.RuntimeSessionState.IDLE, runtime.snapshot().sessionState());

        runtime.stop("operator-stop");
        assertEquals(WitchAssistRuntime.RuntimeSessionState.IDLE, runtime.snapshot().sessionState());
        assertTrue(runtime.snapshot().completedCheckpoints().isEmpty());
    }

    @Test
    void panicCleansUpAllTrackedStateAndModuleResources() {
        WitchAssistRuntime runtime = runtime(8);
        runtime.openProject("Vault");
        runtime.handleProject(new WaCommand.ProjectCommand(WaCommand.ProjectCommand.Action.START));
        runtime.handleGatherItem(new WaCommand.GatherItemCommand("iron", 1));
        AtomicInteger inputReleased = new AtomicInteger();
        AtomicInteger screenReleased = new AtomicInteger();
        AtomicInteger transactionReleased = new AtomicInteger();
        AtomicInteger taskReleased = new AtomicInteger();
        runtime.registerInputCleanup("input", inputReleased::incrementAndGet);
        runtime.registerScreenCleanup("screen", screenReleased::incrementAndGet);
        runtime.registerTransactionCleanup("txn", transactionReleased::incrementAndGet);
        runtime.registerTaskCleanup("task", taskReleased::incrementAndGet);

        runtime.panic("operator panic");

        WitchAssistRuntime.RuntimeStatusSnapshot status = runtime.snapshot();
        assertEquals(WitchAssistRuntime.RuntimeSessionState.PANICKED, status.sessionState());
        assertEquals(ProjectPhase.CANCELLED, status.projectPhase());
        assertEquals(0, status.cleanupHandleCount());
        assertEquals(1, inputReleased.get());
        assertEquals(1, screenReleased.get());
        assertEquals(1, transactionReleased.get());
        assertEquals(1, taskReleased.get());
        assertEquals(0, status.modules().get("project-automation").activeResourceCount());
        assertTrue(status.modules().get("project-automation").releasedResourceCount() > 0);
    }

    @Test
    void moduleEnableDisableMapsToRuntimeActivityAndLeavesNoStuckHandles() {
        WitchAssistRuntime runtime = runtime(2);
        runtime.openProject("Keep");
        runtime.handleProject(new WaCommand.ProjectCommand(WaCommand.ProjectCommand.Action.START));
        runtime.handleGatherItem(new WaCommand.GatherItemCommand("clay", 1));

        runtime.observe(snapshot("session-a", Map.of(), 0, Set.of("clay"), Set.of()));
        runtime.tick();
        assertEquals(WitchAssistRuntime.RuntimeSessionState.RUNNING, runtime.snapshot().sessionState());

        runtime.handleModuleSet(new WaCommand.ModuleSetCommand("Auto Gather", false));
        assertEquals(WitchAssistRuntime.RuntimeSessionState.PAUSED, runtime.snapshot().sessionState());
        assertEquals(0, runtime.snapshot().cleanupHandleCount());
        assertFalse(runtime.snapshot().modules().get("auto-gather").enabled());

        runtime.handleModuleSet(new WaCommand.ModuleSetCommand("Auto Gather", true));
        assertEquals(WitchAssistRuntime.RuntimeSessionState.RUNNING, runtime.snapshot().sessionState());

        runtime.handleModuleSet(new WaCommand.ModuleSetCommand("Navigator", true));
        runtime.handleModuleSet(new WaCommand.ModuleSetCommand("Auto Craft", true));
        int beforeNavigatorTicks = runtime.snapshot().modules().get("navigator").workRecordCount();
        int beforeGatherTicks = runtime.snapshot().modules().get("auto-gather").workRecordCount();
        int beforeCraftTicks = runtime.snapshot().modules().get("auto-craft").workRecordCount();

        runtime.tick();

        int afterNavigatorTicks = runtime.snapshot().modules().get("navigator").workRecordCount();
        int afterGatherTicks = runtime.snapshot().modules().get("auto-gather").workRecordCount();
        int afterCraftTicks = runtime.snapshot().modules().get("auto-craft").workRecordCount();
        int observedDelta = Math.max(0, afterNavigatorTicks - beforeNavigatorTicks)
                + Math.max(0, afterGatherTicks - beforeGatherTicks)
                + Math.max(0, afterCraftTicks - beforeCraftTicks);
        assertTrue(observedDelta >= 1);
        assertTrue(observedDelta <= 2);
    }

    @Test
    void cleanupLeasesCanBeReleasedWithoutLeavingDanglingHandles() throws Exception {
        WitchAssistRuntime runtime = runtime(8);
        AtomicInteger released = new AtomicInteger();

        try (RuntimeCleanupRegistry.CleanupLease lease = runtime.registerTaskCleanup("task-1", released::incrementAndGet)) {
            assertNotNull(lease);
            assertEquals(1, runtime.snapshot().cleanupHandleCount());
        }

        assertEquals(1, released.get());
        assertEquals(0, runtime.snapshot().cleanupHandleCount());
    }

    @Test
    void capabilitySnapshotsCanBeInjectedWithoutFabricLoaderDependencies() {
        WitchAssistRuntime runtime = runtime(8);

        runtime.updateCapabilities(new CapabilityRegistry(modId -> null).snapshot());

        assertEquals(
                CapabilityRegistry.defaultDefinitions().size(),
                runtime.snapshot().capabilitySnapshot().statuses().size());
    }

    @Test
    void resumeFailsAfterPanic() {
        WitchAssistRuntime runtime = runtime(8);
        runtime.panic("panic");

        assertThrows(RuntimeException.class, runtime::resume);
    }

    private static WitchAssistRuntime runtime(int maxTicksPerCycle) {
        return new WitchAssistRuntime(new ModulePlatform(ModuleRegistry.instance()), maxTicksPerCycle);
    }

    private static WitchAssistRuntime.ClientObservationSnapshot snapshot(
            String sessionId,
            Map<String, Integer> inventory,
            int totalInventoryCount,
            Set<String> visibleTargets,
            Set<String> checkpoints) {
        return new WitchAssistRuntime.ClientObservationSnapshot(
                sessionId,
                true,
                inventory,
                totalInventoryCount,
                visibleTargets,
                checkpoints);
    }
}
