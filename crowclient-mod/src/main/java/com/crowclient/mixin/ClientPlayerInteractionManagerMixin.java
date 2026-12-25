package com.crowclient.mixin;

import com.crowclient.CrowClientMod;
import net.minecraft.client.network.ClientPlayerInteractionManager;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientPlayerInteractionManager.class)
public class ClientPlayerInteractionManagerMixin {
    @Inject(method = "attackEntity", at = @At("HEAD"))
    private void crowclient$trackCombat(PlayerEntity player, Entity target, CallbackInfo ci) {
        CrowClientMod.comboCount++;
        CrowClientMod.lastHitTimeMs = System.currentTimeMillis();
        CrowClientMod.lastReachBlocks = player.getEyePos().distanceTo(target.getPos());
    }
}
