package com.crowclient.module.impl.utility;

import com.crowclient.module.ModuleCategory;
import com.crowclient.module.ModuleManager;
import com.crowclient.module.ModuleSetting;

public final class UtilityModules {
    private UtilityModules() {}

    public static void register(ModuleManager mgr) {
        mgr.register("chat_timestamps", "Chat Timestamps", "Prefixes chat lines with HH:MM.", ModuleCategory.UTILITY, false, true, 0, 0);
        mgr.register("chat_antispam", "Chat Anti-Spam", "Collapses duplicate lines with (xN).", ModuleCategory.UTILITY, false, true, 0, 0);
        mgr.register("chat_copy", "Click to Copy", "Right-click any chat message to copy it.", ModuleCategory.UTILITY, false, true, 0, 0);
        mgr.register("hud_snap", "HUD Grid Snap", "Snaps dragged overlays to clean lines.", ModuleCategory.UTILITY, false, true, 0, 0);
        mgr.register("cyber_ui_sfx", "Cyber UI Chimes", "Harmonic UI clicks scaled by custom pitch.", ModuleCategory.UTILITY, false, true, 0, 0)
                .addSetting(ModuleSetting.number("pitch", "Chime Pitch", 1.15, 0.7, 1.8, 0.05));
    }
}
