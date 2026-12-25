package com.crowclient.module.impl.pvp;

import com.crowclient.module.ModuleCategory;
import com.crowclient.module.ModuleManager;
import com.crowclient.module.ModuleSetting;

public final class PvpModules {
    private PvpModules() {}

    public static void register(ModuleManager mgr) {
        mgr.register("toggle_sprint", "Toggle Sprint", "Keep sprinting without holding Ctrl.", ModuleCategory.PVP, true, true, 8, 340);
        mgr.register("toggle_sneak", "Toggle Sneak", "Toggle crouch with a single key press.", ModuleCategory.PVP, false, false, 0, 0);
        mgr.register("hit_color", "Hit Color", "Customize entity damage flash tint.", ModuleCategory.PVP, false, true, 0, 0,
                ModuleSetting.color("tint", "Damage tint", 0x66FF4444));
        mgr.register("low_fire", "Low Fire", "Lowers burning overlay for better vision.", ModuleCategory.PVP, false, true, 0, 0,
                ModuleSetting.number("offset", "Vertical drop", 0.35, 0.1, 0.6, 0.05));
        mgr.register("no_hurt_cam", "No Hurt Cam", "Disables camera shake when hit.", ModuleCategory.PVP, false, false, 0, 0);
        mgr.register("damage_tilt_off", "Damage Tilt Off", "Keeps directional damage tilt flat.", ModuleCategory.PVP, false, false, 0, 0);
        mgr.register("crosshair", "Crosshair", "Custom crisp crosshair styles and colors.", ModuleCategory.PVP, false, false, 0, 0,
                ModuleSetting.number("size", "Crosshair size", 5, 2, 12, 1));
        mgr.register("bow_charge", "Bow Charge Bar", "Displays draw percentage while aiming.", ModuleCategory.PVP, true, false, 240, 48);
        mgr.register("pearl_cooldown", "Pearl Cooldown", "Tracks ender pearl cooldown timer.", ModuleCategory.PVP, true, false, 240, 68);
        mgr.register("crystal_counter", "Crystal Counter", "Counts End Crystals in your inventory.", ModuleCategory.PVP, true, false, 240, 88);
        mgr.register("target_info", "Target Info HUD", "Compact card for the player you hit.", ModuleCategory.PVP, true, false, 240, 120);
    }
}
