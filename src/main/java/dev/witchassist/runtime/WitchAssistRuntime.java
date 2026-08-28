package dev.witchassist.runtime;

import dev.witchassist.automation.CancellationToken;
import dev.witchassist.automation.PhaseDecision;
import dev.witchassist.automation.PickupConfirmationEngine;
import dev.witchassist.automation.PickupObservation;
import dev.witchassist.automation.PickupSequence;
import dev.witchassist.automation.PickupStatus;
import dev.witchassist.automation.ProjectPhase;
import dev.witchassist.automation.ProjectPhaseEngine;
import dev.witchassist.automation.ProjectState;
import dev.witchassist.automation.WorkBudget;
import dev.witchassist.automation.WorkContext;
import dev.witchassist.command.CommandExecutionException;
import dev.witchassist.command.CommandResult;
import dev.witchassist.command.WaCommand;
import dev.witchassist.command.WitchAssistApplicationFacade;
import dev.witchassist.core.ModulePlatform;
import dev.witchassist.core.ModuleRegistry;
import dev.witchassist.core.ModuleRuntime;
import dev.witchassist.integration.CapabilitySnapshot;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

public final class WitchAssistRuntime implements WitchAssistApplicationFacade {
    private static final int DEFAULT_MAX_MODULE_TICKS_PER_CYCLE = 8;
    private static final int DEFAULT_PICKUP_TIMEOUT_TICKS = 20;
    private static final int DEFAULT_PICKUP_STABLE_TICKS = 2;
    private static final Set<String> AUTOMATION_MODULES = Set.of(
            "project-automation",
            "auto-gather",
            "auto-pickup",
            "auto-process",
            "auto-craft",
            "auto-build",
            "build-repair",
            "auto-deposit");
    private static final Set<String> KNOWN_CHECKPOINTS = Set.of(
            "resources-secured",
            "pickup-confirmed",
            "processing-complete",
            "crafting-complete",
            "build-complete",
            "repairs-resolved",
            "deposit-complete");
    private static final CapabilitySnapshot EMPTY_CAPABILITIES = new CapabilitySnapshot(List.of());

    private final ModulePlatform modulePlatform;
    private final ProjectPhaseEngine phaseEngine;
    private final PickupConfirmationEngine pickupEngine;
    private final RuntimeCleanupRegistry cleanupRegistry;
    private final int maxModuleTicksPerCycle;
    private final Map<String, String> keybindings = new LinkedHashMap<>();
    private final Map<String, Set<String>> profiles = new LinkedHashMap<>();
    private final LinkedHashSet<String> completedCheckpoints = new LinkedHashSet<>();

    private boolean bootstrapped;
    private boolean manualPause;
    private int moduleTickCursor;
    private String projectName;
    private String selectedSchematicName;
    private String selectedProfile = "default";
    private String lastStatusDetail = "idle";
    private ProjectPhase currentPhase = ProjectPhase.IDLE;
    private RuntimeSessionState sessionState = RuntimeSessionState.IDLE;
    private ClientObservationSnapshot lastObservation = ClientObservationSnapshot.disconnected();
    private CapabilitySnapshot capabilitySnapshot = EMPTY_CAPABILITIES;
    private GatherObjective gatherObjective;
    private CraftObjective craftObjective;
    private BuildObjective buildObjective;
    private boolean repairPending;
    private PickupSequence pickupSequence;
    private ReconnectCheckpoint reconnectCheckpoint;

    public WitchAssistRuntime() {
        this(new ModulePlatform(ModuleRegistry.instance()), DEFAULT_MAX_MODULE_TICKS_PER_CYCLE);
    }

    public WitchAssistRuntime(ModulePlatform modulePlatform, int maxModuleTicksPerCycle) {
        this.modulePlatform = Objects.requireNonNull(modulePlatform, "modulePlatform");
        this.phaseEngine = new ProjectPhaseEngine();
        this.pickupEngine = new PickupConfirmationEngine();
        this.cleanupRegistry = new RuntimeCleanupRegistry();
        if (maxModuleTicksPerCycle < 1) {
            throw new IllegalArgumentException("maxModuleTicksPerCycle must be positive");
        }
        this.maxModuleTicksPerCycle = maxModuleTicksPerCycle;
    }

