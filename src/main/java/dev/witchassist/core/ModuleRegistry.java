package dev.witchassist.core;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Supplier;

public final class ModuleRegistry {
    public static final int EXPECTED_MODULE_COUNT = 54;
    private static final ModuleRegistry INSTANCE = new ModuleRegistry(buildRegistrations());

    private final List<ModuleRegistration> registrations;
    private final ModuleInventorySnapshot inventorySnapshot;

    private ModuleRegistry(List<ModuleRegistration> registrations) {
        this.registrations = List.copyOf(registrations);
        validate(this.registrations);
        this.inventorySnapshot = new ModuleInventorySnapshot(
                1,
                System.currentTimeMillis(),
                this.registrations.stream().map(registration -> registration.descriptor().toInventoryEntry()).toList());
    }

    public static ModuleRegistry instance() {
        return INSTANCE;
    }

    public List<ModuleRegistration> registrations() {
        return registrations;
    }

    public ModuleInventorySnapshot inventorySnapshot() {
        return inventorySnapshot;
    }

    private static List<ModuleRegistration> buildRegistrations() {
        List<ModuleRegistration> items = new ArrayList<>();
        register(items, ModuleCategory.AUTOMATION, "Project Automation", "Coordinates project plans, checkpoints, and automation heartbeats.");
        register(items, ModuleCategory.AUTOMATION, "Auto Gather", "Tracks gather objectives and emits collection-owner work cycles.");
        register(items, ModuleCategory.AUTOMATION, "Auto Pickup", "Supervises pickup confirmation flow and pickup-owner activity.");
        register(items, ModuleCategory.AUTOMATION, "Auto Craft", "Publishes crafting plan work cycles and recipe-owner coordination.");
        register(items, ModuleCategory.AUTOMATION, "Auto Process", "Coordinates processing stages, workstation pacing, and receipt checks.");
        register(items, ModuleCategory.AUTOMATION, "Auto Build", "Drives build-task sequencing, staging, and build-owner heartbeats.");
        register(items, ModuleCategory.AUTOMATION, "Build Repair", "Tracks repair-safe build corrections and repair-owner cycles.");
        register(items, ModuleCategory.AUTOMATION, "Auto Deposit", "Coordinates deposit routing, preservation rules, and deposit-owner work.");

        register(items, ModuleCategory.SCHEMATIC, "Material Tracker", "Tracks required materials and emits shortage-monitoring work.");
        register(items, ModuleCategory.SCHEMATIC, "Placement Selector", "Supervises placement-target selection and target-owner decisions.");
        register(items, ModuleCategory.SCHEMATIC, "Schematic Protection", "Monitors protected schematic intent and protection-owner signals.");
        register(items, ModuleCategory.SCHEMATIC, "Placement ESP", "Publishes placement highlights and placement-visibility work.");
        register(items, ModuleCategory.SCHEMATIC, "Missing Block ESP", "Highlights missing schematic blocks with active scan records.");
        register(items, ModuleCategory.SCHEMATIC, "Region Control", "Coordinates schematic region bounds, focus, and region-owner activity.");

        register(items, ModuleCategory.PLAYER, "Auto Tool", "Tracks tool-selection decisions and tool-owner update cycles.");
        register(items, ModuleCategory.PLAYER, "Auto Eat", "Supervises hunger-response timing and food-owner work records.");
        register(items, ModuleCategory.PLAYER, "Auto Replenish", "Coordinates replenishment checks and hotbar-restock owner signals.");
        register(items, ModuleCategory.PLAYER, "Durability Manager", "Monitors durability thresholds and durability-owner interventions.");
        register(items, ModuleCategory.PLAYER, "Inventory Manager", "Tracks inventory balancing work and inventory-owner decisions.");
        register(items, ModuleCategory.PLAYER, "Emergency Actions", "Publishes emergency-response readiness and escape-owner activity.");

        register(items, ModuleCategory.MOVEMENT, "Navigator", "Coordinates path intent, checkpoints, and navigation-owner cycles.");
        register(items, ModuleCategory.MOVEMENT, "Auto Walk", "Publishes walking cadence work and walking-owner heartbeats.");
        register(items, ModuleCategory.MOVEMENT, "Safe Walk", "Tracks edge-safety decisions and safety-owner monitoring work.");
        register(items, ModuleCategory.MOVEMENT, "Unstuck", "Supervises recovery attempts and unstuck-owner retry signals.");
        register(items, ModuleCategory.MOVEMENT, "Scaffold Navigation", "Coordinates scaffold-aware routing and scaffold-owner activity.");
        register(items, ModuleCategory.MOVEMENT, "Hazard Avoidance", "Tracks hazard checks and avoidance-owner correction cycles.");

        register(items, ModuleCategory.WORLD, "Vein Mine", "Publishes grouped mining work and vein-owner extraction signals.");
        register(items, ModuleCategory.WORLD, "Tree Harvester", "Tracks tree-harvest sequencing and harvester-owner activity.");
        register(items, ModuleCategory.WORLD, "Crop Harvester", "Coordinates crop-ready scans and harvest-owner work cycles.");
        register(items, ModuleCategory.WORLD, "Excavator", "Publishes excavation progress and excavation-owner staging work.");
        register(items, ModuleCategory.WORLD, "Container Scanner", "Tracks container scan passes and scanner-owner activity.");
        register(items, ModuleCategory.WORLD, "Resource Scanner", "Coordinates resource scan sweeps and resource-owner observations.");

        register(items, ModuleCategory.RENDER, "Block ESP", "Publishes block highlight work and bounded render-owner signals.");
        register(items, ModuleCategory.RENDER, "Item ESP", "Tracks item highlight visibility and item-render owner activity.");
        register(items, ModuleCategory.RENDER, "Storage ESP", "Coordinates storage highlight scans and render-owner work.");
        register(items, ModuleCategory.RENDER, "X-Ray", "Publishes filtered visibility work and x-ray-owner state records.");
        register(items, ModuleCategory.RENDER, "Tracers", "Tracks tracer-target rendering work and tracer-owner updates.");
        register(items, ModuleCategory.RENDER, "Fullbright", "Coordinates brightness override state and fullbright-owner activity.");
        register(items, ModuleCategory.RENDER, "Waypoints", "Publishes waypoint visibility work and waypoint-owner updates.");
        register(items, ModuleCategory.RENDER, "Build Progress Overlay", "Tracks build overlay updates and overlay-owner render signals.");

        register(items, ModuleCategory.INTEGRATIONS, "Litematica", "Coordinates Litematica capability checks and adapter-owner work.");
        register(items, ModuleCategory.INTEGRATIONS, "Baritone", "Publishes Baritone adapter activity and path-bridge work records.");
        register(items, ModuleCategory.INTEGRATIONS, "Scriptor Linguist", "Tracks scripting adapter readiness and bridge-owner signals.");
        register(items, ModuleCategory.INTEGRATIONS, "Backpack Support", "Coordinates backpack capability checks and inventory bridge work.");
        register(items, ModuleCategory.INTEGRATIONS, "Recipe Compatibility", "Publishes recipe-adapter compatibility work and fallback checks.");
        register(items, ModuleCategory.INTEGRATIONS, "Mod Menu Entry", "Tracks Mod Menu entry exposure and integration-owner activity.");

        register(items, ModuleCategory.HUD, "Project Status", "Publishes project-status HUD updates and panel-owner work.");
        register(items, ModuleCategory.HUD, "Current Task", "Tracks current-task HUD refresh work and task-owner visibility.");
        register(items, ModuleCategory.HUD, "Material Progress", "Coordinates material-progress HUD updates and progress-owner signals.");
        register(items, ModuleCategory.HUD, "Build Progress", "Publishes build-progress HUD updates and build-status owner activity.");
        register(items, ModuleCategory.HUD, "Bot State", "Tracks bot-state HUD refresh work and state-owner signals.");
        register(items, ModuleCategory.HUD, "Inventory Capacity", "Coordinates inventory-capacity HUD updates and capacity-owner work.");
        register(items, ModuleCategory.HUD, "Target Information", "Publishes target-information HUD refreshes and target-owner activity.");
        register(items, ModuleCategory.HUD, "Notifications", "Tracks notification HUD updates and notification-owner signaling.");
        return items;
    }

