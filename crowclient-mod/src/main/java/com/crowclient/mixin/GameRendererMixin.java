package com.crowclient.mixin;

import com.crowclient.CrowClientMod;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.GameRenderer;
import net.minecraft.client.util.math.MatrixStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(GameRenderer.class)
public class GameRendererMixin {
    @Inject(method = "getFov", at = @At("RETURN"), cancellable = true)
    private void crowclient$applyZoom(Camera camera, float tickDelta, boolean changingFov, CallbackInfoReturnable<Float> cir) {
        if (CrowClientMod.MODULES == null) return;
        long nowNs = System.nanoTime();
        double dt = CrowClientMod.lastZoomFrameNs == 0L
                ? 0.016
                : Math.min(0.1, (nowNs - CrowClientMod.lastZoomFrameNs) / 1_000_000_000.0);
        CrowClientMod.lastZoomFrameNs = nowNs;

        boolean holdingZoom = CrowClientMod.MODULES.isEnabled("zoom")
                && CrowClientMod.ZOOM_KEY != null
                && CrowClientMod.ZOOM_KEY.isPressed();
        double target = holdingZoom ? CrowClientMod.zoomTarget : 1.0;
        double alpha = 1.0 - Math.exp(-14.0 * dt);
        CrowClientMod.zoomCurrent += (target - CrowClientMod.zoomCurrent) * alpha;
        if (Math.abs(1.0 - CrowClientMod.zoomCurrent) < 0.001 && !holdingZoom) {
            CrowClientMod.zoomCurrent = 1.0;
        }
        if (CrowClientMod.zoomCurrent < 0.999) {
            cir.setReturnValue((float) (cir.getReturnValue() * CrowClientMod.zoomCurrent));
        }
    }

    @Inject(method = "bobView", at = @At("HEAD"), cancellable = true)
    private void crowclient$minimalBob(MatrixStack matrices, float tickDelta, CallbackInfo ci) {
        if (CrowClientMod.MODULES != null && CrowClientMod.MODULES.isEnabled("minimal_bob")) {
            ci.cancel();
        }
    }

    @Inject(method = "tiltViewWhenHurt", at = @At("HEAD"), cancellable = true)
    private void crowclient$noHurtCam(MatrixStack matrices, float tickDelta, CallbackInfo ci) {
        if (CrowClientMod.MODULES != null && CrowClientMod.MODULES.isEnabled("no_hurt_cam")) {
            ci.cancel();
        }
    }
}
