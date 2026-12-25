package com.crowclient.module.impl.visual;

import com.crowclient.module.ModuleCategory;
import com.crowclient.module.ModuleManager;
import com.crowclient.module.ModuleSetting;

public final class VisualModules {
    private VisualModules() {}

    public static void register(ModuleManager mgr) {
        mgr.register("zoom", "Zoom", "Smooth cinematic zoom while holding C.", ModuleCategory.VISUAL, false, true, 0, 0,
                ModuleSetting.number("fovFactor", "Zoom factor", 0.28, 0.08, 0.75, 0.04));
        mgr.register("fullbright", "Fullbright", "Removes harsh cave and night darkness.", ModuleCategory.VISUAL, false, true, 0, 0);
        mgr.register("freelook", "FreeLook", "Look 360 around without turning player.", ModuleCategory.VISUAL, false, true, 0, 0);
        mgr.register("time_changer", "Time Changer", "Override client-side sky time of day.", ModuleCategory.VISUAL, false, false, 0, 0,
                ModuleSetting.number("time", "Sky time", 6000, 0, 24000, 500));
        mgr.register("weather_changer", "Weather Changer", "Force clear skies, rain, or storm visually.", ModuleCategory.VISUAL, false, false, 0, 0,
                ModuleSetting.number("mode", "0=Clear 1=Rain 2=Thunder", 0, 0, 2, 1));
        mgr.register("clear_water", "Clear Water", "Improves visibility while underwater.", ModuleCategory.VISUAL, false, false, 0, 0);
        mgr.register("clear_lava", "Clear Lava", "Reduces dense fog inside lava.", ModuleCategory.VISUAL, false, false, 0, 0);
        mgr.register("no_fog", "Fog Control", "Disables thick horizon and nether fog.", ModuleCategory.VISUAL, false, false, 0, 0);
        mgr.register("minimal_bob", "Minimal Bobbing", "Turns off camera view bobbing while walking.", ModuleCategory.VISUAL, false, true, 0, 0);
        mgr.register("transparent_inv", "Clean Inventory", "Removes dark tint behind inventory GUI.", ModuleCategory.VISUAL, false, false, 0, 0);
        mgr.register("chat_opacity", "Chat Background", "Tweaks chat box background opacity.", ModuleCategory.VISUAL, false, true, 0, 0,
                ModuleSetting.number("alpha", "Opacity", 0.35, 0.0, 1.0, 0.05));
        mgr.register("scoreboard_clean", "Scoreboard Clean", "Hides red sidebar numbers cleanly.", ModuleCategory.VISUAL, false, true, 0, 0);
        mgr.register("entity_shadow", "Hide Shadows", "Hides ground shadows under entities.", ModuleCategory.VISUAL, false, false, 0, 0);
        mgr.register("particles_mult", "Particle Limit", "Throttles particle spawns for FPS.", ModuleCategory.VISUAL, false, false, 0, 0,
                ModuleSetting.number("ratio", "Keep ratio", 0.4, 0.0, 1.0, 0.1));
        mgr.register("nametag_bg", "Nametag Style", "Adjusts background opacity on nametags.", ModuleCategory.VISUAL, false, false, 0, 0,
                ModuleSetting.number("alpha", "Background opacity", 0.0, 0.0, 1.0, 0.05));
        mgr.register("own_nametag", "Own Nametag", "Shows your own nametag in third person.", ModuleCategory.VISUAL, false, true, 0, 0);
        mgr.register("motion_blur", "Motion Blur", "Smooth speed-reactive blur when turning camera.", ModuleCategory.VISUAL, false, false, 0, 0,
                ModuleSetting.number("strength", "Blur strength", 0.45, 0.1, 0.85, 0.05));
        mgr.register("block_overlay", "Block Overlay", "Custom colored outline on the targeted block.", ModuleCategory.VISUAL, false, true, 0, 0,
                ModuleSetting.color("color", "Outline color", 0xFF2E86FF));
        mgr.register("static_fov", "Static FOV", "Locks FOV while sprinting or using speed effects.", ModuleCategory.VISUAL, false, false, 0, 0);
        mgr.register("custom_vignette", "Custom Vignette", "Subtle tinted darkening around screen edges.", ModuleCategory.VISUAL, false, false, 0, 0,
                ModuleSetting.number("alpha", "Intensity", 0.35, 0.05, 0.75, 0.05),
                ModuleSetting.color("color", "Edge tint", 0xFF050811));
    }
}
