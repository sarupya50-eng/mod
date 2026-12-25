package com.crowclient.render;

import com.crowclient.account.AccountManager;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.gl.ShaderProgramKeys;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.render.BufferRenderer;
import net.minecraft.client.render.BuiltBuffer;
import net.minecraft.client.render.Tessellator;
import net.minecraft.client.render.VertexFormat;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.util.math.RotationAxis;
import org.joml.Matrix4f;

/**
 * Hardware-accelerated anti-aliased 2D vector renderer for Crow Client Mod (Minecraft 1.21.4).
 * Uses OpenGL position+color geometry with soft feathered edges so every pill, card, circle,
 * ring, line, and symbol looks silky smooth — zero blocky Minecraft stair-steps.
 */
public final class DrawHelper {
    private static final int CORNER_SEGS = 6;
    private static final int CIRCLE_SEGS = 20;
    private static final float AA_FEATHER = 0.85f;

    private DrawHelper() {}

    // ---- Low-level OpenGL smooth vector primitives ----

    private static void beginSmooth(DrawContext ctx) {
        ctx.draw();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableCull();
        RenderSystem.setShader(ShaderProgramKeys.POSITION_COLOR);
    }

    private static void endSmooth() {
        RenderSystem.enableCull();
        RenderSystem.disableBlend();
    }

    private static void flush(BufferBuilder buf) {
        BuiltBuffer built = buf.endNullable();
        if (built != null) {
            BufferRenderer.drawWithGlobalProgram(built);
        }
    }

    private static int aOf(int argb) { return (argb >>> 24) & 0xFF; }
    private static int rOf(int argb) { return (argb >>> 16) & 0xFF; }
    private static int gOf(int argb) { return (argb >>> 8) & 0xFF; }
    private static int bOf(int argb) { return argb & 0xFF; }

    private static void tri(BufferBuilder buf, Matrix4f m,
                            float x1, float y1, int c1,
                            float x2, float y2, int c2,
                            float x3, float y3, int c3) {
        buf.vertex(m, x1, y1, 0f).color(rOf(c1), gOf(c1), bOf(c1), aOf(c1));
        buf.vertex(m, x2, y2, 0f).color(rOf(c2), gOf(c2), bOf(c2), aOf(c2));
        buf.vertex(m, x3, y3, 0f).color(rOf(c3), gOf(c3), bOf(c3), aOf(c3));
    }

    private static void quad(BufferBuilder buf, Matrix4f m,
                             float x1, float y1, int c1,
                             float x2, float y2, int c2,
                             float x3, float y3, int c3,
                             float x4, float y4, int c4) {
        tri(buf, m, x1, y1, c1, x2, y2, c2, x3, y3, c3);
        tri(buf, m, x1, y1, c1, x3, y3, c3, x4, y4, c4);
    }

    private static int withZeroAlpha(int argb) {
        return argb & 0x00FFFFFF;
    }

    private static int colorAtY(float y, float topY, float h, int topCol, int botCol) {
        if (h <= 0.001f) return topCol;
        float t = Math.max(0f, Math.min(1f, (y - topY) / h));
        return lerpColor(topCol, botCol, t);
    }

    // ---- Smooth Zero-Texture Animated Backdrop (replaces lagging startup video/wallpaper) ----

    /** Renders a silky-smooth animated obsidian & aurora gradient backdrop in ONE single OpenGL draw call. */
    public static void drawAnimatedBackdrop(DrawContext ctx, int width, int height, int accentColor, double timeSec) {
        if (width <= 0 || height <= 0) return;
        beginSmooth(ctx);
        Matrix4f m = ctx.getMatrices().peek().getPositionMatrix();
        BufferBuilder buf = Tessellator.getInstance().begin(VertexFormat.DrawMode.TRIANGLES, VertexFormats.POSITION_COLOR);

        // 1. Deep obsidian base gradient
        quad(buf, m,
                0f, 0f, 0xFF060911,
                width, 0f, 0xFF090E1B,
                width, height, 0xFF03050A,
                0f, height, 0xFF050812);

        // 2. Three gentle drifting soft radial aurora orbs (same batch, zero extra draw calls)
        int accentRgb = accentColor & 0x00FFFFFF;
        float cx1 = width * (0.26f + 0.10f * (float) Math.sin(timeSec * 0.24));
        float cy1 = height * (0.30f + 0.10f * (float) Math.cos(timeSec * 0.20));
        float r1 = Math.max(width, height) * 0.56f;
        appendCircleFan(buf, m, cx1, cy1, r1, 24, (0x36 << 24) | accentRgb, accentRgb);

        float cx2 = width * (0.76f + 0.09f * (float) Math.cos(timeSec * 0.21 + 1.4));
        float cy2 = height * (0.64f + 0.11f * (float) Math.sin(timeSec * 0.18 + 0.7));
        float r2 = Math.max(width, height) * 0.52f;
        int orb2 = lerpColor(0xFF3E6BFF, 0xFF28D5C7, 0.5f + 0.5f * (float) Math.sin(timeSec * 0.15));
        appendCircleFan(buf, m, cx2, cy2, r2, 24, (0x24 << 24) | (orb2 & 0x00FFFFFF), orb2 & 0x00FFFFFF);

        float cx3 = width * (0.52f + 0.12f * (float) Math.sin(timeSec * 0.17 + 2.8));
        float cy3 = height * (0.18f + 0.08f * (float) Math.cos(timeSec * 0.25 + 1.1));
        float r3 = Math.max(width, height) * 0.36f;
        appendCircleFan(buf, m, cx3, cy3, r3, 20, (0x1E << 24) | accentRgb, accentRgb);

        // 3. Subtle drifting soft ambient light motes
        for (int i = 0; i < 12; i++) {
            float seed = i * 2.39996f;
            float px = width * (0.08f + 0.84f * ((float) Math.sin(seed * 3.1f) * 0.5f + 0.5f))
                    + (float) Math.sin(timeSec * (0.28 + (i % 4) * 0.08) + seed) * 18f;
            float py = height * (0.10f + 0.80f * ((float) Math.cos(seed * 2.7f) * 0.5f + 0.5f))
                    + (float) Math.cos(timeSec * (0.22 + (i % 3) * 0.07) + seed) * 14f;
            float pulse = 0.30f + 0.70f * (0.5f + 0.5f * (float) Math.sin(timeSec * 1.1 + seed));
            float mr = 1.6f + (i % 3) * 0.7f;
            int inner = (Math.round(pulse * 115f) << 24) | 0xD8E8FF;
            appendCircleFan(buf, m, px, py, mr, 8, inner, 0x00D8E8FF);
        }

        flush(buf);
        endSmooth();
    }

    /** Renders many solid anti-aliased circles in ONE single OpenGL draw call (prevents loading-screen lag). */
    public static void fillCirclesBatch(DrawContext ctx, float[] xs, float[] ys, float[] rs, int[] cols, int count, int segs) {
        if (count <= 0) return;
        int n = Math.max(6, Math.min(20, segs));
        float[] cosT = new float[n + 1];
        float[] sinT = new float[n + 1];
        double step = (Math.PI * 2.0) / n;
        for (int i = 0; i <= n; i++) {
            double a = i * step;
            cosT[i] = (float) Math.cos(a);
            sinT[i] = (float) Math.sin(a);
        }
        beginSmooth(ctx);
        Matrix4f m = ctx.getMatrices().peek().getPositionMatrix();
        BufferBuilder buf = Tessellator.getInstance().begin(VertexFormat.DrawMode.TRIANGLES, VertexFormats.POSITION_COLOR);
        for (int k = 0; k < count; k++) {
            int col = cols[k];
            float r = rs[k];
            if (r <= 0.1f || aOf(col) == 0) continue;
            float cx = xs[k];
            float cy = ys[k];
            for (int i = 0; i < n; i++) {
                tri(buf, m,
                        cx, cy, col,
                        cx + cosT[i] * r, cy + sinT[i] * r, col,
                        cx + cosT[i + 1] * r, cy + sinT[i + 1] * r, col);
            }
        }
        flush(buf);
        endSmooth();
    }