    public RuntimeStatusSnapshot bootstrap() {
        if (!bootstrapped) {
            bootstrapped = true;
            profiles.put("default", Set.of());
            refreshSessionState();
        }
        return buildSnapshot();
    }

    public RuntimeStatusSnapshot openProject(String name) {
        bootstrap();
        projectName = requireText(name, "projectName");
        clearAutomationState();
        lastStatusDetail = "project selected";
        refreshSessionState();
        return snapshot();
    }

    public RuntimeStatusSnapshot selectSchematic(String name) {
        bootstrap();
        selectedSchematicName = requireText(name, "schematicName");
        lastStatusDetail = "schematic selected";
        return snapshot();
    }

    public RuntimeStatusSnapshot updateCapabilities(CapabilitySnapshot snapshot) {
        bootstrap();
        capabilitySnapshot = Objects.requireNonNull(snapshot, "snapshot");
        lastStatusDetail = "capabilities updated";
        return snapshot();
    }

    public RuntimeStatusSnapshot observe(ClientObservationSnapshot snapshot) {
        bootstrap();
        ClientObservationSnapshot actualSnapshot = Objects.requireNonNull(snapshot, "snapshot");
        boolean wasConnected = lastObservation.worldConnected();
        lastObservation = actualSnapshot;

        if (!actualSnapshot.worldConnected()) {
            disconnectWorldInternal("world-disconnect");
            return snapshot();
        }

        if (!wasConnected && reconnectCheckpoint != null) {
            restoreReconnectModules();
        }

        mergeCheckpointConfirmations(actualSnapshot.confirmedCheckpoints());
        applyInventoryConfirmations(actualSnapshot);
        applyPickupConfirmation(actualSnapshot);
        replanInternal("observation");
        refreshSessionState();
        return snapshot();
    }

    public RuntimeStatusSnapshot tick() {
        bootstrap();
        if (sessionState != RuntimeSessionState.RUNNING) {
            return snapshot();
        }

        replanInternal("tick");
        tickEnabledModules();
        if (!hasPendingWork()) {
            cleanupRegistry.releaseAll("idle-release");
            lastStatusDetail = "all work completed";
        }
        refreshSessionState();
        return snapshot();
    }

    public RuntimeStatusSnapshot pause(String reason) {
        bootstrap();
        manualPause = true;
        lastStatusDetail = normalizeReason(reason, "paused");
        refreshSessionState();
        return snapshot();
    }

    public RuntimeStatusSnapshot resume() {
        bootstrap();
        if (sessionState == RuntimeSessionState.PANICKED) {
            throw new CommandExecutionException("Cannot resume while runtime is panicked.");
        }
        manualPause = false;
        replanInternal("resume");
        refreshSessionState();
        return snapshot();
    }

    public RuntimeStatusSnapshot stop(String reason) {
        bootstrap();
        stopAutomationInternal(normalizeReason(reason, "stop"));
        return snapshot();
    }

    public RuntimeStatusSnapshot disconnectWorld(String reason) {
        bootstrap();
        lastObservation = ClientObservationSnapshot.disconnected();
        disconnectWorldInternal(normalizeReason(reason, "world-disconnect"));
        return snapshot();
    }

    public RuntimeStatusSnapshot replan(String reason) {
        bootstrap();
        replanInternal(normalizeReason(reason, "manual-replan"));
        refreshSessionState();
        return snapshot();
    }

    public RuntimeStatusSnapshot panic(String reason) {
        bootstrap();
        panicInternal(normalizeReason(reason, "panic"));
        return snapshot();
    }

    public RuntimeStatusSnapshot snapshot() {
        if (!bootstrapped) {
            bootstrap();
        }
        return buildSnapshot();
    }

