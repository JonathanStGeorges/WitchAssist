package dev.witchassist.command;

public sealed interface WaCommand
        permits WaCommand.GuiCommand,
                WaCommand.ProjectCommand,
                WaCommand.GatherItemCommand,
                WaCommand.GatherSchematicCommand,
                WaCommand.CraftItemCommand,
                WaCommand.CraftQueueCommand,
                WaCommand.CraftStopCommand,
                WaCommand.BuildCommand,
                WaCommand.SchematicCommand,
                WaCommand.ModuleSetCommand,
                WaCommand.ModuleListCommand,
                WaCommand.BindCommand,
                WaCommand.ProfileSaveCommand,
                WaCommand.ProfileLoadCommand,
                WaCommand.ProfileListCommand,
                WaCommand.StatusCommand,
                WaCommand.PanicCommand {

    record GuiCommand(Action action) implements WaCommand {
        public enum Action {
            OPEN,
            RESET
        }
    }

    record ProjectCommand(Action action) implements WaCommand {
        public enum Action {
            START,
            PAUSE,
            RESUME,
            STOP,
            STATUS,
            REPLAN
        }
    }

    record GatherItemCommand(String item, int amount) implements WaCommand {
        public GatherItemCommand {
            requireName(item, "Gather item");
            requirePositive(amount, "Gather amount");
        }
    }

    record GatherSchematicCommand() implements WaCommand {
    }

    record CraftItemCommand(String item, int amount) implements WaCommand {
        public CraftItemCommand {
            requireName(item, "Craft item");
            requirePositive(amount, "Craft amount");
        }
    }

    record CraftQueueCommand() implements WaCommand {
    }

    record CraftStopCommand() implements WaCommand {
    }

    record BuildCommand(Action action) implements WaCommand {
        public enum Action {
            START,
            PAUSE,
            RESUME,
            STOP,
            REPAIR,
            STATUS
        }
    }

    record SchematicCommand(Action action) implements WaCommand {
        public enum Action {
            SELECT,
            MATERIALS,
            VERIFY
        }
    }

    record ModuleSetCommand(String module, boolean enabled) implements WaCommand {
        public ModuleSetCommand {
            requireName(module, "Module name");
        }
    }

    record ModuleListCommand() implements WaCommand {
    }

    record BindCommand(String module, String key) implements WaCommand {
        public BindCommand {
            requireName(module, "Bind module");
            requireName(key, "Bind key");
        }
    }

    record ProfileSaveCommand(String name) implements WaCommand {
        public ProfileSaveCommand {
            requireName(name, "Profile name");
        }
    }

    record ProfileLoadCommand(String name) implements WaCommand {
        public ProfileLoadCommand {
            requireName(name, "Profile name");
        }
    }

    record ProfileListCommand() implements WaCommand {
    }

    record StatusCommand() implements WaCommand {
    }

    record PanicCommand() implements WaCommand {
    }

    private static void requireName(String value, String label) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(label + " must not be blank");
        }
    }

    private static void requirePositive(int value, String label) {
        if (value <= 0) {
            throw new IllegalArgumentException(label + " must be positive");
        }
    }
}