    private static void drawRadialFan(Tessellator tess, Matrix4f m, float cx, float cy, float r, int innerCol, int outerRgb) {
        BufferBuilder buf = tess.begin(VertexFormat.DrawMode.TRIANGLES, VertexFormats.POSITION_COLOR);
        appendCircleFan(buf, m, cx, cy, r, 24, innerCol, outerRgb & 0x00FFFFFF);
        flush(buf);
    }

    private static void appendCircleFan(BufferBuilder buf, Matrix4f m, float cx, float cy, float r, int segs, int centerCol, int edgeCol) {
        double step = (Math.PI * 2.0) / segs;
        for (int i = 0; i < segs; i++) {
            double a0 = i * step;
            double a1 = (i + 1) * step;
            float x0 = cx + (float) Math.cos(a0) * r;
            float y0 = cy + (float) Math.sin(a0) * r;
            float x1 = cx + (float) Math.cos(a1) * r;
            float y1 = cy + (float) Math.sin(a1) * r;
            tri(buf, m, cx, cy, centerCol, x0, y0, edgeCol, x1, y1, edgeCol);
        }
    }

    // ---- Smooth Anti-Aliased Core Shapes ----

    public static void fillCircle(DrawContext ctx, float cx, float cy, float r, int color) {
        if (r <= 0.1f || aOf(color) == 0) return;
        beginSmooth(ctx);
        Matrix4f m = ctx.getMatrices().peek().getPositionMatrix();
        BufferBuilder buf = Tessellator.getInstance().begin(VertexFormat.DrawMode.TRIANGLES, VertexFormats.POSITION_COLOR);
        float innerR = Math.max(0f, r - AA_FEATHER * 0.5f);
        float outerR = r + AA_FEATHER * 0.5f;
        int zero = withZeroAlpha(color);
        double step = (Math.PI * 2.0) / CIRCLE_SEGS;
        for (int i = 0; i < CIRCLE_SEGS; i++) {
            double a0 = i * step;
            double a1 = (i + 1) * step;
            float c0 = (float) Math.cos(a0), s0 = (float) Math.sin(a0);
            float c1 = (float) Math.cos(a1), s1 = (float) Math.sin(a1);
            tri(buf, m, cx, cy, color, cx + c0 * innerR, cy + s0 * innerR, color, cx + c1 * innerR, cy + s1 * innerR, color);
            quad(buf, m,
                    cx + c0 * innerR, cy + s0 * innerR, color,
                    cx + c0 * outerR, cy + s0 * outerR, zero,
                    cx + c1 * outerR, cy + s1 * outerR, zero,
                    cx + c1 * innerR, cy + s1 * innerR, color);
        }
        flush(buf);
        endSmooth();
    }

    public static void fillRadialGlow(DrawContext ctx, float cx, float cy, float r, int innerColor) {
        if (r <= 0.5f || aOf(innerColor) == 0) return;
        beginSmooth(ctx);
        Matrix4f m = ctx.getMatrices().peek().getPositionMatrix();
        drawRadialFan(Tessellator.getInstance(), m, cx, cy, r, innerColor, innerColor & 0x00FFFFFF);
        endSmooth();
    }

    public static void drawCircleRing(DrawContext ctx, float cx, float cy, float r, float thickness, int color) {
        if (r <= 0.2f || thickness <= 0.1f || aOf(color) == 0) return;
        beginSmooth(ctx);
        Matrix4f m = ctx.getMatrices().peek().getPositionMatrix();
        BufferBuilder buf = Tessellator.getInstance().begin(VertexFormat.DrawMode.TRIANGLES, VertexFormats.POSITION_COLOR);
        float half = thickness * 0.5f;
        float ri = Math.max(0f, r - half);
        float ro = r + half;
        int zero = withZeroAlpha(color);
        double step = (Math.PI * 2.0) / CIRCLE_SEGS;
        for (int i = 0; i < CIRCLE_SEGS; i++) {
            double a0 = i * step;
            double a1 = (i + 1) * step;
            float c0 = (float) Math.cos(a0), s0 = (float) Math.sin(a0);
            float c1 = (float) Math.cos(a1), s1 = (float) Math.sin(a1);
            // Solid core
            quad(buf, m,
                    cx + c0 * ri, cy + s0 * ri, color,
                    cx + c0 * ro, cy + s0 * ro, color,
                    cx + c1 * ro, cy + s1 * ro, color,
                    cx + c1 * ri, cy + s1 * ri, color);
            // Outer AA feather
            quad(buf, m,
                    cx + c0 * ro, cy + s0 * ro, color,
                    cx + c0 * (ro + AA_FEATHER), cy + s0 * (ro + AA_FEATHER), zero,
                    cx + c1 * (ro + AA_FEATHER), cy + s1 * (ro + AA_FEATHER), zero,
                    cx + c1 * ro, cy + s1 * ro, color);
            // Inner AA feather
            float ria = Math.max(0f, ri - AA_FEATHER);
            quad(buf, m,
                    cx + c0 * ria, cy + s0 * ria, zero,
                    cx + c0 * ri, cy + s0 * ri, color,
                    cx + c1 * ri, cy + s1 * ri, color,
                    cx + c1 * ria, cy + s1 * ria, zero);
        }
        flush(buf);
        endSmooth();
    }

    public static void drawLine(DrawContext ctx, float x1, float y1, float x2, float y2, float thickness, int color) {
        if (aOf(color) == 0 || thickness <= 0.05f) return;
        float dx = x2 - x1;
        float dy = y2 - y1;
        float len = (float) Math.hypot(dx, dy);
        if (len < 0.001f) {
            fillCircle(ctx, x1, y1, thickness * 0.5f, color);
            return;
        }
        float nx = (-dy / len) * (thickness * 0.5f);
        float ny = (dx / len) * (thickness * 0.5f);
        float ax = (-dy / len) * (thickness * 0.5f + AA_FEATHER * 0.65f);
        float ay = (dx / len) * (thickness * 0.5f + AA_FEATHER * 0.65f);
        int zero = withZeroAlpha(color);

        beginSmooth(ctx);
        Matrix4f m = ctx.getMatrices().peek().getPositionMatrix();
        BufferBuilder buf = Tessellator.getInstance().begin(VertexFormat.DrawMode.TRIANGLES, VertexFormats.POSITION_COLOR);
        // Core
        quad(buf, m,
                x1 + nx, y1 + ny, color,
                x2 + nx, y2 + ny, color,
                x2 - nx, y2 - ny, color,
                x1 - nx, y1 - ny, color);
        // AA skirts
        quad(buf, m,
                x1 + ax, y1 + ay, zero,
                x2 + ax, y2 + ay, zero,
                x2 + nx, y2 + ny, color,
                x1 + nx, y1 + ny, color);
        quad(buf, m,
                x1 - nx, y1 - ny, color,
                x2 - nx, y2 - ny, color,
                x2 - ax, y2 - ay, zero,
                x1 - ax, y1 - ay, zero);
        // Smooth round endcaps
        appendCircleFan(buf, m, x1, y1, thickness * 0.5f + AA_FEATHER * 0.25f, 8, color, zero);
        appendCircleFan(buf, m, x2, y2, thickness * 0.5f + AA_FEATHER * 0.25f, 8, color, zero);
        flush(buf);
        endSmooth();
    }

