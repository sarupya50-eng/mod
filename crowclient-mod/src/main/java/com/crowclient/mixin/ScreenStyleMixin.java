package com.crowclient.mixin;

import com.crowclient.CrowClientMod;
import com.crowclient.render.DrawHelper;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.multiplayer.MultiplayerScreen;
import net.minecraft.client.gui.screen.world.CreateWorldScreen;
import net.minecraft.client.gui.screen.world.SelectWorldScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Replaces vanilla flat/dirt backgrounds on Singleplayer (Select World), Create World,
 * and Multiplayer screens with Crow Client's silky animated obsidian backdrop + frosted glass shell.
 */
@Mixin(Screen.class)
public abstract class ScreenStyleMixin {
    @Inject(method = "renderBackground", at = @At("HEAD"), cancellable = true)
    private void crowclient$styleWorldAndServerScreens(DrawContext ctx, int mouseX, int mouseY, float delta, CallbackInfo ci) {
        if (!CrowClientMod.useCustomTitleScreen) return;
        Object self = this;
        boolean isSelect = self instanceof SelectWorldScreen;
        boolean isCreate = self instanceof CreateWorldScreen;
        boolean isMulti = self instanceof MultiplayerScreen;
        if (!isSelect && !isCreate && !isMulti) return;

        int w = ctx.getScaledWindowWidth();
        int h = ctx.getScaledWindowHeight();
        double timeSec = System.nanoTime() / 1_000_000_000.0;

        // Silky animated obsidian aurora backdrop
        DrawHelper.drawAnimatedBackdrop(ctx, w, h, CrowClientMod.accentColor, timeSec);

        // Sleek frosted rounded glass content shell framing the vanilla list & controls
        int shellPadX = Math.max(12, Math.min(28, w / 28));
        int shellTop = 28;
        int shellBot = h - 62;
        if (shellBot > shellTop + 40) {
            DrawHelper.drawGlassCard(ctx, shellPadX, shellTop, w - shellPadX * 2, shellBot - shellTop,
                    14, 0x7A090E18, 0x30FFFFFF);
        }

        // Subtle crisp symbol badge in top-left header
        int bx = shellPadX + 10;
        int by = 14;
        DrawHelper.fillCircle(ctx, bx, by, 8.5f, CrowClientMod.accentWithAlpha(205));
        DrawHelper.drawCircleRing(ctx, bx, by, 8.5f, 0.9f, CrowClientMod.getAccentLight());
        if (isSelect) {
            DrawHelper.drawIconCube(ctx, bx, by, 0xFFFFFFFF);
        } else if (isCreate) {
            DrawHelper.drawIconSparkle(ctx, bx, by, 0xFFFFFFFF);
        } else {
            DrawHelper.drawIconGlobe(ctx, bx, by, 0xFFFFFFFF);
        }

        ci.cancel();
    }
}
