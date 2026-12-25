package com.crowclient.module.impl.hud;

import com.crowclient.module.ModuleCategory;
import com.crowclient.module.ModuleManager;
import com.crowclient.module.ModuleSetting;

public final class HudModules {
    private HudModules() {}

    public static void register(ModuleManager mgr) {
        mgr.register("fps", "FPS", "Shows your live frame rate on screen.", ModuleCategory.HUD, true, true, 8, 8);
        mgr.register("cps", "CPS", "Tracks live left and right clicks per second.", ModuleCategory.HUD, true, true, 8, 28,
                ModuleSetting.bool("showRmb", "Show right click", true));
        mgr.register("armor_status", "Armor Status", "Shows equipped armor and durability.", ModuleCategory.HUD, true, true, 8, 120,
                ModuleSetting.bool("showDurability", "Show durability text", true));
        mgr.register("ping", "Ping Display", "Shows your latency to the current server.", ModuleCategory.HUD, true, true, 8, 48);
        mgr.register("clock", "Real-Time Clock", "Displays your local system clock.", ModuleCategory.HUD, true, true, 8, 68,
                ModuleSetting.bool("format24h", "24-hour format", false));
        mgr.register("coordinates", "Coordinates", "Displays X, Y, and Z position cleanly.", ModuleCategory.HUD, true, false, 8, 88);
        mgr.register("direction", "Direction", "Shows cardinal facing direction.", ModuleCategory.HUD, true, false, 8, 108);
        mgr.register("biome", "Biome Display", "Displays the biome you are standing in.", ModuleCategory.HUD, true, false, 8, 200);
        mgr.register("keystrokes", "Keystrokes", "Renders live WASD, Space, LMB, and RMB keys.", ModuleCategory.HUD, true, false, 12, 224);
        mgr.register("potion_status", "Potion Status", "Shows active potion effects and timers.", ModuleCategory.HUD, true, true, 8, 280);
        mgr.register("combo_counter", "Combo Counter", "Counts consecutive melee hits landed.", ModuleCategory.HUD, true, false, 120, 8);
        mgr.register("reach_display", "Reach Display", "Displays hit distance on your last attack.", ModuleCategory.HUD, true, false, 120, 28);
        mgr.register("server_ip", "Server IP", "Displays the active multiplayer host.", ModuleCategory.HUD, true, false, 120, 48);
        mgr.register("memory_usage", "Memory / RAM", "Shows JVM heap usage and percentage.", ModuleCategory.HUD, true, false, 120, 68);
        mgr.register("speedometer", "Speedometer", "Displays movement speed in blocks/sec.", ModuleCategory.HUD, true, false, 120, 88);
        mgr.register("day_counter", "Day Counter", "Shows the current world day number.", ModuleCategory.HUD, true, false, 120, 108);
        mgr.register("block_counter", "Block Counter", "Counts matching blocks held in inventory.", ModuleCategory.HUD, true, false, 120, 128);
        mgr.register("pack_display", "Pack Display", "Displays the top active resource pack.", ModuleCategory.HUD, true, false, 120, 148);
        mgr.register("tool_durability", "Tool Durability", "Shows remaining durability of held item.", ModuleCategory.HUD, true, true, 120, 168);
        mgr.register("elytra_durability", "Elytra Durability", "Highlights elytra wear while flying.", ModuleCategory.HUD, true, false, 120, 188);
        mgr.register("arrow_counter", "Arrow Counter", "Counts total arrows in your inventory.", ModuleCategory.HUD, true, false, 120, 208);
        mgr.register("totem_counter", "Totem Counter", "Shows how many Totems of Undying remain.", ModuleCategory.HUD, true, false, 120, 228);
        mgr.register("gapple_counter", "Gapple Counter", "Counts golden apples in your inventory.", ModuleCategory.HUD, true, false, 120, 248);
        mgr.register("health_numeric", "Health Numeric", "Shows exact numeric HP above your bar.", ModuleCategory.HUD, true, false, 240, 8);
        mgr.register("saturation_bar", "Saturation Bar", "Displays food saturation readout.", ModuleCategory.HUD, true, false, 240, 28);
        mgr.register("now_playing", "Now Playing", "Shows Spotify, YouTube & music playback on HUD.", ModuleCategory.HUD, true, true, 8, 368);
    }
}