    public static void fillTriangle(DrawContext ctx, float x1, float y1, float x2, float y2, float x3, float y3, int color) {
        if (aOf(color) == 0) return;
        beginSmooth(ctx);
        Matrix4f m = ctx.getMatrices().peek().getPositionMatrix();
        BufferBuilder buf = Tessellator.getInstance().begin(VertexFormat.DrawMode.TRIANGLES, VertexFormats.POSITION_COLOR);
        tri(buf, m, x1, y1, color, x2, y2, color, x3, y3, color);
        flush(buf);
        endSmooth();
    }

    /** True anti-aliased OpenGL rounded filled rectangle (zero blocky scanlines). */
    public static void fillRounded(DrawContext ctx, int x, int y, int w, int h, int r, int color) {
        fillRoundedF(ctx, x, y, w, h, r, color, color);
    }

    /** True anti-aliased OpenGL rounded rectangle with vertical gradient. */
    public static void fillRoundedGradient(DrawContext ctx, float x, float y, float w, float h, float r, int topCol, int botCol) {
        fillRoundedF(ctx, x, y, w, h, r, topCol, botCol);
    }

    public static void fillRoundedF(DrawContext ctx, float x, float y, float w, float h, float r, int topCol, int botCol) {
        if (w <= 0f || h <= 0f || (aOf(topCol) == 0 && aOf(botCol) == 0)) return;
        float cr = Math.max(0f, Math.min(r, Math.min(w, h) * 0.5f));
        float cx = x + w * 0.5f;
        float cy = y + h * 0.5f;
        int centerCol = colorAtY(cy, y, h, topCol, botCol);

        int perCorner = Math.max(4, CORNER_SEGS);
        int total = perCorner * 4;
        float[] px = new float[total];
        float[] py = new float[total];
        float[] ox = new float[total];
        float[] oy = new float[total];

        buildRoundedLoop(x, y, w, h, cr, perCorner, 0f, px, py);
        buildRoundedLoop(x, y, w, h, cr, perCorner, AA_FEATHER, ox, oy);

        beginSmooth(ctx);
        Matrix4f m = ctx.getMatrices().peek().getPositionMatrix();
        BufferBuilder buf = Tessellator.getInstance().begin(VertexFormat.DrawMode.TRIANGLES, VertexFormats.POSITION_COLOR);
        for (int i = 0; i < total; i++) {
            int j = (i + 1) % total;
            int ci = colorAtY(py[i], y, h, topCol, botCol);
            int cj = colorAtY(py[j], y, h, topCol, botCol);
            tri(buf, m, cx, cy, centerCol, px[i], py[i], ci, px[j], py[j], cj);
            quad(buf, m,
                    px[i], py[i], ci,
                    ox[i], oy[i], withZeroAlpha(ci),
                    ox[j], oy[j], withZeroAlpha(cj),
                    px[j], py[j], cj);
        }
        flush(buf);
        endSmooth();
    }

    /** True anti-aliased OpenGL rounded outline matching fillRoundedF geometry exactly. */
    public static void drawRoundedBorder(DrawContext ctx, int x, int y, int w, int h, int r, int color) {
        drawRoundedBorderF(ctx, x, y, w, h, r, 1.0f, color);
    }

    public static void drawRoundedBorderF(DrawContext ctx, float x, float y, float w, float h, float r, float thickness, int color) {
        if (w <= 1f || h <= 1f || thickness <= 0.05f || aOf(color) == 0) return;
        float cr = Math.max(0f, Math.min(r, Math.min(w, h) * 0.5f));
        int perCorner = Math.max(4, CORNER_SEGS);
        int total = perCorner * 4;
        float half = thickness * 0.5f;

        float[] ix = new float[total], iy = new float[total];
        float[] ox = new float[total], oy = new float[total];
        float[] ax = new float[total], ay = new float[total];
        float[] bx = new float[total], by = new float[total];

        buildRoundedLoop(x, y, w, h, cr, perCorner, -half, ix, iy);
        buildRoundedLoop(x, y, w, h, cr, perCorner, half, ox, oy);
        buildRoundedLoop(x, y, w, h, cr, perCorner, -half - AA_FEATHER * 0.7f, ax, ay);
        buildRoundedLoop(x, y, w, h, cr, perCorner, half + AA_FEATHER * 0.7f, bx, by);
        int zero = withZeroAlpha(color);

        beginSmooth(ctx);
        Matrix4f m = ctx.getMatrices().peek().getPositionMatrix();
        BufferBuilder buf = Tessellator.getInstance().begin(VertexFormat.DrawMode.TRIANGLES, VertexFormats.POSITION_COLOR);
        for (int i = 0; i < total; i++) {
            int j = (i + 1) % total;
            quad(buf, m, ix[i], iy[i], color, ox[i], oy[i], color, ox[j], oy[j], color, ix[j], iy[j], color);
            quad(buf, m, ox[i], oy[i], color, bx[i], by[i], zero, bx[j], by[j], zero, ox[j], oy[j], color);
            quad(buf, m, ax[i], ay[i], zero, ix[i], iy[i], color, ix[j], iy[j], color, ax[j], ay[j], zero);
        }
        flush(buf);
        endSmooth();
    }

    private static void buildRoundedLoop(float x, float y, float w, float h, float r, int segs, float expand, float[] outX, float[] outY) {
        float er = Math.max(0f, r + expand);
        float[] cxs = { x + w - r, x + w - r, x + r, x + r };
        float[] cys = { y + r, y + h - r, y + h - r, y + r };
        double[] starts = { -Math.PI * 0.5, 0.0, Math.PI * 0.5, Math.PI };
        int idx = 0;
        for (int c = 0; c < 4; c++) {
            for (int s = 0; s < segs; s++) {
                double ang = starts[c] + (Math.PI * 0.5) * (s / (double) Math.max(1, segs - 1));
                outX[idx] = cxs[c] + (float) Math.cos(ang) * er;
                outY[idx] = cys[c] + (float) Math.sin(ang) * er;
                idx++;
            }
        }
    }

    /** Sleek frosted glass card with smooth shadow, subtle vertical sheen gradient, and AA border. */
    public static void drawGlassCard(DrawContext ctx, int x, int y, int w, int h, int r, int fill, int border) {
        if (w <= 0 || h <= 0) return;
        float cr = Math.min(r, Math.min(w, h) * 0.5f);
        if (cr >= 4f && aOf(fill) > 20) {
            fillRoundedF(ctx, x - 0.5f, y + 1.5f, w + 1f, h + 1f, cr + 0.5f, 0x26000000, 0x36000000);
        }
        int baseA = aOf(fill);
        int topFill = (Math.min(255, baseA + 10) << 24) | (lerpColor(fill | 0xFF000000, 0xFFFFFFFF, 0.06f) & 0x00FFFFFF);
        fillRoundedF(ctx, x, y, w, h, cr, topFill, fill);
        if (w > cr * 2f + 6f && h > 10f) {
            drawLine(ctx, x + cr + 1.5f, y + 1.0f, x + w - cr - 1.5f, y + 1.0f, 0.9f, 0x28FFFFFF);
        }
        drawRoundedBorderF(ctx, x, y, w, h, cr, 1.0f, border);
    }

    public static int lerpColor(int a, int b, float t) {
        t = Math.max(0f, Math.min(1f, t));
        int aa = aOf(a), ar = rOf(a), ag = gOf(a), ab = bOf(a);
        int ba = aOf(b), br = rOf(b), bg = gOf(b), bb = bOf(b);
        return (Math.round(aa + (ba - aa) * t) << 24)
                | (Math.round(ar + (br - ar) * t) << 16)
                | (Math.round(ag + (bg - ag) * t) << 8)
                | Math.round(ab + (bb - ab) * t);
    }

