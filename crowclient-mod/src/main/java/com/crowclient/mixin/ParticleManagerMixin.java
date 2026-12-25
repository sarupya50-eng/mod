package com.crowclient.mixin;

import com.crowclient.CrowClientMod;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleManager;
import net.minecraft.particle.ParticleEffect;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.concurrent.ThreadLocalRandom;

/**
 * Throttles spawned particles according to the configured ratio when particles_mult is enabled.
 */
@Mixin(ParticleManager.class)
public class ParticleManagerMixin {
    @Inject(
            method = "addParticle(Lnet/minecraft/particle/ParticleEffect;DDDDDD)Lnet/minecraft/client/particle/Particle;",
            at = @At("HEAD"),
            cancellable = true
    )
    private void crowclient$limitParticles(
            ParticleEffect parameters,
            double x, double y, double z,
            double velocityX, double velocityY, double velocityZ,
            CallbackInfoReturnable<Particle> cir
    ) {
        if (CrowClientMod.MODULES == null || !CrowClientMod.MODULES.isEnabled("particles_mult")) return;
        var mod = CrowClientMod.MODULES.get("particles_mult");
        double keepRatio = (mod != null && mod.getSetting("ratio") != null)
                ? Math.max(0.0, Math.min(1.0, mod.getSetting("ratio").getNumber()))
                : 0.4;
        if (keepRatio <= 0.0 || (keepRatio < 1.0 && ThreadLocalRandom.current().nextDouble() > keepRatio)) {
            cir.setReturnValue(null);
        }
    }
}
