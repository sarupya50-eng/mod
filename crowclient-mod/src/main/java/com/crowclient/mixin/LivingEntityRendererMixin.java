package com.crowclient.mixin;

import com.crowclient.CrowClientMod;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.entity.LivingEntityRenderer;
import net.minecraft.client.render.entity.model.EntityModel;
import net.minecraft.client.render.entity.state.LivingEntityRenderState;
import net.minecraft.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Implements own_nametag (shows player's own label in third-person) and hit_color (custom hurt flash tint) for 1.21.4.
 */
@Mixin(LivingEntityRenderer.class)
public abstract class LivingEntityRendererMixin<T extends LivingEntity, S extends LivingEntityRenderState, M extends EntityModel<? super S>> {
    @Inject(method = "hasLabel(Lnet/minecraft/entity/LivingEntity;D)Z", at = @At("HEAD"), cancellable = true)
    private void crowclient$showOwnNametag(T entity, double squaredDistance, CallbackInfoReturnable<Boolean> cir) {
        if (CrowClientMod.MODULES == null || !CrowClientMod.MODULES.isEnabled("own_nametag")) return;
        MinecraftClient client = MinecraftClient.getInstance();
        if (client != null && entity == client.player && !client.options.getPerspective().isFirstPerson() && !client.options.hudHidden) {
            cir.setReturnValue(true);
        }
    }

    @Inject(method = "getMixColor", at = @At("RETURN"), cancellable = true)
    private void crowclient$customHitColor(S state, CallbackInfoReturnable<Integer> cir) {
        if (CrowClientMod.MODULES == null || !CrowClientMod.MODULES.isEnabled("hit_color")) return;
        if (state != null && state.hurt) {
            var mod = CrowClientMod.MODULES.get("hit_color");
            if (mod != null && mod.getSetting("tint") != null) {
                cir.setReturnValue(mod.getSetting("tint").getColor());
            }
        }
    }
}