    // ---- Smooth Brand Emblems & Avatars ----

    /** Crisp pure-vector Crow Client emblem (zero blurry PNGs, works during reload splash). */
    public static void drawCrowEmblem(DrawContext ctx, float cx, float cy, float size, int accentCol) {
        float r = size * 0.5f;
        fillRadialGlow(ctx, cx, cy, r * 1.45f, (0x40 << 24) | (accentCol & 0x00FFFFFF));
        fillCircle(ctx, cx, cy, r, 0xEE0B101C);
        drawCircleRing(ctx, cx, cy, r - 0.5f, Math.max(1.2f, size * 0.045f), accentCol);
        drawCircleRing(ctx, cx, cy, r * 0.78f, Math.max(0.7f, size * 0.02f), 0x3AFFFFFF);

        // Stylized geometric soaring crow wings (smooth triangles)
        float s = size * 0.34f;
        fillTriangle(ctx, cx - s * 1.05f, cy - s * 0.25f, cx - s * 0.05f, cy + s * 0.42f, cx - s * 0.28f, cy - s * 0.12f, 0xFFFFFFFF);
        fillTriangle(ctx, cx + s * 1.05f, cy - s * 0.25f, cx + s * 0.05f, cy + s * 0.42f, cx + s * 0.28f, cy - s * 0.12f, 0xFFFFFFFF);
        fillTriangle(ctx, cx - s * 0.48f, cy - s * 0.05f, cx, cy + s * 0.56f, cx + s * 0.48f, cy - s * 0.05f, accentCol);
        fillTriangle(ctx, cx - s * 0.16f, cy - s * 0.38f, cx, cy + s * 0.10f, cx + s * 0.16f, cy - s * 0.38f, 0xFFFFFFFF);
        fillTriangle(ctx, cx - s * 0.12f, cy - s * 0.34f, cx + s * 0.28f, cy - s * 0.48f, cx + s * 0.08f, cy - s * 0.18f, accentCol);
    }

    /** Sleek drifting feather silhouette rendered with smooth curves. */
    public static void drawCrowFeather(DrawContext ctx, float x, float y, float scale, float angleRad, int color) {
        if (aOf(color) <= 2) return;
        ctx.getMatrices().push();
        ctx.getMatrices().translate(x, y, 0);
        ctx.getMatrices().multiply(RotationAxis.POSITIVE_Z.rotation(angleRad));
        ctx.getMatrices().scale(scale, scale, 1f);
        fillRoundedF(ctx, -6f, -1.6f, 11f, 3.2f, 1.6f, color, withZeroAlpha(color));
        drawLine(ctx, -8f, 0f, 6.5f, 0f, 0.9f, color);
        ctx.getMatrices().pop();
    }

    /** Minimal smooth crow-wing accent mark. */
    public static void drawCrowWingMark(DrawContext ctx, int cx, int cy, int color) {
        drawLine(ctx, cx - 4.5f, cy + 1.5f, cx, cy - 1.5f, 1.4f, color);
        drawLine(ctx, cx, cy - 1.5f, cx + 4.5f, cy + 1.0f, 1.4f, color);
        drawLine(ctx, cx - 2.0f, cy + 2.0f, cx + 2.5f, cy - 0.5f, 1.0f, color);
    }

    /** Smooth modern initial avatar pill for accounts (no blocky pixel face). */
    public static void drawPlayerAvatar(DrawContext ctx, String username, int x, int y, int size) {
        int base = AccountManager.getAvatarColor(username);
        float r = size * 0.5f;
        float cx = x + r;
        float cy = y + r;
        fillCircle(ctx, cx, cy, r, base);
        drawCircleRing(ctx, cx, cy, r - 0.4f, 0.9f, 0x55FFFFFF);
        // Clean minimal user silhouette inside smooth circle
        fillCircle(ctx, cx, cy - size * 0.14f, size * 0.19f, 0xFFFFFFFF);
        fillRoundedF(ctx, cx - size * 0.28f, cy + size * 0.08f, size * 0.56f, size * 0.28f, size * 0.14f, 0xEEFFFFFF, 0xCCFFFFFF);
    }

    // ---- 35+ Silky-Smooth Vector Symbols (centered around cx, cy, zero pixel blocks!) ----

    public static void drawIconGear(DrawContext ctx, int cx, int cy, int col) {
        for (int i = 0; i < 6; i++) {
            double ang = i * (Math.PI / 3.0);
            drawLine(ctx, cx + (float) Math.cos(ang) * 3.0f, cy + (float) Math.sin(ang) * 3.0f,
                    cx + (float) Math.cos(ang) * 5.8f, cy + (float) Math.sin(ang) * 5.8f, 2.0f, col);
        }
        fillCircle(ctx, cx, cy, 4.1f, col);
        fillCircle(ctx, cx, cy, 1.9f, 0xEE090D16);
    }

    public static void drawIconClose(DrawContext ctx, int cx, int cy, int col) {
        drawLine(ctx, cx - 3.6f, cy - 3.6f, cx + 3.6f, cy + 3.6f, 1.6f, col);
        drawLine(ctx, cx + 3.6f, cy - 3.6f, cx - 3.6f, cy + 3.6f, 1.6f, col);
    }

    public static void drawIconGlobe(DrawContext ctx, int cx, int cy, int col) {
        drawCircleRing(ctx, cx, cy, 5.2f, 1.15f, col);
        drawLine(ctx, cx - 5.0f, cy, cx + 5.0f, cy, 1.0f, col);
        drawLine(ctx, cx, cy - 5.0f, cx, cy + 5.0f, 1.0f, col);
        drawRoundedBorderF(ctx, cx - 2.3f, cy - 5.1f, 4.6f, 10.2f, 2.3f, 0.95f, col);
    }

    public static void drawIconPerson(DrawContext ctx, int cx, int cy, int col) {
        fillCircle(ctx, cx, cy - 3.0f, 2.4f, col);
        fillRoundedF(ctx, cx - 4.6f, cy + 0.8f, 9.2f, 4.8f, 2.4f, col, col);
    }

    public static void drawIconGrid(DrawContext ctx, int cx, int cy, int col) {
        fillRoundedF(ctx, cx - 5.2f, cy - 5.2f, 4.4f, 4.4f, 1.4f, col, col);
        fillRoundedF(ctx, cx + 0.8f, cy - 5.2f, 4.4f, 4.4f, 1.4f, col, col);
        fillRoundedF(ctx, cx - 5.2f, cy + 0.8f, 4.4f, 4.4f, 1.4f, col, col);
        fillRoundedF(ctx, cx + 0.8f, cy + 0.8f, 4.4f, 4.4f, 1.4f, col, col);
    }

    public static void drawIconGauge(DrawContext ctx, int cx, int cy, int col) {
        drawCircleRing(ctx, cx, cy + 1.0f, 5.0f, 1.25f, col);
        drawLine(ctx, cx, cy + 1.0f, cx + 3.2f, cy - 2.2f, 1.4f, col);
        fillCircle(ctx, cx, cy + 1.0f, 1.3f, col);
    }

    public static void drawIconShield(DrawContext ctx, int cx, int cy, int col) {
        fillRoundedF(ctx, cx - 4.6f, cy - 5.2f, 9.2f, 6.2f, 1.8f, col, col);
        fillTriangle(ctx, cx - 4.5f, cy + 0.4f, cx + 4.5f, cy + 0.4f, cx, cy + 6.0f, col);
        fillCircle(ctx, cx, cy - 0.8f, 1.6f, 0xCC0A0F1A);
    }

