package com.crowclient.mixin;

import com.crowclient.CrowClientMod;
import net.minecraft.client.option.GameOptions;
import net.minecraft.client.render.entity.EntityRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Adjusts nametag background box opacity cleanly when nametag_bg is enabled.
 */
@Mixin(EntityRenderer.class)
public abstract class EntityRendererMixin {
    @Redirect(
            method = "renderLabelIfPresent",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/option/GameOptions;getTextBackgroundOpacity(F)F"
            )
    )
    private float crowclient$nametagBgOpacity(GameOptions options, float fallback) {
        if (CrowClientMod.MODULES != null && CrowClientMod.MODULES.isEnabled("nametag_bg")) {
            var mod = CrowClientMod.MODULES.get("nametag_bg");
            if (mod != null && mod.getSetting("alpha") != null) {
                return (float) Math.max(0.0, Math.min(1.0, mod.getSetting("alpha").getNumber()));
            }
            return 0.0f;
        }
        return options.getTextBackgroundOpacity(fallback);
    }
}