    private static void register(List<ModuleRegistration> registrations, ModuleCategory category, String name, String description) {
        ModuleDescriptor descriptor = new ModuleDescriptor(
                name,
                category,
                description,
                ModuleIds.ownerId(category, name),
                ModuleIds.testId(category, name),
                defaultSettings(category, name));
        registrations.add(new ModuleRegistration(descriptor, () -> new ScriptedExecutionOwner(descriptor)));
    }

    private static List<ModuleSetting> defaultSettings(ModuleCategory category, String name) {
        String slug = ModuleIds.slug(name);
        return switch (category) {
            case AUTOMATION -> List.of(
                    new ModuleSetting(slug + ".focus", "Focus", ModuleSettingType.STRING, slug, "Primary automation focus label."),
                    new ModuleSetting(slug + ".cadence", "Cadence Ticks", ModuleSettingType.INTEGER, "20", "Automation owner cycle cadence in ticks."),
                    new ModuleSetting(slug + ".confirm", "Require Confirmation", ModuleSettingType.BOOLEAN, "true", "Keep confirmation gating enabled."));
            case SCHEMATIC -> List.of(
                    new ModuleSetting(slug + ".focus", "Focus", ModuleSettingType.STRING, slug, "Primary schematic focus label."),
                    new ModuleSetting(slug + ".range", "Highlight Range", ModuleSettingType.INTEGER, "48", "Maximum schematic inspection range."),
                    new ModuleSetting(slug + ".strict", "Strict Protection", ModuleSettingType.BOOLEAN, "true", "Preserve strict schematic safeguards."));
            case PLAYER -> List.of(
                    new ModuleSetting(slug + ".focus", "Focus", ModuleSettingType.STRING, slug, "Primary player-management focus label."),
                    new ModuleSetting(slug + ".threshold", "Safety Threshold", ModuleSettingType.INTEGER, "30", "Minimum safety threshold before intervention."),
                    new ModuleSetting(slug + ".recover", "Auto Recover", ModuleSettingType.BOOLEAN, "true", "Allow player recovery logic to engage."));
            case MOVEMENT -> List.of(
                    new ModuleSetting(slug + ".focus", "Focus", ModuleSettingType.STRING, slug, "Primary movement focus label."),
                    new ModuleSetting(slug + ".cadence", "Path Cadence", ModuleSettingType.INTEGER, "10", "Movement owner refresh cadence in ticks."),
                    new ModuleSetting(slug + ".hazards", "Avoid Hazards", ModuleSettingType.BOOLEAN, "true", "Keep hazard avoidance enabled."));
            case WORLD -> List.of(
                    new ModuleSetting(slug + ".focus", "Focus", ModuleSettingType.STRING, slug, "Primary world-task focus label."),
                    new ModuleSetting(slug + ".radius", "Scan Radius", ModuleSettingType.INTEGER, "64", "World scan radius in blocks."),
                    new ModuleSetting(slug + ".limit", "Batch Limit", ModuleSettingType.INTEGER, "128", "Maximum actions per staged world batch."));
            case RENDER -> List.of(
                    new ModuleSetting(slug + ".focus", "Focus", ModuleSettingType.STRING, slug, "Primary render focus label."),
                    new ModuleSetting(slug + ".range", "Render Range", ModuleSettingType.INTEGER, "96", "Maximum render target range."),
                    new ModuleSetting(slug + ".style", "Accent Style", ModuleSettingType.STRING, "default", "Render accent style identifier."));
            case INTEGRATIONS -> List.of(
                    new ModuleSetting(slug + ".focus", "Focus", ModuleSettingType.STRING, slug, "Primary integration focus label."),
                    new ModuleSetting(slug + ".enabled", "Adapter Enabled", ModuleSettingType.BOOLEAN, "true", "Allow the capability adapter to participate."),
                    new ModuleSetting(slug + ".strict", "Strict Compatibility", ModuleSettingType.BOOLEAN, "true", "Keep strict compatibility checks enabled."));
            case HUD -> List.of(
                    new ModuleSetting(slug + ".focus", "Focus", ModuleSettingType.STRING, slug, "Primary HUD focus label."),
                    new ModuleSetting(slug + ".anchor", "Anchor", ModuleSettingType.STRING, "top-left", "Default HUD anchor position."),
                    new ModuleSetting(slug + ".idle", "Visible When Idle", ModuleSettingType.BOOLEAN, "true", "Keep the HUD visible while idle."));
        };
    }