    public static void drawIconMouse(DrawContext ctx, int cx, int cy, int col) {
        drawRoundedBorderF(ctx, cx - 4.2f, cy - 5.8f, 8.4f, 11.6f, 4.2f, 1.2f, col);
        drawLine(ctx, cx, cy - 4.0f, cx, cy - 1.2f, 1.3f, col);
    }

    public static void drawIconClock(DrawContext ctx, int cx, int cy, int col) {
        drawCircleRing(ctx, cx, cy, 5.3f, 1.2f, col);
        drawLine(ctx, cx, cy, cx, cy - 3.1f, 1.25f, col);
        drawLine(ctx, cx, cy, cx + 2.6f, cy + 1.0f, 1.25f, col);
    }

    public static void drawIconZoom(DrawContext ctx, int cx, int cy, int col) {
        drawCircleRing(ctx, cx - 1.4f, cy - 1.4f, 3.8f, 1.25f, col);
        drawLine(ctx, cx + 1.5f, cy + 1.5f, cx + 5.2f, cy + 5.2f, 1.7f, col);
    }

    public static void drawIconSword(DrawContext ctx, int cx, int cy, int col) {
        drawLine(ctx, cx - 3.5f, cy + 3.5f, cx + 4.8f, cy - 4.8f, 1.9f, col);
        drawLine(ctx, cx - 4.8f, cy + 0.6f, cx - 0.6f, cy + 4.8f, 1.4f, col);
        drawLine(ctx, cx - 5.4f, cy + 5.4f, cx - 3.0f, cy + 3.0f, 1.4f, col);
    }

    public static void drawIconEye(DrawContext ctx, int cx, int cy, int col) {
        drawLine(ctx, cx - 5.8f, cy, cx - 1.8f, cy - 3.4f, 1.15f, col);
        drawLine(ctx, cx - 1.8f, cy - 3.4f, cx + 1.8f, cy - 3.4f, 1.15f, col);
        drawLine(ctx, cx + 1.8f, cy - 3.4f, cx + 5.8f, cy, 1.15f, col);
        drawLine(ctx, cx - 5.8f, cy, cx - 1.8f, cy + 3.4f, 1.15f, col);
        drawLine(ctx, cx - 1.8f, cy + 3.4f, cx + 1.8f, cy + 3.4f, 1.15f, col);
        drawLine(ctx, cx + 1.8f, cy + 3.4f, cx + 5.8f, cy, 1.15f, col);
        fillCircle(ctx, cx, cy, 2.2f, col);
    }

    public static void drawIconPin(DrawContext ctx, int cx, int cy, int col) {
        fillCircle(ctx, cx, cy - 1.8f, 4.0f, col);
        fillTriangle(ctx, cx - 3.3f, cy - 0.2f, cx + 3.3f, cy - 0.2f, cx, cy + 5.8f, col);
        fillCircle(ctx, cx, cy - 1.8f, 1.5f, 0xEE090D16);
    }

    public static void drawIconCube(DrawContext ctx, int cx, int cy, int col) {
        drawRoundedBorderF(ctx, cx - 4.8f, cy - 4.8f, 9.6f, 9.6f, 2.4f, 1.2f, col);
        fillCircle(ctx, cx, cy, 1.5f, col);
    }

    public static void drawIconSliders(DrawContext ctx, int cx, int cy, int col) {
        drawLine(ctx, cx - 5.5f, cy - 3.8f, cx + 5.5f, cy - 3.8f, 1.1f, col);
        fillCircle(ctx, cx - 2.0f, cy - 3.8f, 1.8f, col);
        drawLine(ctx, cx - 5.5f, cy, cx + 5.5f, cy, 1.1f, col);
        fillCircle(ctx, cx + 2.5f, cy, 1.8f, col);
        drawLine(ctx, cx - 5.5f, cy + 3.8f, cx + 5.5f, cy + 3.8f, 1.1f, col);
        fillCircle(ctx, cx - 0.5f, cy + 3.8f, 1.8f, col);
    }

    public static void drawIconBolt(DrawContext ctx, int cx, int cy, int col) {
        fillTriangle(ctx, cx + 1.4f, cy - 5.8f, cx - 3.8f, cy + 0.6f, cx + 0.8f, cy + 0.6f, col);
        fillTriangle(ctx, cx - 0.8f, cy - 0.4f, cx + 3.8f, cy - 0.4f, cx - 1.4f, cy + 5.8f, col);
    }

    public static void drawIconFlame(DrawContext ctx, int cx, int cy, int col) {
        fillCircle(ctx, cx, cy + 1.4f, 4.0f, col);
        fillTriangle(ctx, cx - 3.6f, cy + 0.6f, cx + 3.6f, cy + 0.6f, cx, cy - 6.0f, col);
        fillCircle(ctx, cx, cy + 2.1f, 1.6f, 0xCC0A0E18);
    }

    public static void drawIconCrosshair(DrawContext ctx, int cx, int cy, int col) {
        drawLine(ctx, cx, cy - 5.8f, cx, cy - 2.0f, 1.25f, col);
        drawLine(ctx, cx, cy + 2.0f, cx, cy + 5.8f, 1.25f, col);
        drawLine(ctx, cx - 5.8f, cy, cx - 2.0f, cy, 1.25f, col);
        drawLine(ctx, cx + 2.0f, cy, cx + 5.8f, cy, 1.25f, col);
        fillCircle(ctx, cx, cy, 1.1f, col);
    }

    public static void drawIconHeart(DrawContext ctx, int cx, int cy, int col) {
        fillCircle(ctx, cx - 2.5f, cy - 1.8f, 2.7f, col);
        fillCircle(ctx, cx + 2.5f, cy - 1.8f, 2.7f, col);
        fillTriangle(ctx, cx - 5.0f, cy - 0.6f, cx + 5.0f, cy - 0.6f, cx, cy + 5.2f, col);
    }

    public static void drawIconSun(DrawContext ctx, int cx, int cy, int col) {
        fillCircle(ctx, cx, cy, 2.9f, col);
        for (int i = 0; i < 8; i++) {
            double ang = i * (Math.PI / 4.0);
            drawLine(ctx, cx + (float) Math.cos(ang) * 4.2f, cy + (float) Math.sin(ang) * 4.2f,
                    cx + (float) Math.cos(ang) * 6.0f, cy + (float) Math.sin(ang) * 6.0f, 1.1f, col);
        }
    }

    public static void drawIconMoon(DrawContext ctx, int cx, int cy, int col) {
        fillCircle(ctx, cx, cy, 4.9f, col);
        fillCircle(ctx, cx + 2.1f, cy - 1.4f, 4.0f, 0xF00B111E);
    }

    public static void drawIconCloud(DrawContext ctx, int cx, int cy, int col) {
        fillRoundedF(ctx, cx - 5.6f, cy - 0.4f, 11.2f, 4.4f, 2.2f, col, col);
        fillCircle(ctx, cx - 1.2f, cy - 1.2f, 2.9f, col);
        fillCircle(ctx, cx + 2.4f, cy + 0.0f, 2.2f, col);
    }

    public static void drawIconDrop(DrawContext ctx, int cx, int cy, int col) {
        fillCircle(ctx, cx, cy + 1.6f, 3.8f, col);
        fillTriangle(ctx, cx - 3.3f, cy + 0.5f, cx + 3.3f, cy + 0.5f, cx, cy - 5.8f, col);
    }

    public static void drawIconBottle(DrawContext ctx, int cx, int cy, int col) {
        fillRoundedF(ctx, cx - 1.8f, cy - 5.8f, 3.6f, 2.2f, 0.8f, col, col);
        fillCircle(ctx, cx, cy + 1.2f, 4.2f, col);
        fillCircle(ctx, cx, cy + 1.8f, 2.1f, 0x66FFFFFF);
    }

