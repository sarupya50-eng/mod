package com.crowclient.gui.components;

import com.crowclient.CrowClientMod;
import com.crowclient.render.DrawHelper;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;

/**
 * Reusable frosted-glass UI components shared across Crow Client screens.
 */
public final class UiComponents {
    private UiComponents() {}

    public static void drawToggleSwitch(DrawContext ctx, int x, int y, int w, int h, boolean on) {
        int bg = on ? CrowClientMod.accentColor : 0xFF232C3F;
        DrawHelper.fillRoundedF(ctx, x, y, w, h, h * 0.5f, bg, bg);
        DrawHelper.drawRoundedBorderF(ctx, x, y, w, h, h * 0.5f, 0.8f, on ? CrowClientMod.getAccentLight() : 0x33FFFFFF);
        float knobR = Math.max(2f, (h - 4f) * 0.5f);
        float knobCX = on ? (x + w - knobR - 2f) : (x + knobR + 2f);
        float knobCY = y + h * 0.5f;
        DrawHelper.fillCircle(ctx, knobCX, knobCY, knobR, 0xFFFFFFFF);
    }

    public static void drawPillButton(DrawContext ctx, TextRenderer tr, int x, int y, int w, int h, String label, int bg, int border, int textColor) {
        DrawHelper.drawGlassCard(ctx, x, y, w, h, Math.min(6, h / 2), bg, border);
        ctx.drawCenteredTextWithShadow(tr, label, x + w / 2, y + (h - 7) / 2, textColor);
    }

    public static void drawOptionToggle(DrawContext ctx, TextRenderer tr, int x, int y, int w, int h, String label, boolean on, int mx, int my) {
        boolean hov = inRect(mx, my, x, y, w, h);
        DrawHelper.drawGlassCard(ctx, x, y, w, h, 7, hov ? 0xD0161C28 : 0xC010141E, 0x24FFFFFF);
        ctx.drawText(tr, trim(tr, label, w - 58), x + 10, y + (h - 8) / 2 + 1, 0xFFFFFFFF, true);
        DrawHelper.fillRounded(ctx, x + w - 48, y + (h - 15) / 2, 38, 15, 5, on ? 0xFF1B9E63 : 0xFF333C4F);
        ctx.drawCenteredTextWithShadow(tr, on ? "ON" : "OFF", x + w - 29, y + (h - 7) / 2, 0xFFFFFFFF);
    }

    public static void drawStepperRow(DrawContext ctx, TextRenderer tr, int x, int y, int w, int h, String label, String value) {
        DrawHelper.drawGlassCard(ctx, x, y, w, h, 7, 0xC010141E, 0x24FFFFFF);
        ctx.drawText(tr, trim(tr, label + ": " + value, w - 58), x + 10, y + (h - 8) / 2 + 1, 0xFFFFFFFF, true);
        DrawHelper.fillRounded(ctx, x + w - 48, y + (h - 15) / 2, 20, 15, 4, 0xFF1D2434);
        ctx.drawCenteredTextWithShadow(tr, "-", x + w - 38, y + (h - 7) / 2, 0xFFFFFFFF);
        DrawHelper.fillRounded(ctx, x + w - 24, y + (h - 15) / 2, 20, 15, 4, CrowClientMod.accentColor);
        ctx.drawCenteredTextWithShadow(tr, "+", x + w - 14, y + (h - 7) / 2, 0xFFFFFFFF);
    }

    public static boolean inRect(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx <= x + w && my >= y && my <= y + h;
    }

    public static String trim(TextRenderer tr, String text, int maxW) {
        if (text == null) return "";
        if (maxW <= 12 || tr.getWidth(text) <= maxW) return text;
        String s = text;
        while (s.length() > 1 && tr.getWidth(s + "..") > maxW) {
            s = s.substring(0, s.length() - 1);
        }
        return s + "..";
    }
}
