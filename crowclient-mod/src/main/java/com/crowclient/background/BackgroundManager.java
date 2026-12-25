package com.crowclient.background;

import com.crowclient.CrowClientMod;
import com.crowclient.module.Module;

/**
 * Manages global and per-module HUD backgrounds (BG / No BG mode)
 * and clean backdrop styling across Crow Client screens.
 */
public final class BackgroundManager {
    public enum HudBgMode {
        GLASS("Glass"),
        CLEAR("No BG");

        private final String label;

        HudBgMode(String label) {
            this.label = label;
        }

        public String getLabel() {
            return label;
        }
    }

    private BackgroundManager() {}

    public static boolean allHudHaveBg() {
        if (CrowClientMod.MODULES == null) return true;
        int hud = 0;
        int withBg = 0;
        for (Module m : CrowClientMod.MODULES.getAll()) {
            if (m.isHud()) {
                hud++;
                if (m.isShowBackground()) withBg++;
            }
        }
        return hud == 0 || withBg >= (hud / 2);
    }

    public static void setAllHudBackgrounds(boolean show) {
        if (CrowClientMod.MODULES == null) return;
        for (Module m : CrowClientMod.MODULES.getAll()) {
            if (m.isHud()) {
                m.setShowBackground(show);
            }
        }
        CrowClientMod.saveConfig();
    }

    public static void toggleModuleBackground(Module m) {
        if (m == null) return;
        m.setShowBackground(!m.isShowBackground());
        CrowClientMod.saveConfig();
    }

    public static HudBgMode getCurrentMode() {
        return allHudHaveBg() ? HudBgMode.GLASS : HudBgMode.CLEAR;
    }
}