    private RuntimeStatusSnapshot buildSnapshot() {
        LinkedHashMap<String, ModuleStatusSnapshot> moduleStates = new LinkedHashMap<>();
        for (ModuleRuntime runtime : modulePlatform.runtimes()) {
            moduleStates.put(
                    runtime.descriptor().slug(),
                    new ModuleStatusSnapshot(
                            runtime.descriptor().name(),
                            runtime.isEnabled(),
                            runtime.activeResourceCount(),
                            runtime.releasedResourceCount(),
                            runtime.workRecords().size()));
        }
        return new RuntimeStatusSnapshot(
                bootstrapped,
                projectName,
                selectedSchematicName,
                selectedProfile,
                sessionState,
                currentPhase,
                Set.copyOf(completedCheckpoints),
                Set.copyOf(requiredModuleSlugsForPendingWork()),
                Map.copyOf(keybindings),
                copyProfiles(profiles),
                lastObservation,
                capabilitySnapshot,
                cleanupRegistry.activeCount(),
                cleanupRegistry.releasedCount(),
                Map.copyOf(moduleStates),
                lastStatusDetail);
    }

    public RuntimeCleanupRegistry.CleanupLease registerInputCleanup(String name, Runnable action) {
        return cleanupRegistry.register(CleanupKind.INPUT, name, action);
    }

    public RuntimeCleanupRegistry.CleanupLease registerScreenCleanup(String name, Runnable action) {
        return cleanupRegistry.register(CleanupKind.SCREEN, name, action);
    }

    public RuntimeCleanupRegistry.CleanupLease registerTransactionCleanup(String name, Runnable action) {
        return cleanupRegistry.register(CleanupKind.TRANSACTION, name, action);
    }

    public RuntimeCleanupRegistry.CleanupLease registerTaskCleanup(String name, Runnable action) {
        return cleanupRegistry.register(CleanupKind.TASK, name, action);
    }

    @Override
    public CommandResult handleGui(WaCommand.GuiCommand command) {
        lastStatusDetail = switch (command.action()) {
            case OPEN -> "gui ready";
            case RESET -> "gui reset";
        };
        return CommandResult.success(lastStatusDetail);
    }

    @Override
    public CommandResult handleProject(WaCommand.ProjectCommand command) {
        return switch (command.action()) {
            case START -> {
                ensureProjectSelected();
                enableModule("project-automation");
                manualPause = false;
                replanInternal("project-start");
                refreshSessionState();
                yield CommandResult.success("project automation started");
            }
            case PAUSE -> {
                pause("project-pause");
                yield CommandResult.success("project automation paused");
            }
            case RESUME -> {
                resume();
                yield CommandResult.success("project automation resumed");
            }
            case STOP -> {
                stopAutomationInternal("project-stop");
                yield CommandResult.success("project automation stopped");
            }
            case STATUS -> CommandResult.success(formatStatus(snapshot()));
            case REPLAN -> {
                replan("project-replan");
                yield CommandResult.success("project replanned");
            }
        };
    }

    @Override
    public CommandResult handleGatherItem(WaCommand.GatherItemCommand command) {
        ensureProjectSelected();
        gatherObjective = new GatherObjective(command.item(), command.amount());
        completedCheckpoints.remove("resources-secured");
        completedCheckpoints.remove("pickup-confirmed");
        pickupSequence = PickupSequence.start(
                lastObservation.totalInventoryCount(),
                command.amount(),
                DEFAULT_PICKUP_TIMEOUT_TICKS,
                DEFAULT_PICKUP_STABLE_TICKS);
        enableModule("project-automation");
        enableModule("auto-gather");
        enableModule("auto-pickup");
        manualPause = false;
        replanInternal("gather-start");
        refreshSessionState();
        return CommandResult.success("gather queued: " + command.item() + " x" + command.amount());
    }

    @Override
    public CommandResult handleGatherSchematic(WaCommand.GatherSchematicCommand command) {
        ensureProjectSelected();
        if (selectedSchematicName == null) {
            throw new CommandExecutionException("Select a schematic before gathering schematic materials.");
        }
        gatherObjective = new GatherObjective("schematic:" + selectedSchematicName, 1);
        completedCheckpoints.remove("resources-secured");
        completedCheckpoints.remove("pickup-confirmed");
        pickupSequence = PickupSequence.start(
                lastObservation.totalInventoryCount(),
                1,
                DEFAULT_PICKUP_TIMEOUT_TICKS,
                DEFAULT_PICKUP_STABLE_TICKS);
        enableModule("project-automation");
        enableModule("auto-gather");
        enableModule("auto-pickup");
        manualPause = false;
        replanInternal("gather-schematic");
        refreshSessionState();
        return CommandResult.success("schematic gather queued: " + selectedSchematicName);
    }

