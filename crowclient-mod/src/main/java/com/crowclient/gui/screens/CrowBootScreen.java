package com.crowclient.gui.screens;

import com.crowclient.CrowClientMod;
import com.crowclient.audio.CrowVoice;
import com.crowclient.render.DrawHelper;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;

/**
 * Shared Startup Boot renderer matching Mod Preview's circular ring boot screen 1:1.
 * Used both during real game startup (SplashOverlayMixin) and when clicking "Boot" on the Title Screen.
 */
public class CrowBootScreen extends Screen {
    private final Screen parent;
    private long startMs;
    private boolean announced = false;

    public CrowBootScreen(Screen parent) {
        super(Text.literal("Crow Client Boot"));
        this.parent = parent;
        this.startMs = System.currentTimeMillis();
    }

    public static void renderBootFrame(
            DrawContext ctx, TextRenderer tr, int w, int h,
            float progress, float overlayAlpha, double timeSec, boolean showChrome
    ) {
        if (overlayAlpha <= 0.02f) return;
        int accent = CrowClientMod.accentColor;
        int accentRgb = accent & 0x00FFFFFF;
        int lightCol = CrowClientMod.getAccentLight();
        int lightRgb = lightCol & 0x00FFFFFF;
        int bgA = Math.round(overlayAlpha * 255f);

        // Animated obsidian + aurora canvas
        if (overlayAlpha > 0.96f) {
            DrawHelper.drawAnimatedBackdrop(ctx, w, h, accent, timeSec);
        } else {
            ctx.fillGradient(0, 0, w, h, (bgA << 24) | 0x060911, (bgA << 24) | 0x03050A);
            DrawHelper.fillRadialGlow(ctx, w * 0.5f, h * 0.44f, Math.max(w, h) * 0.42f,
                    (Math.round(overlayAlpha * 46f) << 24) | accentRgb);
        }

        int txtWhite = (bgA << 24) | 0xFFFFFF;
        int txtAccent = (bgA << 24) | lightRgb;
        int txtMuted = (Math.round(overlayAlpha * 200f) << 24) | 0x9EB0CC;
        int txtDim = (Math.round(overlayAlpha * 170f) << 24) | 0x64748B;

        // Top-left & bottom chrome matching Mod Preview Startup Boot screen
        if (showChrome) {
            ctx.drawText(tr, "BOOT · FABRIC 1.21.4", 16, 14, txtMuted, false);
            String foot = "v1.2.0 · OpenGL Smooth Engine · Zero Mod-Card Images";
            ctx.drawCenteredTextWithShadow(tr, foot, w / 2, h - 18, txtDim);
        }

        int cx = w / 2;
        int cy = h / 2 - 22;

        // Circular glowing progress ring around the floating Crow emblem
        float ringR = Math.min(44f, Math.max(30f, h * 0.115f));
        float logoSize = ringR * 1.12f;
        float bob = (float) Math.sin(timeSec * 2.1) * 1.8f;

        DrawHelper.drawCircleRing(ctx, cx, cy, ringR, 2.2f, (Math.round(overlayAlpha * 30f) << 24) | 0xFFFFFF);
        if (progress > 0.01f) {
            drawArcSegments(ctx, cx, cy, ringR, 2.5f, progress, txtAccent);
        }
        DrawHelper.drawCrowEmblem(ctx, cx, cy + bob, logoSize, (bgA << 24) | accentRgb);

        // Title lockup
        int wordY = cy + Math.round(ringR) + 14;
        String partA = "CROW ";
        String partB = "CLIENT";
        int totalW = tr.getWidth(partA + partB);
        ctx.drawText(tr, partA, cx - totalW / 2, wordY, txtWhite, false);
        ctx.drawText(tr, partB, cx - totalW / 2 + tr.getWidth(partA), wordY, txtAccent, false);

        // Subtitle module count
        int modCount = CrowClientMod.MODULES != null ? CrowClientMod.MODULES.getAll().size() : 0;
        String sub = modCount + " MODULES · FABRIC 1.21.4";
        ctx.drawCenteredTextWithShadow(tr, sub, cx, wordY + 12, txtMuted);

        // Silky smooth rounded pill progress bar with glowing tip
        int barW = Math.min(248, Math.max(132, w / 2));
        float barH = 4.5f;
        int barX = cx - barW / 2;
        int barY = Math.min(h - 46, wordY + 29);
        DrawHelper.fillRoundedF(ctx, barX, barY, barW, barH, 2.25f,
                (Math.round(overlayAlpha * 42f) << 24) | 0xFFFFFF,
                (Math.round(overlayAlpha * 30f) << 24) | 0xFFFFFF);
        if (progress > 0.01f) {
            float fillW = Math.max(5f, barW * Math.min(1f, progress));
            DrawHelper.fillRoundedF(ctx, barX, barY, fillW, barH, 2.25f, txtAccent, (bgA << 24) | accentRgb);
            DrawHelper.fillRadialGlow(ctx, barX + fillW, barY + barH * 0.5f, 11f,
                    (Math.round(overlayAlpha * 95f) << 24) | lightRgb);
        }

        int pct = Math.min(100, Math.max(0, Math.round(progress * 100f)));
        String stage;
        if (pct < 25) stage = "Loading core UI engine...";
        else if (pct < 55) stage = "Initializing Voice & SFX Engine...";
        else if (pct < 88) stage = "Registering " + modCount + " modules...";
        else stage = "System ready.";

        String pctTxt = pct + "%";
        ctx.drawText(tr, stage, barX, barY + 10, txtMuted, false);
        ctx.drawText(tr, pctTxt, barX + barW - tr.getWidth(pctTxt), barY + 10, txtAccent, false);
    }

