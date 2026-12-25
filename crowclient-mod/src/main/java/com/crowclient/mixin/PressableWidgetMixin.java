package com.crowclient.mixin;

import com.crowclient.CrowClientMod;
import com.crowclient.render.DrawHelper;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.DisconnectedScreen;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.multiplayer.MultiplayerScreen;
import net.minecraft.client.gui.screen.world.CreateWorldScreen;
import net.minecraft.client.gui.screen.world.SelectWorldScreen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.PressableWidget;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Locale;

/**
 * Replaces blocky gray Minecraft buttons on Singleplayer, Create World, Multiplayer, and
 * Disconnected screens with smooth anti-aliased frosted rounded glass pills.
 */
@Mixin(PressableWidget.class)
public abstract class PressableWidgetMixin {
    @Inject(method = "renderWidget", at = @At("HEAD"), cancellable = true)
    private void crowclient$renderSmoothButton(DrawContext ctx, int mouseX, int mouseY, float delta, CallbackInfo ci) {
        if (!CrowClientMod.useCustomTitleScreen) return;
        if (!((Object) this instanceof ButtonWidget btn)) return;
        MinecraftClient client = MinecraftClient.getInstance();
        if (client == null) return;
        Screen cur = client.currentScreen;
        if (!(cur instanceof SelectWorldScreen)
                && !(cur instanceof CreateWorldScreen)
                && !(cur instanceof MultiplayerScreen)
                && !(cur instanceof DisconnectedScreen)) {
            return;
        }

        int x = btn.getX();
        int y = btn.getY();
        int w = btn.getWidth();
        int h = btn.getHeight();
        boolean active = btn.active;
        boolean hovered = active && btn.isHovered();
        String label = btn.getMessage().getString();
        String low = label.toLowerCase(Locale.ROOT);
        boolean primary = active && (low.contains("create new")
                || low.contains("play selected")
                || low.equals("join server")
                || low.equals("done")
                || low.contains("reconnect"));

        int fill;
        int border;
        int textCol;
        if (!active) {
            fill = 0x52080C15;
            border = 0x1AFFFFFF;
            textCol = 0xFF6B778D;
        } else if (primary) {
            fill = hovered ? CrowClientMod.accentWithAlpha(242) : CrowClientMod.accentWithAlpha(206);
            border = hovered ? 0xEEFFFFFF : CrowClientMod.getAccentLight();
            textCol = 0xFFFFFFFF;
        } else {
            fill = hovered ? 0xC8162236 : 0x9C0A101C;
            border = hovered ? CrowClientMod.getAccentLight() : 0x38FFFFFF;
            textCol = hovered ? 0xFFFFFFFF : 0xFFE2E8F0;
        }

        int r = Math.min(8, Math.max(4, h / 3));
        DrawHelper.drawGlassCard(ctx, x, y, w, h, r, fill, border);
        String trimmed = client.textRenderer.trimToWidth(label, Math.max(12, w - 12));
        ctx.drawCenteredTextWithShadow(client.textRenderer, trimmed, x + w / 2, y + (h - 8) / 2, textCol);
        ci.cancel();
    }
}
