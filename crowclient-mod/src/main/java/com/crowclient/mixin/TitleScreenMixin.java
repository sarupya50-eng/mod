package com.crowclient.mixin;

import com.crowclient.CrowClientMod;
import com.crowclient.gui.screens.CrowTitleScreen;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.TitleScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Safely switches from vanilla TitleScreen to CrowTitleScreen once the loading overlay
 * has completely finished — guarantees zero race conditions or stuck loading screens.
 */
@Mixin(TitleScreen.class)
public class TitleScreenMixin {
    @Inject(method = "tick", at = @At("HEAD"))
    private void crowclient$openCustomTitleAfterLoad(CallbackInfo ci) {
        if (!CrowClientMod.useCustomTitleScreen) return;
        MinecraftClient client = MinecraftClient.getInstance();
        if (client == null || client.getOverlay() != null) return;
        if (client.currentScreen instanceof TitleScreen && !(client.currentScreen instanceof CrowTitleScreen)) {
            client.setScreen(new CrowTitleScreen());
        }
    }
}