    private static void drawArcSegments(DrawContext ctx, float cx, float cy, float r, float thickness, float progress, int color) {
        int totalSegs = 40;
        int drawSegs = Math.max(1, Math.min(totalSegs, Math.round(totalSegs * progress)));
        double startA = -Math.PI * 0.5;
        double step = (Math.PI * 2.0) / totalSegs;
        for (int i = 0; i < drawSegs; i++) {
            double a0 = startA + i * step;
            double a1 = a0 + step;
            DrawHelper.drawLine(ctx,
                    cx + (float) Math.cos(a0) * r, cy + (float) Math.sin(a0) * r,
                    cx + (float) Math.cos(a1) * r, cy + (float) Math.sin(a1) * r,
                    thickness, color);
        }
    }

    @Override
    public void renderBackground(DrawContext ctx, int mouseX, int mouseY, float delta) {}

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        if (!announced) {
            announced = true;
            CrowVoice.speak("Crow Client initializing");
        }
        long elapsed = System.currentTimeMillis() - startMs;
        float progress = Math.min(1f, elapsed / 1700f);
        double timeSec = System.nanoTime() / 1_000_000_000.0;
        renderBootFrame(ctx, textRenderer, width, height, progress, 1f, timeSec, true);

        // Top-right Replay & Skip buttons
        int rW = 54, sW = 46, h = 18;
        int sx = width - sW - 14;
        int rx = sx - rW - 6;
        boolean rHov = mouseX >= rx && mouseX <= rx + rW && mouseY >= 10 && mouseY <= 10 + h;
        boolean sHov = mouseX >= sx && mouseX <= sx + sW && mouseY >= 10 && mouseY <= 10 + h;
        DrawHelper.drawGlassCard(ctx, rx, 10, rW, h, 6, rHov ? 0x3AFFFFFF : 0x1EFFFFFF, 0x38FFFFFF);
        ctx.drawCenteredTextWithShadow(textRenderer, "Replay", rx + rW / 2, 15, 0xFFE2E8F0);
        DrawHelper.drawGlassCard(ctx, sx, 10, sW, h, 6, sHov ? CrowClientMod.accentWithAlpha(220) : 0x1EFFFFFF, 0x38FFFFFF);
        ctx.drawCenteredTextWithShadow(textRenderer, "Skip", sx + sW / 2, 15, 0xFFFFFFFF);

        if (elapsed >= 2050L) {
            close();
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0) {
            int rW = 54, sW = 46, h = 18;
            int sx = width - sW - 14;
            int rx = sx - rW - 6;
            if (mouseX >= rx && mouseX <= rx + rW && mouseY >= 10 && mouseY <= 10 + h) {
                startMs = System.currentTimeMillis();
                announced = false;
                CrowClientMod.playUiClick(1.06f);
                return true;
            }
            if (mouseX >= sx && mouseX <= sx + sW && mouseY >= 10 && mouseY <= 10 + h) {
                close();
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public void close() {
        if (client != null) client.setScreen(parent);
        else super.close();
    }
}