    private static void validate(List<ModuleRegistration> registrations) {
        if (registrations.size() != EXPECTED_MODULE_COUNT) {
            throw new IllegalStateException("Expected " + EXPECTED_MODULE_COUNT + " modules but found " + registrations.size());
        }

        Set<String> duplicateNames = duplicates(registrations.stream().map(registration -> registration.descriptor().name()).toList());
        Set<String> duplicateSlugs = duplicates(registrations.stream().map(registration -> registration.descriptor().slug()).toList());
        Set<String> duplicateOwners = duplicates(registrations.stream().map(registration -> registration.descriptor().ownerId()).toList());
        Set<String> duplicateTests = duplicates(registrations.stream().map(registration -> registration.descriptor().testId()).toList());
        if (!duplicateNames.isEmpty() || !duplicateSlugs.isEmpty() || !duplicateOwners.isEmpty() || !duplicateTests.isEmpty()) {
            throw new IllegalStateException("Registry duplicates detected");
        }

        for (ModuleRegistration registration : registrations) {
            ModuleDescriptor descriptor = registration.descriptor();
            if (!registration.newOwner().ownerId().equals(descriptor.ownerId())) {
                throw new IllegalStateException("Owner mismatch for " + descriptor.name());
            }
        }
    }

    private static Set<String> duplicates(List<String> values) {
        Map<String, Integer> counts = new LinkedHashMap<>();
        for (String value : values) {
            counts.merge(value, 1, Integer::sum);
        }
        return counts.entrySet().stream()
                .filter(entry -> entry.getValue() > 1)
                .map(Map.Entry::getKey)
                .collect(java.util.stream.Collectors.toUnmodifiableSet());
    }

    public record ModuleRegistration(
            ModuleDescriptor descriptor,
            Supplier<ModuleExecutionOwner> ownerFactory) {

        public ModuleRegistration {
            descriptor = Objects.requireNonNull(descriptor, "descriptor");
            ownerFactory = Objects.requireNonNull(ownerFactory, "ownerFactory");
        }

        public ModuleExecutionOwner newOwner() {
            return ownerFactory.get();
        }
    }
}