    @Override
    public CommandResult handleCraftItem(WaCommand.CraftItemCommand command) {
        ensureProjectSelected();
        craftObjective = new CraftObjective(command.item(), command.amount());
        completedCheckpoints.remove("crafting-complete");
        enableModule("project-automation");
        enableModule("auto-craft");
        manualPause = false;
        replanInternal("craft-start");
        refreshSessionState();
        return CommandResult.success("craft queued: " + command.item() + " x" + command.amount());
    }

    @Override
    public CommandResult handleCraftQueue(WaCommand.CraftQueueCommand command) {
        if (craftObjective == null) {
            return CommandResult.success("craft queue empty");
        }
        return CommandResult.success("craft queue: " + craftObjective.item() + " x" + craftObjective.amount());
    }

    @Override
    public CommandResult handleCraftStop(WaCommand.CraftStopCommand command) {
        craftObjective = null;
        completedCheckpoints.remove("crafting-complete");
        modulePlatform.runtime("auto-craft").disable();
        replanInternal("craft-stop");
        refreshSessionState();
        return CommandResult.success("craft stopped");
    }

    @Override
    public CommandResult handleBuild(WaCommand.BuildCommand command) {
        return switch (command.action()) {
            case START -> {
                ensureProjectSelected();
                buildObjective = new BuildObjective(selectedSchematicName == null ? projectName : selectedSchematicName);
                completedCheckpoints.remove("build-complete");
                enableModule("project-automation");
                enableModule("auto-build");
                manualPause = false;
                replanInternal("build-start");
                refreshSessionState();
                yield CommandResult.success("build queued: " + buildObjective.target());
            }
            case PAUSE -> {
                pause("build-pause");
                yield CommandResult.success("build paused");
            }
            case RESUME -> {
                resume();
                yield CommandResult.success("build resumed");
            }
            case STOP -> {
                buildObjective = null;
                repairPending = false;
                completedCheckpoints.remove("build-complete");
                completedCheckpoints.remove("repairs-resolved");
                modulePlatform.runtime("auto-build").disable();
                modulePlatform.runtime("build-repair").disable();
                replanInternal("build-stop");
                refreshSessionState();
                yield CommandResult.success("build stopped");
            }
            case REPAIR -> {
                ensureProjectSelected();
                repairPending = true;
                completedCheckpoints.remove("repairs-resolved");
                enableModule("project-automation");
                enableModule("build-repair");
                manualPause = false;
                replanInternal("build-repair");
                refreshSessionState();
                yield CommandResult.success("repair queued");
            }
            case STATUS -> CommandResult.success(formatStatus(snapshot()));
        };
    }

    @Override
    public CommandResult handleSchematic(WaCommand.SchematicCommand command) {
        return switch (command.action()) {
            case SELECT -> {
                if (selectedSchematicName == null) {
                    throw new CommandExecutionException("No schematic is selected.");
                }
                yield CommandResult.success("schematic selected: " + selectedSchematicName);
            }
            case MATERIALS -> {
                if (selectedSchematicName == null) {
                    throw new CommandExecutionException("No schematic is selected.");
                }
                yield CommandResult.success("schematic materials ready: " + selectedSchematicName);
            }
            case VERIFY -> {
                if (selectedSchematicName == null) {
                    throw new CommandExecutionException("No schematic is selected.");
                }
                yield CommandResult.success("schematic verify ready: " + selectedSchematicName);
            }
        };
    }

    @Override
    public CommandResult handleModuleSet(WaCommand.ModuleSetCommand command) {
        ModuleRuntime runtime = resolveModule(command.module());
        if (command.enabled()) {
            runtime.enable();
        } else {
            runtime.disable();
            cleanupRegistry.releaseAll("module-disable");
        }
        lastStatusDetail = "module " + (command.enabled() ? "enabled" : "disabled") + ": " + runtime.descriptor().slug();
        refreshSessionState();
        return CommandResult.success(lastStatusDetail);
    }

