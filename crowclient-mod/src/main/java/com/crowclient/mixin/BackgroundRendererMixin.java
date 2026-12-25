package com.crowclient.mixin;

import com.crowclient.CrowClientMod;
import net.minecraft.block.enums.CameraSubmersionType;
import net.minecraft.client.render.BackgroundRenderer;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.Fog;
import net.minecraft.client.render.FogShape;
import org.joml.Vector4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Implements client-side visual fog controls (no_fog, clear_water, clear_lava) for Minecraft 1.21.4.
 */
@Mixin(BackgroundRenderer.class)
public class BackgroundRendererMixin {
    @Inject(method = "applyFog", at = @At("RETURN"), cancellable = true)
    private static void crowclient$modifyFog(
            Camera camera,
            BackgroundRenderer.FogType fogType,
            Vector4f color,
            float viewDistance,
            boolean thickenFog,
            float tickDelta,
            CallbackInfoReturnable<Fog> cir
    ) {
        if (CrowClientMod.MODULES == null || camera == null) return;
        CameraSubmersionType sub = camera.getSubmersionType();

        if (sub == CameraSubmersionType.WATER && CrowClientMod.MODULES.isEnabled("clear_water")) {
            cir.setReturnValue(new Fog(viewDistance * 0.65f, viewDistance * 2.5f, FogShape.CYLINDER, color.x, color.y, color.z, 0.25f));
            return;
        }
        if (sub == CameraSubmersionType.LAVA && CrowClientMod.MODULES.isEnabled("clear_lava")) {
            cir.setReturnValue(new Fog(viewDistance * 0.35f, viewDistance * 1.4f, FogShape.CYLINDER, color.x, color.y, color.z, 0.45f));
            return;
        }
        if (sub == CameraSubmersionType.NONE && CrowClientMod.MODULES.isEnabled("no_fog")) {
            cir.setReturnValue(Fog.DUMMY);
        }
    }
}
