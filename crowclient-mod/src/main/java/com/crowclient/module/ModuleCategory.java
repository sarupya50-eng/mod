package com.crowclient.module;

public enum ModuleCategory {
    ALL("All"),
    HUD("HUD"),
    PVP("PvP"),
    VISUAL("Visual"),
    SERVER("Server"),
    MECHANIC("Mechanic"),
    UTILITY("Utility");

    private final String label;

    ModuleCategory(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
