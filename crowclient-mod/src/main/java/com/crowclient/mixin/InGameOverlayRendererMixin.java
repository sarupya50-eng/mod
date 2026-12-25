package com.crowclient.mixin;

import com.crowclient.CrowClientMod;
import net.minecraft.client.gui.hud.InGameOverlayRenderer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Lowers the first-person burning overlay cleanly when low_fire is enabled.
 */
@Mixin(InGameOverlayRenderer.class)
public class InGameOverlayRendererMixin {
    @Inject(method = "renderFireOverlay", at = @At("HEAD"))
    private static void crowclient$lowerFireStart(MatrixStack matrices, VertexConsumerProvider vertexConsumers, CallbackInfo ci) {
        if (CrowClientMod.MODULES == null || !CrowClientMod.MODULES.isEnabled("low_fire")) return;
        var mod = CrowClientMod.MODULES.get("low_fire");
        float drop = (mod != null && mod.getSetting("offset") != null)
                ? (float) mod.getSetting("offset").getNumber()
                : 0.35f;
        matrices.push();
        matrices.translate(0.0f, -drop, 0.0f);
    }

    @Inject(method = "renderFireOverlay", at = @At("RETURN"))
    private static void crowclient$lowerFireEnd(MatrixStack matrices, VertexConsumerProvider vertexConsumers, CallbackInfo ci) {
        if (CrowClientMod.MODULES == null || !CrowClientMod.MODULES.isEnabled("low_fire")) return;
        matrices.pop();
    }
}