    public static void drawIconCompass(DrawContext ctx, int cx, int cy, int col) {
        drawCircleRing(ctx, cx, cy, 5.2f, 1.15f, col);
        fillTriangle(ctx, cx + 2.8f, cy - 2.8f, cx - 0.8f, cy - 0.8f, cx + 0.8f, cy + 0.8f, col);
        fillTriangle(ctx, cx - 2.8f, cy + 2.8f, cx - 0.8f, cy - 0.8f, cx + 0.8f, cy + 0.8f, 0x88FFFFFF);
    }

    public static void drawIconKeys(DrawContext ctx, int cx, int cy, int col) {
        drawRoundedBorderF(ctx, cx - 2.2f, cy - 4.8f, 4.4f, 4.2f, 1.2f, 1.0f, col);
        drawRoundedBorderF(ctx, cx - 6.6f, cy + 0.4f, 4.0f, 4.0f, 1.2f, 1.0f, col);
        drawRoundedBorderF(ctx, cx - 2.0f, cy + 0.4f, 4.0f, 4.0f, 1.2f, 1.0f, col);
        drawRoundedBorderF(ctx, cx + 2.6f, cy + 0.4f, 4.0f, 4.0f, 1.2f, 1.0f, col);
    }

    public static void drawIconSignal(DrawContext ctx, int cx, int cy, int col) {
        fillRoundedF(ctx, cx - 5.4f, cy + 1.8f, 2.0f, 3.6f, 1.0f, col, col);
        fillRoundedF(ctx, cx - 2.2f, cy - 0.8f, 2.0f, 6.2f, 1.0f, col, col);
        fillRoundedF(ctx, cx + 1.0f, cy - 3.2f, 2.0f, 8.6f, 1.0f, col, col);
        fillRoundedF(ctx, cx + 4.2f, cy - 5.4f, 2.0f, 10.8f, 1.0f, col, col);
    }

    public static void drawIconChat(DrawContext ctx, int cx, int cy, int col) {
        drawRoundedBorderF(ctx, cx - 5.8f, cy - 4.8f, 11.6f, 8.4f, 3.2f, 1.15f, col);
        fillTriangle(ctx, cx - 3.4f, cy + 3.0f, cx - 0.6f, cy + 3.0f, cx - 3.2f, cy + 5.8f, col);
        drawLine(ctx, cx - 2.8f, cy - 1.6f, cx + 2.8f, cy - 1.6f, 1.0f, col);
        drawLine(ctx, cx - 2.8f, cy + 0.8f, cx + 0.8f, cy + 0.8f, 1.0f, col);
    }

    public static void drawIconSparkle(DrawContext ctx, int cx, int cy, int col) {
        fillTriangle(ctx, cx, cy - 6.0f, cx - 1.8f, cy, cx + 1.8f, cy, col);
        fillTriangle(ctx, cx, cy + 6.0f, cx - 1.8f, cy, cx + 1.8f, cy, col);
        fillTriangle(ctx, cx - 6.0f, cy, cx, cy - 1.8f, cx, cy + 1.8f, col);
        fillTriangle(ctx, cx + 6.0f, cy, cx, cy - 1.8f, cx, cy + 1.8f, col);
    }

    public static void drawIconTarget(DrawContext ctx, int cx, int cy, int col) {
        drawCircleRing(ctx, cx, cy, 5.2f, 1.15f, col);
        drawCircleRing(ctx, cx, cy, 2.8f, 1.05f, col);
        fillCircle(ctx, cx, cy, 1.1f, col);
    }

    public static void drawIconPalette(DrawContext ctx, int cx, int cy, int col) {
        drawCircleRing(ctx, cx, cy, 5.1f, 1.15f, col);
        fillCircle(ctx, cx - 2.1f, cy - 1.4f, 1.1f, col);
        fillCircle(ctx, cx + 0.5f, cy - 2.5f, 1.1f, col);
        fillCircle(ctx, cx + 2.4f, cy - 0.2f, 1.1f, col);
        fillCircle(ctx, cx - 1.2f, cy + 2.1f, 1.1f, col);
    }

    public static void drawIconCamera(DrawContext ctx, int cx, int cy, int col) {
        fillRoundedF(ctx, cx - 2.2f, cy - 5.2f, 4.4f, 2.2f, 0.8f, col, col);
        drawRoundedBorderF(ctx, cx - 5.8f, cy - 3.2f, 11.6f, 8.4f, 2.4f, 1.15f, col);
        drawCircleRing(ctx, cx, cy + 1.0f, 2.2f, 1.1f, col);
    }

    public static void drawIconArrow(DrawContext ctx, int cx, int cy, int col) {
        drawLine(ctx, cx - 4.6f, cy + 4.6f, cx + 4.2f, cy - 4.2f, 1.5f, col);
        drawLine(ctx, cx + 0.2f, cy - 4.2f, cx + 4.2f, cy - 4.2f, 1.4f, col);
        drawLine(ctx, cx + 4.2f, cy - 4.2f, cx + 4.2f, cy - 0.2f, 1.4f, col);
    }

    public static void drawIconLock(DrawContext ctx, int cx, int cy, int col) {
        drawRoundedBorderF(ctx, cx - 2.9f, cy - 5.8f, 5.8f, 5.2f, 2.8f, 1.2f, col);
        fillRoundedF(ctx, cx - 4.6f, cy - 1.0f, 9.2f, 6.4f, 2.0f, col, col);
        fillCircle(ctx, cx, cy + 2.0f, 1.2f, 0xEE090D16);
    }

    public static void drawIconSneak(DrawContext ctx, int cx, int cy, int col) {
        fillCircle(ctx, cx, cy - 3.2f, 2.1f, col);
        drawLine(ctx, cx, cy - 0.8f, cx - 2.2f, cy + 2.6f, 2.0f, col);
        drawLine(ctx, cx - 2.2f, cy + 2.6f, cx + 3.4f, cy + 4.6f, 1.7f, col);
    }

    public static void drawIconChip(DrawContext ctx, int cx, int cy, int col) {
        drawRoundedBorderF(ctx, cx - 3.8f, cy - 3.8f, 7.6f, 7.6f, 1.8f, 1.15f, col);
        fillRoundedF(ctx, cx - 1.8f, cy - 1.8f, 3.6f, 3.6f, 0.9f, col, col);
        drawLine(ctx, cx - 5.8f, cy - 1.6f, cx - 3.9f, cy - 1.6f, 1.0f, col);
        drawLine(ctx, cx - 5.8f, cy + 1.6f, cx - 3.9f, cy + 1.6f, 1.0f, col);
        drawLine(ctx, cx + 3.9f, cy - 1.6f, cx + 5.8f, cy - 1.6f, 1.0f, col);
        drawLine(ctx, cx + 3.9f, cy + 1.6f, cx + 5.8f, cy + 1.6f, 1.0f, col);
    }

    public static void drawIconSound(DrawContext ctx, int cx, int cy, int col) {
        fillRoundedF(ctx, cx - 5.2f, cy - 1.8f, 2.6f, 3.6f, 0.8f, col, col);
        fillTriangle(ctx, cx - 3.0f, cy - 1.6f, cx - 3.0f, cy + 1.6f, cx + 0.4f, cy - 4.2f, col);
        fillTriangle(ctx, cx - 3.0f, cy + 1.6f, cx + 0.4f, cy + 4.2f, cx + 0.4f, cy - 4.2f, col);
        drawLine(ctx, cx + 2.8f, cy - 2.0f, cx + 2.8f, cy + 2.0f, 1.1f, col);
        drawLine(ctx, cx + 5.0f, cy - 3.8f, cx + 5.0f, cy + 3.8f, 1.1f, col);
    }

