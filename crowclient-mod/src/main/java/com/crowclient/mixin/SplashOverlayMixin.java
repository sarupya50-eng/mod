package com.crowclient.mixin;

import com.crowclient.CrowClientMod;
import com.crowclient.render.DrawHelper;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.SplashOverlay;
import net.minecraft.util.Util;
import net.minecraft.util.math.MathHelper;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Lightweight, zero-texture, zero-glitch Crow Client startup loading screen:
 * - Zero image/video texture reads while resources are reloading (eliminates flicker & lag).
 * - Frame-rate independent smooth progress interpolation.
 * - Pure OpenGL animated obsidian backdrop + razor-sharp vector Crow emblem + smooth pill progress bar.
 */
@Mixin(SplashOverlay.class)
public abstract class SplashOverlayMixin {
    @Shadow @Final private MinecraftClient client;
    @Shadow private float progress;
    @Shadow private long reloadCompleteTime;
    @Shadow private long reloadStartTime;
    @Shadow @Final private boolean reloading;

    @Unique
    private float crowclient$visualProgress = 0.0f;

    @Unique
    private long crowclient$lastFrameNs = 0L;

    @Inject(method = "render(Lnet/minecraft/client/gui/DrawContext;IIF)V", at = @At("TAIL"))
    private void crowclient$renderCustomSplash(DrawContext ctx, int mouseX, int mouseY, float delta, CallbackInfo ci) {
        if (!CrowClientMod.useCustomTitleScreen || client == null) return;

        long nowMs = Util.getMeasuringTimeMs();
        // Safety bailout: never trap the user on a loading screen
        if (this.reloadCompleteTime > -1L && (nowMs - this.reloadCompleteTime) >= 650L) return;
        if (!this.reloading && this.reloadCompleteTime == -1L) return;
        if (this.reloadStartTime > -1L && this.reloadCompleteTime == -1L && (nowMs - this.reloadStartTime) > 18000L) return;

        float fadeOut = this.reloadCompleteTime > -1L
                ? MathHelper.clamp((float) (nowMs - this.reloadCompleteTime) / 650.0f, 0.0f, 1.0f)
                : 0.0f;
        float overlayAlpha = MathHelper.clamp(1.0f - fadeOut, 0.0f, 1.0f);
        if (overlayAlpha <= 0.02f) return;

        int w = ctx.getScaledWindowWidth();
        int h = ctx.getScaledWindowHeight();

        // Frame-rate independent delta for silky smooth progress easing
        long nowNs = System.nanoTime();
        double dt = crowclient$lastFrameNs == 0L ? 0.016 : Math.min(0.1, (nowNs - crowclient$lastFrameNs) / 1_000_000_000.0);
        crowclient$lastFrameNs = nowNs;
        float target = this.reloadCompleteTime > -1L ? 1.0f : MathHelper.clamp(this.progress, 0.0f, 1.0f);
        float ease = (float) (1.0 - Math.exp(-10.0 * dt));
        crowclient$visualProgress += (target - crowclient$visualProgress) * ease;
        if (Math.abs(target - crowclient$visualProgress) < 0.004f) crowclient$visualProgress = target;

        double timeSec = nowNs / 1_000_000_000.0;
        int accent = CrowClientMod.accentColor;
        int accentRgb = accent & 0x00FFFFFF;
        int bgA = Math.round(overlayAlpha * 255f);

        // Zero-texture animated obsidian + aurora canvas (never glitches or lags during resource reload!)
        if (overlayAlpha > 0.96f) {
            DrawHelper.drawAnimatedBackdrop(ctx, w, h, accent, timeSec);
        } else {
            ctx.fillGradient(0, 0, w, h, (bgA << 24) | 0x060911, (bgA << 24) | 0x03050A);
            DrawHelper.fillRadialGlow(ctx, w * 0.5f, h * 0.44f, Math.max(w, h) * 0.42f, (Math.round(overlayAlpha * 46f) << 24) | accentRgb);
        }

        int cx = w / 2;
        int cy = h / 2 - 18;

        // Razor-sharp pure vector Crow emblem (no blurry PNG!)
        float logoSize = Math.min(64f, Math.max(40f, h * 0.16f));
        int emblemAccent = (bgA << 24) | accentRgb;
        DrawHelper.drawCrowEmblem(ctx, cx, cy, logoSize, emblemAccent);

        // Crisp title lockup
        int wordY = cy + Math.round(logoSize * 0.5f) + 14;
        String partA = "CROW ";
        String partB = "CLIENT";
        int totalW = client.textRenderer.getWidth(partA + partB);
        int txtWhite = (bgA << 24) | 0xFFFFFF;
        int txtAccent = (bgA << 24) | (CrowClientMod.getAccentLight() & 0x00FFFFFF);
        int txtMuted = (Math.round(overlayAlpha * 200f) << 24) | 0x9EB0CC;
        ctx.drawText(client.textRenderer, partA, cx - totalW / 2, wordY, txtWhite, false);
        ctx.drawText(client.textRenderer, partB, cx - totalW / 2 + client.textRenderer.getWidth(partA), wordY, txtAccent, false);

        // Silky smooth rounded pill progress bar with subtle glowing tip
        int barW = Math.min(230, Math.max(128, w / 2));
        float barH = 4.5f;
        int barX = cx - barW / 2;
        int barY = Math.min(h - 40, wordY + 20);
        DrawHelper.fillRoundedF(ctx, barX, barY, barW, barH, 2.25f,
                (Math.round(overlayAlpha * 42f) << 24) | 0xFFFFFF,
                (Math.round(overlayAlpha * 30f) << 24) | 0xFFFFFF);
        if (crowclient$visualProgress > 0.01f) {
            float fillW = Math.max(5f, barW * crowclient$visualProgress);
            int fillCol = (bgA << 24) | accentRgb;
            int lightCol = (bgA << 24) | (CrowClientMod.getAccentLight() & 0x00FFFFFF);
            DrawHelper.fillRoundedF(ctx, barX, barY, fillW, barH, 2.25f, lightCol, fillCol);
            DrawHelper.fillRadialGlow(ctx, barX + fillW, barY + barH * 0.5f, 10f,
                    (Math.round(overlayAlpha * 90f) << 24) | (CrowClientMod.getAccentLight() & 0x00FFFFFF));
        }

        int pct = Math.round(crowclient$visualProgress * 100f);
        String pctTxt = pct + "%";
        ctx.drawText(client.textRenderer, "Loading Crow Client...", barX, barY + 10, txtMuted, false);
        ctx.drawText(client.textRenderer, pctTxt, barX + barW - client.textRenderer.getWidth(pctTxt), barY + 10, txtAccent, false);
    }
}
