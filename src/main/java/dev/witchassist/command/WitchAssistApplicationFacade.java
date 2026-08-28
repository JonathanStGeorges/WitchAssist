package dev.witchassist.command;

public interface WitchAssistApplicationFacade {
    default CommandResult execute(WaCommand command) {
        return switch (command) {
            case WaCommand.GuiCommand guiCommand -> handleGui(guiCommand);
            case WaCommand.ProjectCommand projectCommand -> handleProject(projectCommand);
            case WaCommand.GatherItemCommand gatherItemCommand -> handleGatherItem(gatherItemCommand);
            case WaCommand.GatherSchematicCommand gatherSchematicCommand -> handleGatherSchematic(gatherSchematicCommand);
            case WaCommand.CraftItemCommand craftItemCommand -> handleCraftItem(craftItemCommand);
            case WaCommand.CraftQueueCommand craftQueueCommand -> handleCraftQueue(craftQueueCommand);
            case WaCommand.CraftStopCommand craftStopCommand -> handleCraftStop(craftStopCommand);
            case WaCommand.BuildCommand buildCommand -> handleBuild(buildCommand);
            case WaCommand.SchematicCommand schematicCommand -> handleSchematic(schematicCommand);
            case WaCommand.ModuleSetCommand moduleSetCommand -> handleModuleSet(moduleSetCommand);
            case WaCommand.ModuleListCommand moduleListCommand -> handleModuleList(moduleListCommand);
            case WaCommand.BindCommand bindCommand -> handleBind(bindCommand);
            case WaCommand.ProfileSaveCommand profileSaveCommand -> handleProfileSave(profileSaveCommand);
            case WaCommand.ProfileLoadCommand profileLoadCommand -> handleProfileLoad(profileLoadCommand);
            case WaCommand.ProfileListCommand profileListCommand -> handleProfileList(profileListCommand);
            case WaCommand.StatusCommand statusCommand -> handleStatus(statusCommand);
            case WaCommand.PanicCommand panicCommand -> handlePanic(panicCommand);
        };
    }

    default CommandResult handleGui(WaCommand.GuiCommand command) {
        return unsupported(command);
    }

    default CommandResult handleProject(WaCommand.ProjectCommand command) {
        return unsupported(command);
    }

    default CommandResult handleGatherItem(WaCommand.GatherItemCommand command) {
        return unsupported(command);
    }

    default CommandResult handleGatherSchematic(WaCommand.GatherSchematicCommand command) {
        return unsupported(command);
    }

    default CommandResult handleCraftItem(WaCommand.CraftItemCommand command) {
        return unsupported(command);
    }

    default CommandResult handleCraftQueue(WaCommand.CraftQueueCommand command) {
        return unsupported(command);
    }

    default CommandResult handleCraftStop(WaCommand.CraftStopCommand command) {
        return unsupported(command);
    }

    default CommandResult handleBuild(WaCommand.BuildCommand command) {
        return unsupported(command);
    }

    default CommandResult handleSchematic(WaCommand.SchematicCommand command) {
        return unsupported(command);
    }

    default CommandResult handleModuleSet(WaCommand.ModuleSetCommand command) {
        return unsupported(command);
    }

    default CommandResult handleModuleList(WaCommand.ModuleListCommand command) {
        return unsupported(command);
    }

    default CommandResult handleBind(WaCommand.BindCommand command) {
        return unsupported(command);
    }

    default CommandResult handleProfileSave(WaCommand.ProfileSaveCommand command) {
        return unsupported(command);
    }

    default CommandResult handleProfileLoad(WaCommand.ProfileLoadCommand command) {
        return unsupported(command);
    }

    default CommandResult handleProfileList(WaCommand.ProfileListCommand command) {
        return unsupported(command);
    }

    default CommandResult handleStatus(WaCommand.StatusCommand command) {
        return unsupported(command);
    }

    default CommandResult handlePanic(WaCommand.PanicCommand command) {
        return unsupported(command);
    }

    private static CommandResult unsupported(WaCommand command) {
        return CommandResult.failure("No application handler registered for " + command.getClass().getSimpleName());
    }
}