    public static void drawIconRefresh(DrawContext ctx, int cx, int cy, int col) {
        drawCircleRing(ctx, cx, cy, 4.8f, 1.2f, col);
        fillTriangle(ctx, cx + 2.0f, cy - 5.4f, cx + 6.0f, cy - 2.8f, cx + 2.0f, cy - 1.2f, col);
    }

    public static void drawIconStar(DrawContext ctx, int cx, int cy, int col) {
        for (int i = 0; i < 5; i++) {
            double a0 = -Math.PI * 0.5 + i * (Math.PI * 2.0 / 5.0);
            double a1 = a0 + Math.PI / 5.0;
            double a2 = a0 - Math.PI / 5.0;
            fillTriangle(ctx,
                    cx + (float) Math.cos(a0) * 5.8f, cy + (float) Math.sin(a0) * 5.8f,
                    cx + (float) Math.cos(a1) * 2.4f, cy + (float) Math.sin(a1) * 2.4f,
                    cx + (float) Math.cos(a2) * 2.4f, cy + (float) Math.sin(a2) * 2.4f, col);
        }
        fillCircle(ctx, cx, cy, 2.4f, col);
    }

    public static void drawIconLeaf(DrawContext ctx, int cx, int cy, int col) {
        fillCircle(ctx, cx + 0.6f, cy - 0.8f, 4.2f, col);
        fillTriangle(ctx, cx - 4.4f, cy + 4.4f, cx - 2.0f, cy - 2.0f, cx + 2.2f, cy + 2.2f, col);
        drawLine(ctx, cx - 3.6f, cy + 3.6f, cx + 2.8f, cy - 2.8f, 1.0f, 0x990A0F1A);
    }

    public static void drawIconLayers(DrawContext ctx, int cx, int cy, int col) {
        fillRoundedF(ctx, cx - 5.4f, cy - 4.2f, 10.8f, 2.2f, 1.1f, col, col);
        fillRoundedF(ctx, cx - 5.4f, cy - 1.1f, 10.8f, 2.2f, 1.1f, col, col);
        fillRoundedF(ctx, cx - 5.4f, cy + 2.0f, 10.8f, 2.2f, 1.1f, col, col);
    }

    public static void drawIconDiamond(DrawContext ctx, int cx, int cy, int col) {
        fillTriangle(ctx, cx, cy - 5.8f, cx - 5.4f, cy, cx + 5.4f, cy, col);
        fillTriangle(ctx, cx, cy + 5.8f, cx - 5.4f, cy, cx + 5.4f, cy, col);
    }

    public static void drawIconUserHide(DrawContext ctx, int cx, int cy, int col) {
        drawIconPerson(ctx, cx, cy, col);
        drawLine(ctx, cx - 5.0f, cy - 4.6f, cx + 5.0f, cy + 4.6f, 1.5f, col);
    }

    public static void drawIconMusic(DrawContext ctx, int cx, int cy, int col) {
        drawLine(ctx, cx - 2.2f, cy + 3.4f, cx - 2.2f, cy - 4.2f, 1.3f, col);
        drawLine(ctx, cx + 3.8f, cy + 2.0f, cx + 3.8f, cy - 5.2f, 1.3f, col);
        drawLine(ctx, cx - 2.2f, cy - 4.2f, cx + 3.8f, cy - 5.2f, 1.8f, col);
        fillCircle(ctx, cx - 3.6f, cy + 3.4f, 1.9f, col);
        fillCircle(ctx, cx + 2.4f, cy + 2.0f, 1.9f, col);
    }

    public static void drawIconPlay(DrawContext ctx, float cx, float cy, int col) {
        fillTriangle(ctx, cx - 2.5f, cy - 3.6f, cx - 2.5f, cy + 3.6f, cx + 3.6f, cy, col);
    }

    public static void drawIconPause(DrawContext ctx, float cx, float cy, int col) {
        fillRoundedF(ctx, cx - 3.0f, cy - 3.6f, 2.0f, 7.2f, 0.7f, col, col);
        fillRoundedF(ctx, cx + 1.0f, cy - 3.6f, 2.0f, 7.2f, 0.7f, col, col);
    }

    public static void drawIconPrev(DrawContext ctx, float cx, float cy, int col) {
        fillRoundedF(ctx, cx - 3.4f, cy - 3.2f, 1.3f, 6.4f, 0.5f, col, col);
        fillTriangle(ctx, cx + 3.2f, cy - 3.2f, cx + 3.2f, cy + 3.2f, cx - 1.8f, cy, col);
    }

    public static void drawIconNext(DrawContext ctx, float cx, float cy, int col) {
        fillTriangle(ctx, cx - 3.2f, cy - 3.2f, cx - 3.2f, cy + 3.2f, cx + 1.8f, cy, col);
        fillRoundedF(ctx, cx + 2.1f, cy - 3.2f, 1.3f, 6.4f, 0.5f, col, col);
    }

    public static void drawIconStarOutline(DrawContext ctx, int cx, int cy, int col) {
        for (int i = 0; i < 5; i++) {
            double a0 = -Math.PI * 0.5 + i * (Math.PI * 2.0 / 5.0);
            double a1 = a0 + Math.PI / 5.0;
            double a2 = a0 + Math.PI * 2.0 / 5.0;
            drawLine(ctx, cx + (float) Math.cos(a0) * 5.0f, cy + (float) Math.sin(a0) * 5.0f,
                    cx + (float) Math.cos(a1) * 2.2f, cy + (float) Math.sin(a1) * 2.2f, 1.05f, col);
            drawLine(ctx, cx + (float) Math.cos(a1) * 2.2f, cy + (float) Math.sin(a1) * 2.2f,
                    cx + (float) Math.cos(a2) * 5.0f, cy + (float) Math.sin(a2) * 5.0f, 1.05f, col);
        }
    }