    @Override
    public CommandResult handleModuleList(WaCommand.ModuleListCommand command) {
        return CommandResult.success(listModules());
    }

    @Override
    public CommandResult handleBind(WaCommand.BindCommand command) {
        keybindings.put(command.module(), command.key());
        lastStatusDetail = "binding set";
        return CommandResult.success("binding set: " + command.module());
    }

    @Override
    public CommandResult handleProfileSave(WaCommand.ProfileSaveCommand command) {
        profiles.put(command.name(), enabledModuleSlugs());
        selectedProfile = command.name();
        lastStatusDetail = "profile saved";
        return CommandResult.success("profile saved: " + command.name());
    }

    @Override
    public CommandResult handleProfileLoad(WaCommand.ProfileLoadCommand command) {
        Set<String> enabledModules = profiles.get(command.name());
        if (enabledModules == null) {
            throw new CommandExecutionException("Unknown profile: " + command.name());
        }
        applyProfile(enabledModules);
        selectedProfile = command.name();
        lastStatusDetail = "profile selected";
        refreshSessionState();
        return CommandResult.success("profile selected: " + command.name());
    }

    @Override
    public CommandResult handleProfileList(WaCommand.ProfileListCommand command) {
        return CommandResult.success("profiles: " + String.join(", ", profiles.keySet()));
    }

    @Override
    public CommandResult handleStatus(WaCommand.StatusCommand command) {
        return CommandResult.success(formatStatus(snapshot()));
    }

    @Override
    public CommandResult handlePanic(WaCommand.PanicCommand command) {
        panicInternal("command-panic");
        return CommandResult.success("panic executed");
    }

    public enum RuntimeSessionState {
        IDLE,
        RUNNING,
        PAUSED,
        DISCONNECTED,
        PANICKED
    }

    public enum CleanupKind {
        INPUT,
        SCREEN,
        TRANSACTION,
        TASK
    }

    public record ClientObservationSnapshot(
            String worldSessionId,
            boolean worldConnected,
            Map<String, Integer> inventoryCounts,
            int totalInventoryCount,
            Set<String> visibleTargets,
            Set<String> confirmedCheckpoints) {

        public ClientObservationSnapshot {
            worldSessionId = worldSessionId == null ? "" : worldSessionId;
            inventoryCounts = copyInventoryCounts(inventoryCounts);
            if (totalInventoryCount < 0) {
                throw new IllegalArgumentException("totalInventoryCount must not be negative");
            }
            visibleTargets = Set.copyOf(visibleTargets);
            confirmedCheckpoints = Set.copyOf(confirmedCheckpoints);
        }

        public static ClientObservationSnapshot disconnected() {
            return new ClientObservationSnapshot("", false, Map.of(), 0, Set.of(), Set.of());
        }

        public int inventoryCount(String itemId) {
            return inventoryCounts.getOrDefault(itemId, 0);
        }

        public boolean targetVisible(String targetId) {
            return visibleTargets.contains(targetId);
        }

        private static Map<String, Integer> copyInventoryCounts(Map<String, Integer> inventoryCounts) {
            Objects.requireNonNull(inventoryCounts, "inventoryCounts");
            LinkedHashMap<String, Integer> values = new LinkedHashMap<>();
            for (Map.Entry<String, Integer> entry : inventoryCounts.entrySet()) {
                String key = requireText(entry.getKey(), "inventory item");
                Integer value = Objects.requireNonNull(entry.getValue(), "inventory count");
                if (value < 0) {
                    throw new IllegalArgumentException("inventory count must not be negative");
                }
                values.put(key, value);
            }
            return Map.copyOf(values);
        }
    }

    public record ModuleStatusSnapshot(
            String displayName,
            boolean enabled,
            int activeResourceCount,
            int releasedResourceCount,
            int workRecordCount) {
    }

