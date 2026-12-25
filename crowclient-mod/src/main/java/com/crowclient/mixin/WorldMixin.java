package com.crowclient.mixin;

import com.crowclient.CrowClientMod;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Client-side only sky time and weather visual overrides (never modifies server state).
 */
@Mixin(World.class)
public abstract class WorldMixin {
    @Shadow
    @Final
    public boolean isClient;

    @Inject(method = "getTimeOfDay", at = @At("HEAD"), cancellable = true)
    private void crowclient$overrideClientTime(CallbackInfoReturnable<Long> cir) {
        if (!this.isClient || CrowClientMod.MODULES == null || !CrowClientMod.MODULES.isEnabled("time_changer")) return;
        var mod = CrowClientMod.MODULES.get("time_changer");
        long t = (mod != null && mod.getSetting("time") != null)
                ? Math.round(mod.getSetting("time").getNumber())
                : 6000L;
        cir.setReturnValue(Math.max(0L, Math.min(24000L, t)));
    }

    @Inject(method = "getRainGradient", at = @At("HEAD"), cancellable = true)
    private void crowclient$overrideRainGradient(float delta, CallbackInfoReturnable<Float> cir) {
        if (!this.isClient || CrowClientMod.MODULES == null || !CrowClientMod.MODULES.isEnabled("weather_changer")) return;
        var mod = CrowClientMod.MODULES.get("weather_changer");
        int mode = (mod != null && mod.getSetting("mode") != null)
                ? (int) Math.round(mod.getSetting("mode").getNumber())
                : 0;
        cir.setReturnValue(mode >= 1 ? 1.0f : 0.0f);
    }

    @Inject(method = "getThunderGradient", at = @At("HEAD"), cancellable = true)
    private void crowclient$overrideThunderGradient(float delta, CallbackInfoReturnable<Float> cir) {
        if (!this.isClient || CrowClientMod.MODULES == null || !CrowClientMod.MODULES.isEnabled("weather_changer")) return;
        var mod = CrowClientMod.MODULES.get("weather_changer");
        int mode = (mod != null && mod.getSetting("mode") != null)
                ? (int) Math.round(mod.getSetting("mode").getNumber())
                : 0;
        cir.setReturnValue(mode >= 2 ? 1.0f : 0.0f);
    }
}