    /** Crisp stylized character preview matching Mod Preview's right-side SkinViewerCard outfits. */
    public static void drawSkinCharacter(DrawContext ctx, float cx, float cy, float scale, String style, int accentCol) {
        int primary = accentCol;
        int secondary = 0xFF0E1627;
        int visor = getBrightTint(accentCol);
        int hair = 0xFF151C2B;
        int skin = 0xFFDFB496;
        if ("knight".equalsIgnoreCase(style)) {
            primary = 0xFF94A3B8;
            secondary = 0xFF1E293B;
            visor = 0xFF38BDF8;
            hair = 0xFF475569;
            skin = 0xFF64748B;
        } else if ("stealth".equalsIgnoreCase(style)) {
            primary = 0xFF1E293B;
            secondary = 0xFF0B1120;
            visor = 0xFF34D399;
            hair = 0xFF0F172A;
            skin = 0xFF273449;
        } else if ("cyber".equalsIgnoreCase(style)) {
            primary = 0xFF06B6D4;
            secondary = 0xFF0B1726;
            visor = 0xFFA5F3FC;
            hair = 0xFF0E7490;
            skin = 0xFFD9AE94;
        }

        ctx.getMatrices().push();
        ctx.getMatrices().translate(cx, cy, 0);
        ctx.getMatrices().scale(scale, scale, 1f);

        // Floor glow shadow
        fillRadialGlow(ctx, 0f, 34f, 22f, (0x4A << 24) | (primary & 0x00FFFFFF));
        fillRoundedF(ctx, -14f, 31f, 28f, 5f, 2.5f, 0x7A04070E, 0x2204070E);

        // Legs / Boots
        fillRoundedF(ctx, -9f, 10f, 8f, 21f, 2.5f, secondary, 0xFF060A12);
        fillRoundedF(ctx, 1f, 10f, 8f, 21f, 2.5f, secondary, 0xFF060A12);
        fillRoundedF(ctx, -9f, 24f, 8f, 7f, 2f, primary, secondary);
        fillRoundedF(ctx, 1f, 24f, 8f, 7f, 2f, primary, secondary);

        // Torso jacket / chestplate
        fillRoundedF(ctx, -10.5f, -11f, 21f, 22.5f, 3.5f, secondary, 0xFF090E1A);
        drawRoundedBorderF(ctx, -10.5f, -11f, 21f, 22.5f, 3.5f, 0.9f, (0x88 << 24) | (primary & 0x00FFFFFF));
        // Chest accent emblem / trim
        fillRoundedF(ctx, -6f, -6f, 12f, 3.5f, 1.5f, primary, visor);
        fillTriangle(ctx, -4.5f, 0f, 4.5f, 0f, 0f, 5.5f, visor);

        // Arms
        fillRoundedF(ctx, -18f, -10f, 6.5f, 20f, 2.5f, secondary, primary);
        fillRoundedF(ctx, 11.5f, -10f, 6.5f, 20f, 2.5f, secondary, primary);
        fillRoundedF(ctx, -18f, 5f, 6.5f, 5f, 2f, skin, skin);
        fillRoundedF(ctx, 11.5f, 5f, 6.5f, 5f, 2f, skin, skin);

        // Head & Hood/Helmet
        fillRoundedF(ctx, -9.5f, -31f, 19f, 18.5f, 4.2f, skin, skin);
        fillRoundedF(ctx, -10.2f, -32.2f, 20.4f, 8.5f, 3.8f, hair, secondary);
        fillRoundedF(ctx, -10.2f, -32.2f, 20.4f, 3.2f, 2f, primary, hair);
        // Visor / Glowing eyes
        fillRoundedF(ctx, -6.5f, -22.5f, 13f, 4.2f, 1.8f, 0xEE070B14, 0xEE070B14);
        fillRoundedF(ctx, -5f, -21.5f, 3.6f, 2.2f, 1.0f, visor, visor);
        fillRoundedF(ctx, 1.4f, -21.5f, 3.6f, 2.2f, 1.0f, visor, visor);

        ctx.getMatrices().pop();
    }

    private static int getBrightTint(int argb) {
        int r = Math.min(255, rOf(argb) + 75);
        int g = Math.min(255, gOf(argb) + 75);
        int b = Math.min(255, bOf(argb) + 75);
        return (0xFF << 24) | (r << 16) | (g << 8) | b;
    }

    /** Maps every module ID to a distinct, silky-smooth vector symbol. */
    public static void drawModuleIcon(DrawContext ctx, String id, String category, int cx, int cy, int col) {
        if (id == null) id = "";
        switch (id) {
            // HUD
            case "fps" -> drawIconGauge(ctx, cx, cy, col);
            case "cps" -> drawIconMouse(ctx, cx, cy, col);
            case "armor_status" -> drawIconShield(ctx, cx, cy, col);
            case "ping" -> drawIconSignal(ctx, cx, cy, col);
            case "clock" -> drawIconClock(ctx, cx, cy, col);
            case "coordinates" -> drawIconPin(ctx, cx, cy, col);
            case "direction" -> drawIconCompass(ctx, cx, cy, col);
            case "biome" -> drawIconLeaf(ctx, cx, cy, col);
            case "keystrokes" -> drawIconKeys(ctx, cx, cy, col);
            case "potion_status" -> drawIconBottle(ctx, cx, cy, col);
            case "combo_counter" -> drawIconBolt(ctx, cx, cy, col);
            case "reach_display" -> drawIconTarget(ctx, cx, cy, col);
            case "server_ip" -> drawIconGlobe(ctx, cx, cy, col);
            case "memory_usage" -> drawIconChip(ctx, cx, cy, col);
            case "speedometer" -> drawIconBolt(ctx, cx, cy, col);
            case "day_counter" -> drawIconSun(ctx, cx, cy, col);
            case "block_counter" -> drawIconCube(ctx, cx, cy, col);
            case "pack_display" -> drawIconLayers(ctx, cx, cy, col);
            case "tool_durability" -> drawIconGear(ctx, cx, cy, col);
            case "elytra_durability", "arrow_counter", "bow_charge" -> drawIconArrow(ctx, cx, cy, col);
            case "totem_counter" -> drawIconStar(ctx, cx, cy, col);
            case "gapple_counter", "saturation_bar", "health_numeric" -> drawIconHeart(ctx, cx, cy, col);
            case "now_playing" -> drawIconMusic(ctx, cx, cy, col);

            // PVP
            case "toggle_sprint" -> drawIconBolt(ctx, cx, cy, col);
            case "toggle_sneak" -> drawIconSneak(ctx, cx, cy, col);
            case "hit_color" -> drawIconPalette(ctx, cx, cy, col);
            case "low_fire", "clear_lava" -> drawIconFlame(ctx, cx, cy, col);
            case "no_hurt_cam", "damage_tilt_off" -> drawIconTarget(ctx, cx, cy, col);
            case "crosshair" -> drawIconCrosshair(ctx, cx, cy, col);
            case "pearl_cooldown" -> drawIconClock(ctx, cx, cy, col);
            case "crystal_counter" -> drawIconDiamond(ctx, cx, cy, col);
            case "target_info" -> drawIconPerson(ctx, cx, cy, col);

            // VISUAL
            case "zoom", "zoom_scroll" -> drawIconZoom(ctx, cx, cy, col);
            case "fullbright" -> drawIconSun(ctx, cx, cy, col);
            case "freelook", "no_pumpkin" -> drawIconEye(ctx, cx, cy, col);
            case "time_changer", "entity_shadow" -> drawIconMoon(ctx, cx, cy, col);
            case "weather_changer", "no_fog" -> drawIconCloud(ctx, cx, cy, col);
            case "clear_water" -> drawIconDrop(ctx, cx, cy, col);
            case "minimal_bob" -> drawIconSliders(ctx, cx, cy, col);
            case "transparent_inv", "hud_snap" -> drawIconGrid(ctx, cx, cy, col);
            case "chat_opacity", "chat_timestamps", "chat_antispam", "chat_copy" -> drawIconChat(ctx, cx, cy, col);
            case "scoreboard_clean" -> drawIconLayers(ctx, cx, cy, col);
            case "particles_mult" -> drawIconCrosshair(ctx, cx, cy, col);
            case "nametag_bg", "own_nametag" -> drawIconPerson(ctx, cx, cy, col);
            case "motion_blur" -> drawIconLayers(ctx, cx, cy, col);
            case "block_overlay" -> drawIconCube(ctx, cx, cy, col);
            case "static_fov" -> drawIconCamera(ctx, cx, cy, col);
            case "custom_vignette" -> drawIconEye(ctx, cx, cy, col);

            // UTILITY
            case "cyber_ui_sfx" -> drawIconSound(ctx, cx, cy, col);

            // SERVER
            case "waypoints" -> drawIconPin(ctx, cx, cy, col);
            case "auto_reconnect" -> drawIconRefresh(ctx, cx, cy, col);
            case "streamer_mode" -> drawIconUserHide(ctx, cx, cy, col);

            default -> {
                if ("PvP".equals(category)) drawIconSword(ctx, cx, cy, col);
                else if ("Visual".equals(category)) drawIconEye(ctx, cx, cy, col);
                else if ("Server".equals(category)) drawIconGlobe(ctx, cx, cy, col);
                else if ("Mechanic".equals(category)) drawIconGear(ctx, cx, cy, col);
                else if ("HUD".equals(category)) drawIconGauge(ctx, cx, cy, col);
                else drawIconSliders(ctx, cx, cy, col);
            }
        }
    }
}
