package com.crowclient.mixin;

import com.crowclient.CrowClientMod;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.hud.ChatHud;
import net.minecraft.client.gui.hud.ChatHudLine;
import net.minecraft.client.gui.screen.ChatScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;

/**
 * Copies the clicked chat line to the clipboard on right-click when chat_copy is enabled.
 */
@Mixin(ChatScreen.class)
public class ChatScreenMixin {
    @Inject(method = "mouseClicked", at = @At("HEAD"), cancellable = true)
    private void crowclient$copyClickedChatLine(double mouseX, double mouseY, int button, CallbackInfoReturnable<Boolean> cir) {
        if (button != 1 || CrowClientMod.MODULES == null || !CrowClientMod.MODULES.isEnabled("chat_copy")) {
            return;
        }
        MinecraftClient client = MinecraftClient.getInstance();
        if (client == null || client.inGameHud == null) return;
        ChatHud chatHud = client.inGameHud.getChatHud();
        ChatHudAccessor accessor = (ChatHudAccessor) chatHud;
        double lx = accessor.crowclient$toChatLineX(mouseX);
        double ly = accessor.crowclient$toChatLineY(mouseY);
        int idx = accessor.crowclient$getMessageLineIndex(lx, ly);
        List<ChatHudLine.Visible> visible = accessor.crowclient$getVisibleMessages();
        if (idx >= 0 && idx < visible.size()) {
            StringBuilder sb = new StringBuilder();
            visible.get(idx).content().accept((i, style, codePoint) -> {
                sb.appendCodePoint(codePoint);
                return true;
            });
            String text = sb.toString().trim();
            if (!text.isEmpty()) {
                client.keyboard.setClipboard(text);
                CrowClientMod.pushToast("Chat Copied", text.length() > 36 ? text.substring(0, 36) + "…" : text, CrowClientMod.getAccentLight());
                cir.setReturnValue(true);
            }
        }
    }
}