    public record RuntimeStatusSnapshot(
            boolean bootstrapped,
            String projectName,
            String selectedSchematicName,
            String selectedProfile,
            RuntimeSessionState sessionState,
            ProjectPhase projectPhase,
            Set<String> completedCheckpoints,
            Set<String> requiredModuleSlugs,
            Map<String, String> keybindings,
            Map<String, Set<String>> profiles,
            ClientObservationSnapshot lastObservation,
            CapabilitySnapshot capabilitySnapshot,
            int cleanupHandleCount,
            int releasedCleanupHandleCount,
            Map<String, ModuleStatusSnapshot> modules,
            String detail) {

        public RuntimeStatusSnapshot {
            completedCheckpoints = Set.copyOf(completedCheckpoints);
            requiredModuleSlugs = Set.copyOf(requiredModuleSlugs);
            keybindings = Map.copyOf(keybindings);
            profiles = copyProfiles(profiles);
            modules = Map.copyOf(modules);
            capabilitySnapshot = Objects.requireNonNull(capabilitySnapshot, "capabilitySnapshot");
        }
    }

    private void applyProfile(Set<String> enabledModules) {
        for (ModuleRuntime runtime : modulePlatform.runtimes()) {
            if (enabledModules.contains(runtime.descriptor().slug())) {
                runtime.enable();
            } else {
                runtime.disable();
            }
        }
    }

    private void applyInventoryConfirmations(ClientObservationSnapshot snapshot) {
        if (gatherObjective != null && snapshot.inventoryCount(gatherObjective.item()) >= gatherObjective.amount()) {
            completedCheckpoints.add("resources-secured");
        }
        if (craftObjective != null && snapshot.inventoryCount(craftObjective.item()) >= craftObjective.amount()) {
            completedCheckpoints.add("crafting-complete");
        }
    }

    private void applyPickupConfirmation(ClientObservationSnapshot snapshot) {
        if (gatherObjective == null || pickupSequence == null || completedCheckpoints.contains("pickup-confirmed")) {
            return;
        }
        PickupObservation observation = new PickupObservation(
                snapshot.totalInventoryCount(),
                snapshot.targetVisible(gatherObjective.item()));
        pickupSequence = pickupEngine.observe(pickupSequence, observation, workContext());
        if (pickupSequence.status() == PickupStatus.CONFIRMED) {
            completedCheckpoints.add("pickup-confirmed");
        }
    }

    private void mergeCheckpointConfirmations(Set<String> checkpointConfirmations) {
        for (String checkpoint : checkpointConfirmations) {
            if (KNOWN_CHECKPOINTS.contains(checkpoint)) {
                completedCheckpoints.add(checkpoint);
            }
        }
        if (completedCheckpoints.contains("repairs-resolved")) {
            repairPending = false;
        }
    }

    private void replanInternal(String reason) {
        if (!hasPendingWork()) {
            currentPhase = projectName == null ? ProjectPhase.IDLE : ProjectPhase.COMPLETE;
            lastStatusDetail = normalizeReason(reason, "idle");
            return;
        }
        PhaseDecision decision = phaseEngine.advance(projectState(), workContext());
        currentPhase = decision.phase();
        lastStatusDetail = normalizeReason(reason, decision.reason());
        if (currentPhase == ProjectPhase.COMPLETE) {
            cleanupRegistry.releaseAll("phase-complete");
        }
    }

    private void stopAutomationInternal(String reason) {
        clearAutomationState();
        cleanupRegistry.releaseAll(reason);
        disableAutomationModules();
        manualPause = false;
        currentPhase = projectName == null ? ProjectPhase.IDLE : ProjectPhase.COMPLETE;
        lastStatusDetail = reason;
        refreshSessionState();
    }

    private void panicInternal(String reason) {
        modulePlatform.panicAll(reason);
        cleanupRegistry.releaseAll(reason);
        clearAutomationState();
        reconnectCheckpoint = null;
        manualPause = false;
        currentPhase = ProjectPhase.CANCELLED;
        sessionState = RuntimeSessionState.PANICKED;
        lastStatusDetail = reason;
    }

    private void clearAutomationState() {
        gatherObjective = null;
        craftObjective = null;
        buildObjective = null;
        repairPending = false;
        pickupSequence = null;
        completedCheckpoints.clear();
    }

    private void disconnectWorldInternal(String reason) {
        if (sessionState == RuntimeSessionState.PANICKED) {
            return;
        }
        if (reconnectCheckpoint == null) {
            reconnectCheckpoint = new ReconnectCheckpoint(enabledModuleSlugs(), manualPause);
        }
        disableAllEnabledModules();
        cleanupRegistry.releaseAll(reason);
        lastStatusDetail = reason;
        refreshSessionState();
    }

