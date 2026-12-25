package com.crowclient.mixin;

import com.crowclient.CrowClientMod;
import net.minecraft.client.Mouse;
import org.lwjgl.glfw.GLFW;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArgs;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.invoke.arg.Args;

@Mixin(Mouse.class)
public class MouseMixin {
    @Inject(method = "onMouseButton", at = @At("HEAD"))
    private void crowclient$trackCps(long window, int button, int action, int mods, CallbackInfo ci) {
        if (action == GLFW.GLFW_PRESS) {
            if (button == GLFW.GLFW_MOUSE_BUTTON_LEFT) CrowClientMod.recordLeftClick();
            if (button == GLFW.GLFW_MOUSE_BUTTON_RIGHT) CrowClientMod.recordRightClick();
        }
    }

    @Inject(method = "onMouseScroll", at = @At("HEAD"), cancellable = true)
    private void crowclient$zoomScroll(long window, double horizontal, double vertical, CallbackInfo ci) {
        if (CrowClientMod.MODULES != null && CrowClientMod.MODULES.isEnabled("zoom")
                && CrowClientMod.MODULES.isEnabled("zoom_scroll")
                && CrowClientMod.ZOOM_KEY != null
                && CrowClientMod.ZOOM_KEY.isPressed()) {
            double step = vertical > 0 ? 0.85 : 1.18;
            CrowClientMod.zoomTarget = Math.max(0.08, Math.min(0.75, CrowClientMod.zoomTarget * step));
            ci.cancel();
        }
    }

    @ModifyArgs(
            method = "updateMouse",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/network/ClientPlayerEntity;changeLookDirection(DD)V"
            )
    )
    private void crowclient$modifyLookDelta(Args args) {
        double dx = args.get(0);
        double dy = args.get(1);
        double scale = CrowClientMod.zoomCurrent < 0.999 ? CrowClientMod.zoomCurrent : 1.0;

        if (CrowClientMod.freeLookActive) {
            CrowClientMod.freeLookYaw += (float) (dx * 0.15 * scale);
            CrowClientMod.freeLookPitch = Math.max(-90f, Math.min(90f,
                    CrowClientMod.freeLookPitch + (float) (dy * 0.15 * scale)));
            args.set(0, 0.0);
            args.set(1, 0.0);
        } else if (scale < 0.999) {
            args.set(0, dx * scale);
            args.set(1, dy * scale);
        }
    }
}
