package com.crowclient.mixin;

import com.crowclient.reconnect.CrowDisconnectedScreen;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.DisconnectedScreen;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.network.DisconnectionInfo;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Replaces the vanilla Disconnected / Timed Out screen with Crow Client's frosted Auto Reconnect screen.
 */
@Mixin(DisconnectedScreen.class)
public class DisconnectedScreenMixin {
    @Inject(
            method = "<init>(Lnet/minecraft/client/gui/screen/Screen;Lnet/minecraft/text/Text;Lnet/minecraft/network/DisconnectionInfo;Lnet/minecraft/text/Text;)V",
            at = @At("RETURN")
    )
    private void crowclient$openCustomDisconnect(Screen parent, Text title, DisconnectionInfo info, Text buttonLabel, CallbackInfo ci) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client == null) return;
        client.execute(() -> {
            if (client.currentScreen instanceof DisconnectedScreen && !(client.currentScreen instanceof CrowDisconnectedScreen)) {
                client.setScreen(new CrowDisconnectedScreen(parent, title, info));
            }
        });
    }
}
