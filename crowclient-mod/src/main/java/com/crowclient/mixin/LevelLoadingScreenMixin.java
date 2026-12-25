package com.crowclient.mixin;

import com.crowclient.CrowClientMod;
import com.crowclient.render.DrawHelper;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.world.LevelLoadingScreen;
import net.minecraft.server.WorldGenerationProgressTracker;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.chunk.ChunkStatus;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Replaces the vanilla square-pixel world loading screen with a sleek frosted Crow Client
 * loading card, smooth animated aurora backdrop, vector Crow emblem, rounded dot chunk map,
 * and silky anti-aliased progress bar.
 */
@Mixin(LevelLoadingScreen.class)
public abstract class LevelLoadingScreenMixin {
    @Shadow @Final private WorldGenerationProgressTracker progressProvider;

    @Unique
    private float crowclient$smoothPct = 0f;

    @Unique
    private long crowclient$lastNs = 0L;

    @Inject(method = "render", at = @At("HEAD"), cancellable = true)
    private void crowclient$renderSmoothWorldLoad(DrawContext ctx, int mouseX, int mouseY, float delta, CallbackInfo ci) {
        if (!CrowClientMod.useCustomTitleScreen) return;
        MinecraftClient client = MinecraftClient.getInstance();
        if (client == null) return;

        int w = ctx.getScaledWindowWidth();
        int h = ctx.getScaledWindowHeight();
        long nowNs = System.nanoTime();
        double dt = crowclient$lastNs == 0L ? 0.016 : Math.min(0.1, (nowNs - crowclient$lastNs) / 1_000_000_000.0);
        crowclient$lastNs = nowNs;
        double timeSec = nowNs / 1_000_000_000.0;

        int rawPct = this.progressProvider != null
                ? MathHelper.clamp(this.progressProvider.getProgressPercentage(), 0, 100)
                : 0;
        float target = rawPct / 100.0f;
        float ease = (float) (1.0 - Math.exp(-8.5 * dt));
        crowclient$smoothPct += (target - crowclient$smoothPct) * ease;
        if (Math.abs(target - crowclient$smoothPct) < 0.002f) crowclient$smoothPct = target;

        int accent = CrowClientMod.accentColor;
        int accentLight = CrowClientMod.getAccentLight();

        // 1. Silky zero-texture animated aurora backdrop
        DrawHelper.drawAnimatedBackdrop(ctx, w, h, accent, timeSec);

        // 2. Centered frosted glass card
        int cardW = Math.min(340, w - 32);
        int cardH = Math.min(226, h - 28);
        int cardX = (w - cardW) / 2;
        int cardY = (h - cardH) / 2;
        DrawHelper.drawGlassCard(ctx, cardX, cardY, cardW, cardH, 16, CrowClientMod.panelBg(0x090E18), 0x52FFFFFF);

        int cx = w / 2;

        // 3. Smooth floating vector Crow emblem
        float floatY = (float) Math.sin(timeSec * 1.8) * 1.8f;
        DrawHelper.drawCrowEmblem(ctx, cx, cardY + 34 + floatY, 34f, accent);

        // 4. Rounded smooth chunk-generation dot radar (ONE batched OpenGL draw call — zero stutter!)
        if (this.progressProvider != null) {
            int size = this.progressProvider.getSize();
            if (size > 0 && size <= 64) {
                float mapArea = Math.min(84f, cardH - 134f);
                float mapCY = cardY + 62f + mapArea * 0.5f;
                float step = mapArea / size;
                float dotR = Math.max(1.2f, Math.min(3.0f, step * 0.42f));
                DrawHelper.fillCircle(ctx, cx, mapCY, mapArea * 0.56f, 0x48050810);
                DrawHelper.drawCircleRing(ctx, cx, mapCY, mapArea * 0.56f, 1.0f, 0x26FFFFFF);

                int stride = size > 24 ? 2 : 1;
                int maxDots = ((size / stride) + 1) * ((size / stride) + 1);
                float[] xs = new float[maxDots];
                float[] ys = new float[maxDots];
                float[] rs = new float[maxDots];
                int[] cols = new int[maxDots];
                int count = 0;

                for (int gz = 0; gz < size; gz += stride) {
                    for (int gx = 0; gx < size; gx += stride) {
                        float dx = (gx + 0.5f - size * 0.5f) * step;
                        float dz = (gz + 0.5f - size * 0.5f) * step;
                        if (Math.hypot(dx, dz) > mapArea * 0.50f) continue;

                        ChunkStatus st = this.progressProvider.getChunkStatus(gx, gz);
                        int dotCol;
                        if (st == null) {
                            dotCol = 0x22FFFFFF;
                        } else if (st == ChunkStatus.FULL) {
                            dotCol = accentLight;
                        } else if (st == ChunkStatus.FEATURES || st == ChunkStatus.LIGHT) {
                            dotCol = CrowClientMod.accentWithAlpha(185);
                        } else if (st == ChunkStatus.STRUCTURE_STARTS || st == ChunkStatus.STRUCTURE_REFERENCES) {
                            dotCol = 0x887C9BFF;
                        } else {
                            dotCol = 0x558FA3BF;
                        }
                        if (count < maxDots) {
                            xs[count] = cx + dx;
                            ys[count] = mapCY + dz;
                            rs[count] = dotR;
                            cols[count] = dotCol;
                            count++;
                        }
                    }
                }
                DrawHelper.fillCirclesBatch(ctx, xs, ys, rs, cols, count, 8);
            }
        }

        // 5. Title + live percentage + smooth rounded pill progress bar
        String heading = rawPct >= 95 ? "Entering World..." : (rawPct < 15 ? "Creating World..." : "Loading Terrain...");
        ctx.drawCenteredTextWithShadow(client.textRenderer, heading, cx, cardY + cardH - 58, 0xFFFFFFFF);
        String sub = "Preparing chunks smoothly";
        ctx.drawCenteredTextWithShadow(client.textRenderer, sub, cx, cardY + cardH - 46, 0xFF9EB0CC);

        int barW = cardW - 44;
        float barH = 5.5f;
        int barX = cardX + 22;
        int barY = cardY + cardH - 28;
        DrawHelper.fillRoundedF(ctx, barX, barY, barW, barH, 2.75f, 0x2AFFFFFF, 0x1EFFFFFF);
        if (crowclient$smoothPct > 0.008f) {
            float fillW = Math.max(6f, barW * crowclient$smoothPct);
            DrawHelper.fillRoundedF(ctx, barX, barY, fillW, barH, 2.75f, accentLight, accent);
            DrawHelper.fillRadialGlow(ctx, barX + fillW, barY + barH * 0.5f, 9f, (0x66 << 24) | (accentLight & 0x00FFFFFF));
        }

        String pctLabel = rawPct + "%";
        ctx.drawText(client.textRenderer, pctLabel, barX + barW - client.textRenderer.getWidth(pctLabel), barY - 12, accentLight, true);

        ci.cancel();
    }
}
