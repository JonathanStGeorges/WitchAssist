package dev.witchassist.modmenu;

import com.terraformersmc.modmenu.api.ConfigScreenFactory;
import com.terraformersmc.modmenu.api.ModMenuApi;
import dev.witchassist.core.ModuleRegistry;
import dev.witchassist.gui.WitchAssistClickGuiScreen;

public final class WitchAssistModMenu implements ModMenuApi {
    @Override
    public ConfigScreenFactory<?> getModConfigScreenFactory() {
        return parent -> new WitchAssistClickGuiScreen(ModuleRegistry.instance());
    }
}
