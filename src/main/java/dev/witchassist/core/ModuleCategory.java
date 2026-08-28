package dev.witchassist.core;

public enum ModuleCategory {
    AUTOMATION("Automation"),
    SCHEMATIC("Schematic"),
    PLAYER("Player"),
    MOVEMENT("Movement"),
    WORLD("World"),
    RENDER("Render"),
    INTEGRATIONS("Integrations"),
    HUD("HUD");

    private final String displayName;

    ModuleCategory(String displayName) {
        this.displayName = displayName;
    }

    public String displayName() {
        return displayName;
    }
}
