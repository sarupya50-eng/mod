package com.crowclient.mixin;

import com.crowclient.CrowClientMod;
import com.crowclient.gui.screens.CrowBootScreen;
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
 * Replaces the vanilla splash screen with Crow Client's circular-ring Startup Boot screen
 * (shared 1:1 with CrowBootScreen so Startup and Boot replay look identical).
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

        long nowNs = System.nanoTime();
        double dt = crowclient$lastFrameNs == 0L ? 0.016 : Math.min(0.1, (nowNs - crowclient$lastFrameNs) / 1_000_000_000.0);
        crowclient$lastFrameNs = nowNs;
        float target = this.reloadCompleteTime > -1L ? 1.0f : MathHelper.clamp(this.progress, 0.0f, 1.0f);
        float ease = (float) (1.0 - Math.exp(-10.0 * dt));
        crowclient$visualProgress += (target - crowclient$visualProgress) * ease;
        if (Math.abs(target - crowclient$visualProgress) < 0.004f) crowclient$visualProgress = target;

        double timeSec = nowNs / 1_000_000_000.0;
        CrowBootScreen.renderBootFrame(ctx, client.textRenderer, w, h, crowclient$visualProgress, overlayAlpha, timeSec, true);
    }
}
