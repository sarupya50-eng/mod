package com.crowclient.mixin;

import com.crowclient.CrowClientMod;
import net.minecraft.client.render.WorldRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/**
 * Customizes the targeted block selection outline color when block_overlay is enabled.
 * Compatible with vanilla, Sodium, and shaders (modifies only the ARGB outline color argument).
 */
@Mixin(WorldRenderer.class)
public class WorldRendererMixin {
    @ModifyVariable(method = "drawBlockOutline", at = @At("HEAD"), argsOnly = true, ordinal = 0)
    private int crowclient$customBlockOutlineColor(int originalColor) {
        if (CrowClientMod.MODULES == null || !CrowClientMod.MODULES.isEnabled("block_overlay")) {
            return originalColor;
        }
        var mod = CrowClientMod.MODULES.get("block_overlay");
        if (mod != null && mod.getSetting("color") != null) {
            int col = mod.getSetting("color").getColor();
            if ((col >>> 24) == 0) col |= 0xFF000000;
            return col;
        }
        return (0xE6 << 24) | (CrowClientMod.accentColor & 0x00FFFFFF);
    }
}
