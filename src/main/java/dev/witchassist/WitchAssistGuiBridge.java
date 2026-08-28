package dev.witchassist;

import net.minecraft.client.MinecraftClient;

interface WitchAssistGuiBridge {
    dev.witchassist.command.CommandResult open(
            MinecraftClient client,
            dev.witchassist.core.ModulePlatform modulePlatform);

    dev.witchassist.command.CommandResult reset(
            MinecraftClient client,
            dev.witchassist.core.ModulePlatform modulePlatform);

    final class ClickScreenBridge implements WitchAssistGuiBridge {
        @Override
        public dev.witchassist.command.CommandResult open(
                MinecraftClient client,
                dev.witchassist.core.ModulePlatform modulePlatform) {
            if (client == null) {
                return dev.witchassist.command.CommandResult.failure("Minecraft client is not available.");
            }
            client.setScreen(new dev.witchassist.gui.WitchAssistClickGuiScreen(modulePlatform));
            return dev.witchassist.command.CommandResult.success("gui ready");
        }

        @Override
        public dev.witchassist.command.CommandResult reset(
                MinecraftClient client,
                dev.witchassist.core.ModulePlatform modulePlatform) {
            if (client == null) {
                return dev.witchassist.command.CommandResult.failure("Minecraft client is not available.");
            }
            dev.witchassist.gui.WitchAssistClickGuiScreen screen =
                    new dev.witchassist.gui.WitchAssistClickGuiScreen(modulePlatform);
            screen.resetLayout();
            client.setScreen(screen);
            return dev.witchassist.command.CommandResult.success("gui reset");
        }
    }
}