    private void restoreReconnectModules() {
        if (reconnectCheckpoint == null) {
            return;
        }
        for (String slug : reconnectCheckpoint.enabledModuleSlugs()) {
            modulePlatform.runtime(slug).enable();
        }
        manualPause = reconnectCheckpoint.manualPauseBeforeDisconnect();
        reconnectCheckpoint = null;
        replanInternal("world-reconnect");
    }

    private void tickEnabledModules() {
        List<ModuleRuntime> enabledModules = modulePlatform.runtimes().stream()
                .filter(ModuleRuntime::isEnabled)
                .toList();
        if (enabledModules.isEmpty()) {
            return;
        }
        int startIndex = moduleTickCursor % enabledModules.size();
        int limit = Math.min(maxModuleTicksPerCycle, enabledModules.size());
        for (int offset = 0; offset < limit; offset++) {
            int index = (startIndex + offset) % enabledModules.size();
            enabledModules.get(index).tick();
        }
        moduleTickCursor = (startIndex + limit) % enabledModules.size();
    }

    private void refreshSessionState() {
        if (sessionState == RuntimeSessionState.PANICKED) {
            return;
        }
        if (!lastObservation.worldConnected() && (projectName != null || hasPendingWork())) {
            sessionState = RuntimeSessionState.DISCONNECTED;
            return;
        }
        if (manualPause) {
            sessionState = RuntimeSessionState.PAUSED;
            return;
        }
        if (!hasPendingWork()) {
            sessionState = RuntimeSessionState.IDLE;
            return;
        }
        sessionState = requiredModulesEnabledForPendingWork()
                ? RuntimeSessionState.RUNNING
                : RuntimeSessionState.PAUSED;
    }

    private boolean requiredModulesEnabledForPendingWork() {
        for (String slug : requiredModuleSlugsForPendingWork()) {
            if (!modulePlatform.runtime(slug).isEnabled()) {
                return false;
            }
        }
        return true;
    }

    private Set<String> requiredModuleSlugsForPendingWork() {
        if (!hasPendingWork()) {
            return Set.of();
        }
        LinkedHashSet<String> required = new LinkedHashSet<>();
        required.add("project-automation");
        String phaseModule = switch (pendingPhase()) {
            case ACQUIRE_RESOURCES -> "auto-gather";
            case PICKUP_CONFIRMATION -> "auto-pickup";
            case PROCESS_RESOURCES -> "auto-process";
            case CRAFT_INTERMEDIATES -> "auto-craft";
            case BUILD_STRUCTURE -> "auto-build";
            case REPAIR_EQUIPMENT -> "build-repair";
            case DEPOSIT_OUTPUT, COMPLETE, CANCELLED, IDLE -> null;
        };
        if (phaseModule != null) {
            required.add(phaseModule);
        }
        return Set.copyOf(required);
    }

    private ProjectPhase pendingPhase() {
        if (gatherObjective != null && !completedCheckpoints.contains("resources-secured")) {
            return ProjectPhase.ACQUIRE_RESOURCES;
        }
        if (pickupSequence != null && !completedCheckpoints.contains("pickup-confirmed")) {
            return ProjectPhase.PICKUP_CONFIRMATION;
        }
        if (craftObjective != null && !completedCheckpoints.contains("crafting-complete")) {
            return ProjectPhase.CRAFT_INTERMEDIATES;
        }
        if (buildObjective != null && !completedCheckpoints.contains("build-complete")) {
            return ProjectPhase.BUILD_STRUCTURE;
        }
        if (repairPending && !completedCheckpoints.contains("repairs-resolved")) {
            return ProjectPhase.REPAIR_EQUIPMENT;
        }
        return ProjectPhase.COMPLETE;
    }

    private ProjectState projectState() {
        return new ProjectState(
                currentPhase,
                Set.copyOf(completedCheckpoints),
                gatherObjective != null && !completedCheckpoints.contains("resources-secured"),
                pickupSequence != null && !completedCheckpoints.contains("pickup-confirmed"),
                false,
                craftObjective != null && !completedCheckpoints.contains("crafting-complete"),
                buildObjective != null && !completedCheckpoints.contains("build-complete"),
                repairPending && !completedCheckpoints.contains("repairs-resolved"),
                false,
                false);
    }

