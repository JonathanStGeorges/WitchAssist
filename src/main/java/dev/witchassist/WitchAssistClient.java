package dev.witchassist;

import com.mojang.brigadier.arguments.StringArgumentType;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class WitchAssistClient implements ClientModInitializer {
    public static final String MOD_ID = "witchassist";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);
    private static final int DEFAULT_MAX_MODULE_TICKS_PER_CYCLE = 8;
    private static final int UI_SMOKE_DELAY_TICKS = 240;

    private final dev.witchassist.core.ModulePlatform modulePlatform =
            new dev.witchassist.core.ModulePlatform(dev.witchassist.core.ModuleRegistry.instance());
    private final dev.witchassist.runtime.WitchAssistRuntime runtime =
            new dev.witchassist.runtime.WitchAssistRuntime(modulePlatform, DEFAULT_MAX_MODULE_TICKS_PER_CYCLE);
    private final dev.witchassist.command.WaCommandDispatcher commandDispatcher =
            new dev.witchassist.command.WaCommandDispatcher(runtime);
    private final WitchAssistGuiBridge guiBridge = new WitchAssistGuiBridge.ClickScreenBridge();
    private final dev.witchassist.fabric.MinecraftClientObservationFactory observationFactory =
            new dev.witchassist.fabric.MinecraftClientObservationFactory();
    private final dev.witchassist.fabric.FabricInputReleaseAdapter inputRelease =
            new dev.witchassist.fabric.FabricInputReleaseAdapter();

    private KeyBinding openGuiKeyBinding;
    private KeyBinding panicKeyBinding;
    private int uiSmokeTicks;
    private boolean uiSmokeOpened;

    @Override
    public void onInitializeClient() {
        runtime.bootstrap();
        runtime.updateCapabilities(new dev.witchassist.integration.CapabilityRegistry(
                        new dev.witchassist.fabric.FabricModPresenceProbe())
                .snapshot());
        registerKeyBindings();
        registerTickCallbacks();
        registerConnectionCallbacks();
        registerClientCommands();
        LOGGER.info("WitchAssist client bootstrap initialized");
    }

    private void registerKeyBindings() {
        openGuiKeyBinding = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.witchassist.open_gui",
                InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_RIGHT_SHIFT,
                "key.categories.witchassist"));

        panicKeyBinding = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.witchassist.panic",
                InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_END,
                "key.categories.witchassist"));
    }

    private void registerTickCallbacks() {
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            observeClientState(client);
            drainKeybindings(client);
            openUiSmokeIfRequested(client);
            tickRuntime(client);
        });
    }

    private void openUiSmokeIfRequested(MinecraftClient client) {
        if (uiSmokeOpened || !Boolean.getBoolean("witchassist.uiSmoke")) {
            return;
        }
        uiSmokeTicks += 1;
        if (uiSmokeTicks < UI_SMOKE_DELAY_TICKS) {
            return;
        }
        dev.witchassist.command.CommandResult result = guiBridge.open(client, modulePlatform);
        if (result.success()) {
            uiSmokeOpened = true;
            LOGGER.info("WitchAssist UI smoke screen opened");
        }
    }

    private void registerConnectionCallbacks() {
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> {
            inputRelease.releaseForDisconnect(client);
            runtime.disconnectWorld("client disconnect");
        });
        ClientPlayConnectionEvents.JOIN.register((handler, sender, client) -> observeClientState(client));
    }

    private void registerClientCommands() {
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) -> dispatcher.register(
                ClientCommandManager.literal("wa")
                        .executes(context -> executeCommand(context.getSource(), "/wa gui"))
                        .then(ClientCommandManager.argument("command", StringArgumentType.greedyString())
                                .executes(context -> executeCommand(
                                        context.getSource(),
                                        "/wa " + StringArgumentType.getString(context, "command"))))));
    }

    private void observeClientState(MinecraftClient client) {
        try {
            dev.witchassist.fabric.MinecraftClientObservation observation = observationFactory.observe(client);
            runtime.observe(new dev.witchassist.runtime.WitchAssistRuntime.ClientObservationSnapshot(
                    observation.worldSessionId(),
                    observation.worldConnected(),
                    observation.inventoryCounts(),
                    observation.totalInventoryCount(),
                    java.util.Set.of(),
                    java.util.Set.of()));
        } catch (RuntimeException exception) {
            LOGGER.warn("WitchAssist observation update failed", exception);
        }
    }

    private void drainKeybindings(MinecraftClient client) {
        while (openGuiKeyBinding.wasPressed()) {
            dev.witchassist.command.WaCommand.GuiCommand command =
                    new dev.witchassist.command.WaCommand.GuiCommand(dev.witchassist.command.WaCommand.GuiCommand.Action.OPEN);
            showResult(client, applyGuiCommand(command, runtime.execute(command)));
        }

        while (panicKeyBinding.wasPressed()) {
            inputRelease.releaseForPanic(client);
            runtime.panic("End key panic");
            showResult(client, dev.witchassist.command.CommandResult.success("WitchAssist panic completed."));
        }
    }

    private void tickRuntime(MinecraftClient client) {
        try {
            runtime.tick();
        } catch (RuntimeException exception) {
            LOGGER.error("WitchAssist runtime tick failed", exception);
            showResult(client, dev.witchassist.command.CommandResult.failure(
                    "Runtime tick failed: " + failureDetail(exception)));
        }
    }

    private int executeCommand(FabricClientCommandSource source, String rawInput) {
        dev.witchassist.command.WaCommand command;
        try {
            command = commandDispatcher.parse(rawInput);
        } catch (RuntimeException exception) {
            source.sendError(Text.literal(failureMessage(exception)));
            return 0;
        }

        dev.witchassist.command.CommandResult result = runtime.execute(command);
        result = applyClientSideEffects(source.getClient(), command, result);
        if (result.success()) {
            source.sendFeedback(Text.literal(result.message()));
            return 1;
        }
        source.sendError(Text.literal(result.message()));
        return 0;
    }

    private dev.witchassist.command.CommandResult applyClientSideEffects(
            MinecraftClient client,
            dev.witchassist.command.WaCommand command,
            dev.witchassist.command.CommandResult result) {
        if (!result.success()) {
            return result;
        }
        if (command instanceof dev.witchassist.command.WaCommand.GuiCommand guiCommand) {
            return applyGuiCommand(guiCommand, result);
        }
        if (command instanceof dev.witchassist.command.WaCommand.PanicCommand) {
            inputRelease.releaseForPanic(client);
        } else if (command instanceof dev.witchassist.command.WaCommand.ProjectCommand project
                && (project.action() == dev.witchassist.command.WaCommand.ProjectCommand.Action.PAUSE
                        || project.action() == dev.witchassist.command.WaCommand.ProjectCommand.Action.STOP)) {
            inputRelease.releaseForPause(client);
        } else if (command instanceof dev.witchassist.command.WaCommand.BuildCommand build
                && (build.action() == dev.witchassist.command.WaCommand.BuildCommand.Action.PAUSE
                        || build.action() == dev.witchassist.command.WaCommand.BuildCommand.Action.STOP)) {
            inputRelease.releaseForPause(client);
        } else if (command instanceof dev.witchassist.command.WaCommand.CraftStopCommand) {
            inputRelease.releaseForPause(client);
        } else if (command instanceof dev.witchassist.command.WaCommand.ModuleSetCommand module && !module.enabled()) {
            inputRelease.releaseForDisable(client);
        }
        return result;
    }

    private dev.witchassist.command.CommandResult applyGuiCommand(
            dev.witchassist.command.WaCommand.GuiCommand command,
            dev.witchassist.command.CommandResult runtimeResult) {
        dev.witchassist.command.CommandResult bridgeResult = switch (command.action()) {
            case OPEN -> guiBridge.open(MinecraftClient.getInstance(), modulePlatform);
            case RESET -> guiBridge.reset(MinecraftClient.getInstance(), modulePlatform);
        };
        if (!bridgeResult.success()) {
            return bridgeResult;
        }
        return runtimeResult;
    }

    private void showResult(MinecraftClient client, dev.witchassist.command.CommandResult result) {
        if (client.player != null) {
            client.player.sendMessage(Text.literal(result.message()), true);
        } else if (result.success()) {
            LOGGER.info(result.message());
        } else {
            LOGGER.warn(result.message());
        }
    }

    private static String failureMessage(RuntimeException exception) {
        return exception.getMessage() == null || exception.getMessage().isBlank()
                ? exception.getClass().getSimpleName()
                : exception.getMessage();
    }

    private static String failureDetail(RuntimeException exception) {
        return failureMessage(exception);
    }
}
