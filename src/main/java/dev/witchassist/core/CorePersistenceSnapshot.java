package dev.witchassist.core;

import java.io.Serializable;
import java.util.List;
import java.util.Map;
import java.util.Set;

public record CorePersistenceSnapshot(
        int schemaVersion,
        List<ModuleProfile> profiles,
        String selectedProfileId,
        Map<String, KeybindBinding> keybinds,
        Set<String> favouriteModuleSlugs,
        Map<String, LayoutPanelState> panelLayouts,
        Map<String, ModulePersistentState> moduleStates) implements Serializable {

    public CorePersistenceSnapshot {
        if (schemaVersion < 1) {
            throw new IllegalArgumentException("schemaVersion must be positive");
        }
        profiles = List.copyOf(profiles);
        selectedProfileId = ModuleIds.requireText(selectedProfileId, "selectedProfileId");
        keybinds = Map.copyOf(keybinds);
        favouriteModuleSlugs = Set.copyOf(favouriteModuleSlugs);
        panelLayouts = Map.copyOf(panelLayouts);
        moduleStates = Map.copyOf(moduleStates);
    }
}

record ModuleProfile(
        String id,
        String name,
        Set<String> enabledModuleSlugs) implements Serializable {

    ModuleProfile {
        id = ModuleIds.requireText(id, "profileId");
        name = ModuleIds.requireText(name, "profileName");
        enabledModuleSlugs = Set.copyOf(enabledModuleSlugs);
    }
}

record KeybindBinding(
        String moduleSlug,
        String key,
        boolean toggleMode) implements Serializable {

    KeybindBinding {
        moduleSlug = ModuleIds.requireText(moduleSlug, "moduleSlug");
        key = ModuleIds.requireText(key, "key");
    }
}

record LayoutPanelState(
        String panelId,
        int x,
        int y,
        int width,
        int height,
        boolean collapsed) implements Serializable {

    LayoutPanelState {
        panelId = ModuleIds.requireText(panelId, "panelId");
        if (width < 1 || height < 1) {
            throw new IllegalArgumentException("panel size must be positive");
        }
    }
}

record ModulePersistentState(
        String moduleSlug,
        boolean enabled,
        int lastObservedCycle,
        Map<String, String> serializedSettings) implements Serializable {

    ModulePersistentState {
        moduleSlug = ModuleIds.requireText(moduleSlug, "moduleSlug");
        if (lastObservedCycle < 0) {
            throw new IllegalArgumentException("lastObservedCycle must not be negative");
        }
        serializedSettings = Map.copyOf(serializedSettings);
    }
}
