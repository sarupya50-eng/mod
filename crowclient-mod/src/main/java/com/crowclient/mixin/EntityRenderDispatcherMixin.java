package com.crowclient.mixin;

import com.crowclient.CrowClientMod;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.EntityRenderDispatcher;
import net.minecraft.client.render.entity.state.EntityRenderState;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.world.WorldView;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Hides entity ground shadows when entity_shadow is enabled (toggle shadows off for clean visuals / FPS).
 */
@Mixin(EntityRenderDispatcher.class)
public class EntityRenderDispatcherMixin {
    @Inject(method = "renderShadow", at = @At("HEAD"), cancellable = true)
    private static void crowclient$hideEntityShadow(
            MatrixStack matrices,
            VertexConsumerProvider vertexConsumers,
            EntityRenderState renderState,
            float opacity,
            float tickDelta,
            WorldView world,
            float radius,
            CallbackInfo ci
    ) {
        if (CrowClientMod.MODULES != null && CrowClientMod.MODULES.isEnabled("entity_shadow")) {
            ci.cancel();
        }
    }
}