    private boolean hasPendingWork() {
        return (gatherObjective != null && !completedCheckpoints.contains("resources-secured"))
                || (pickupSequence != null && !completedCheckpoints.contains("pickup-confirmed"))
                || (craftObjective != null && !completedCheckpoints.contains("crafting-complete"))
                || (buildObjective != null && !completedCheckpoints.contains("build-complete"))
                || (repairPending && !completedCheckpoints.contains("repairs-resolved"));
    }

    private void ensureProjectSelected() {
        if (projectName == null) {
            throw new CommandExecutionException("Select a project before starting runtime automation.");
        }
    }

    private ModuleRuntime resolveModule(String moduleName) {
        String lookup = requireText(moduleName, "moduleName").toLowerCase(Locale.ROOT);
        for (ModuleRuntime runtime : modulePlatform.runtimes()) {
            if (runtime.descriptor().slug().equals(lookup)
                    || runtime.descriptor().name().toLowerCase(Locale.ROOT).equals(lookup)) {
                return runtime;
            }
        }
        throw new CommandExecutionException("Unknown module: " + moduleName);
    }

    private void enableModule(String slug) {
        modulePlatform.runtime(slug).enable();
    }

    private void disableAutomationModules() {
        for (String slug : AUTOMATION_MODULES) {
            modulePlatform.runtime(slug).disable();
        }
    }

    private void disableAllEnabledModules() {
        for (ModuleRuntime runtime : modulePlatform.runtimes()) {
            runtime.disable();
        }
    }

    private Set<String> enabledModuleSlugs() {
        return modulePlatform.runtimes().stream()
                .filter(ModuleRuntime::isEnabled)
                .map(runtime -> runtime.descriptor().slug())
                .collect(Collectors.toCollection(LinkedHashSet::new));
    }

    private String listModules() {
        return modulePlatform.runtimes().stream()
                .map(runtime -> runtime.descriptor().slug() + "=" + (runtime.isEnabled() ? "enabled" : "disabled"))
                .collect(Collectors.joining(", "));
    }

    private String formatStatus(RuntimeStatusSnapshot snapshot) {
        return "state=" + snapshot.sessionState()
                + " project=" + (snapshot.projectName() == null ? "-" : snapshot.projectName())
                + " phase=" + snapshot.projectPhase()
                + " checkpoints=" + snapshot.completedCheckpoints()
                + " capabilities=" + snapshot.capabilitySnapshot().statuses().size()
                + " cleanup=" + snapshot.cleanupHandleCount()
                + " detail=" + snapshot.detail();
    }

    private WorkContext workContext() {
        return new WorkContext(WorkBudget.unlimited(), CancellationToken.active());
    }

    private static Map<String, Set<String>> copyProfiles(Map<String, Set<String>> source) {
        return source.entrySet().stream()
                .collect(Collectors.toUnmodifiableMap(Map.Entry::getKey, entry -> Set.copyOf(entry.getValue())));
    }

    private static String normalizeReason(String value, String fallback) {
        return value == null || value.isBlank() ? fallback : value;
    }

    private static String requireText(String value, String label) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(label + " must not be blank");
        }
        return value;
    }

    private record GatherObjective(String item, int amount) {
        private GatherObjective {
            item = requireText(item, "item");
            if (amount <= 0) {
                throw new IllegalArgumentException("amount must be positive");
            }
        }
    }

    private record CraftObjective(String item, int amount) {
        private CraftObjective {
            item = requireText(item, "item");
            if (amount <= 0) {
                throw new IllegalArgumentException("amount must be positive");
            }
        }
    }

    private record BuildObjective(String target) {
        private BuildObjective {
            target = requireText(target, "target");
        }
    }

    private record ReconnectCheckpoint(Set<String> enabledModuleSlugs, boolean manualPauseBeforeDisconnect) {
        private ReconnectCheckpoint {
            enabledModuleSlugs = Set.copyOf(enabledModuleSlugs);
        }
    }
}
