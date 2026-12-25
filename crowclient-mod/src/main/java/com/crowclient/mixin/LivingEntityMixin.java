package com.crowclient.mixin;

import com.crowclient.CrowClientMod;
import net.minecraft.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Keeps directional damage tilt flat when damage_tilt_off is enabled.
 */
@Mixin(LivingEntity.class)
public class LivingEntityMixin {
    @Inject(method = "getDamageTiltYaw", at = @At("HEAD"), cancellable = true)
    private void crowclient$flatDamageTilt(CallbackInfoReturnable<Float> cir) {
        if (CrowClientMod.MODULES != null && CrowClientMod.MODULES.isEnabled("damage_tilt_off")) {
            cir.setReturnValue(0.0f);
        }
    }
}
