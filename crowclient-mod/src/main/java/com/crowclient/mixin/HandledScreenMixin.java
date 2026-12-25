package com.crowclient.mixin;

import com.crowclient.CrowClientMod;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Removes the dark background dim behind open inventory/container GUIs when transparent_inv is enabled,
 * while keeping container slot textures intact.
 */
@Mixin(Screen.class)
public abstract class HandledScreenMixin {
    @Inject(method = "renderInGameBackground", at = @At("HEAD"), cancellable = true)
    private void crowclient$clearInventoryBackdrop(DrawContext context, CallbackInfo ci) {
        if ((Object) this instanceof HandledScreen<?>
                && CrowClientMod.MODULES != null
                && CrowClientMod.MODULES.isEnabled("transparent_inv")) {
            ci.cancel();
        }
    }
}
