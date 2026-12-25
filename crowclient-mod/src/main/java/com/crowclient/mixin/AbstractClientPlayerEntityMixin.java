package com.crowclient.mixin;

import com.crowclient.CrowClientMod;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Keeps FOV steady when sprinting, flying, or affected by Speed/Slowness when static_fov is enabled.
 */
@Mixin(AbstractClientPlayerEntity.class)
public class AbstractClientPlayerEntityMixin {
    @Inject(method = "getFovMultiplier", at = @At("HEAD"), cancellable = true)
    private void crowclient$lockStaticFov(boolean firstPerson, float fovEffectScale, CallbackInfoReturnable<Float> cir) {
        if (CrowClientMod.MODULES != null && CrowClientMod.MODULES.isEnabled("static_fov")) {
            cir.setReturnValue(1.0f);
        }
    }
}
