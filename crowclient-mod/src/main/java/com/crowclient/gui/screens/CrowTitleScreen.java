package com.crowclient.gui.screens;

import com.crowclient.CrowClientMod;
import com.crowclient.account.AccountManager;
import com.crowclient.account.CrowAccountScreen;
import com.crowclient.hud.HudRenderer;
import com.crowclient.render.DrawHelper;
import com.crowclient.module.ModuleProfile;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.multiplayer.ConnectScreen;
import net.minecraft.client.gui.screen.multiplayer.MultiplayerScreen;
import net.minecraft.client.gui.screen.option.AccessibilityOptionsScreen;
import net.minecraft.client.gui.screen.option.LanguageOptionsScreen;
import net.minecraft.client.gui.screen.option.OptionsScreen;
import net.minecraft.client.gui.screen.world.SelectWorldScreen;
import net.minecraft.client.network.ServerAddress;
import net.minecraft.client.network.ServerInfo;
import net.minecraft.client.realms.gui.screen.RealmsMainScreen;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Crow Client v4.0 Flagship Home Screen (Lunar / OneClient inspired):
 * - Cursor-reactive parallax wallpaper with smooth zoom-out motion
 * - Ambient warm fireflies & drifting crow feathers
 * - Side-by-side glass Singleplayer & Multiplayer cards with icon sockets + subtitle
 * - Luminous accent Crow Mods primary trigger underneath
 * - Unified bottom frosted taskbar: Account/Profile popup, central icon dock, Quick Rejoin card
 * - Fully responsive across GUI Scale 1, 2, 3, and Auto
 */
public class CrowTitleScreen extends Screen {
    public static final Identifier HOME_BG = Identifier.of("crowclient", "textures/gui/home_bg.png");
    public static final Identifier HOME_BG_BLUR = Identifier.of("crowclient", "textures/gui/home_bg_blur.png");
    private static final DateTimeFormatter CLOCK_FMT = DateTimeFormatter.ofPattern("hh:mm a", Locale.US);

    private enum IconKind { NONE, OPTIONS, REALMS, LANG, ACCESS, HUD, MODS, CLOSE, WORLD, SERVER }

    private record GlassBtn(
            String key, int x, int y, int w, int h, int r,
            String label, String subtitle, boolean accent, boolean isCard,
            IconKind icon, Runnable action
    ) {
        boolean contains(double mx, double my) {
            return mx >= x && mx <= x + w && my >= y && my <= y + h;
        }
    }

    private final List<GlassBtn> buttons = new ArrayList<>();
    private final Map<String, Float> hoverMap = new HashMap<>();

    private int logoSize, logoY, titleY, kickerY;
    private int dockPillX, dockPillY, dockPillW, dockPillH, dockDividerX;
    private float titleScale;
    private boolean compact;
    private boolean profilePopupOpen = false;
    private int profBtnX, profBtnY, profBtnW, profBtnH;
    private int accBtnX, accBtnY, accBtnW, accBtnH;
    private int rejoinX, rejoinY, rejoinW, rejoinH;
    private float parallaxX = 0f, parallaxY = 0f;

    private static final float[][] FIREFLIES = {
            {0.18f, 0.34f, 0.31f, 0.0f}, {0.36f, 0.28f, 0.22f, 1.2f}, {0.49f, 0.42f, 0.27f, 2.4f},
            {0.62f, 0.30f, 0.19f, 3.6f}, {0.78f, 0.48f, 0.25f, 4.8f}, {0.26f, 0.62f, 0.21f, 0.9f},
            {0.55f, 0.66f, 0.29f, 2.0f}, {0.71f, 0.72f, 0.23f, 3.1f}, {0.41f, 0.54f, 0.18f, 4.2f},
            {0.84f, 0.26f, 0.26f, 5.4f}, {0.14f, 0.52f, 0.20f, 1.7f}, {0.67f, 0.58f, 0.24f, 2.9f}
    };

    private static final float[][] FEATHERS = {
            {0.12f, 0.10f, 0.042f, 1.0f, 0.4f}, {0.44f, 0.25f, 0.034f, 0.85f, 1.9f},
            {0.76f, 0.05f, 0.048f, 1.1f, 3.2f}, {0.88f, 0.40f, 0.036f, 0.9f, 4.5f},
            {0.28f, 0.55f, 0.040f, 0.95f, 2.6f}, {0.62f, 0.72f, 0.032f, 0.8f, 5.1f}
    };

    public CrowTitleScreen() {
        super(Text.literal("Crow Client"));
    }

    @Override
    protected void init() {
        buttons.clear();

        compact = height < 290 || width < 480;
        boolean tight = height < 390;

        logoSize = compact ? 34 : (tight ? 44 : 56);
        titleScale = compact ? 1.10f : (tight ? 1.32f : 1.56f);
        int titleH = Math.round(9 * titleScale);
        int kickerH = compact ? 0 : 12;

        // Horizontal Lunar/OneClient action deck
        int deckW = Math.min(compact ? 316 : 396, width - 48);
        int cardGap = compact ? 6 : 10;
        int cardW = (deckW - cardGap) / 2;
        int cardH = compact ? 38 : (tight ? 46 : 52);
        int modsH = compact ? 26 : (tight ? 30 : 34);
        int rowGap = compact ? 6 : 9;

        int dockBtnSize = compact ? 20 : 24;
        int dockGap = compact ? 4 : 6;
        int dockPad = compact ? 4 : 5;
        int dockY = height - dockBtnSize - dockPad * 2 - (compact ? 8 : 12);

        int deckTotalH = cardH + rowGap + modsH;
        int logoToTitle = compact ? 6 : 9;
        int titleToKicker = compact ? 0 : 6;
        int headerToDeck = compact ? 12 : (tight ? 16 : 22);
        int stackH = logoSize + logoToTitle + titleH + titleToKicker + kickerH + headerToDeck + deckTotalH;

        int safeTop = compact ? 26 : 34;
        int safeBottom = dockY - (compact ? 10 : 16);
        int stackTop = safeTop + Math.max(0, (safeBottom - safeTop - stackH) / 2);

        logoY = stackTop;
        titleY = logoY + logoSize + logoToTitle;
        kickerY = titleY + titleH + titleToKicker;
        int deckY = kickerY + kickerH + headerToDeck;
        int deckX = (width - deckW) / 2;
        int rMain = Math.max(6, Math.min(14, CrowClientMod.cornerRadius));

        // Side-by-side Singleplayer & Multiplayer action cards
        buttons.add(new GlassBtn("sp", deckX, deckY, cardW, cardH, rMain,
                "Singleplayer", compact ? "" : "Worlds & saves", false, true, IconKind.WORLD, () -> {
            if (client != null) client.setScreen(new SelectWorldScreen(this));
        }));

        buttons.add(new GlassBtn("mp", deckX + cardW + cardGap, deckY, cardW, cardH, rMain,
                "Multiplayer", compact ? "" : "Join servers", false, true, IconKind.SERVER, () -> {
            if (client != null) client.setScreen(new MultiplayerScreen(this));
        }));

        // Luminous primary Crow Mods trigger directly below
        String modCountSub = (CrowClientMod.MODULES != null ? CrowClientMod.MODULES.getAll().size() : 0) + " modules  ·  Right Shift";
        buttons.add(new GlassBtn("crow", deckX, deckY + cardH + rowGap, deckW, modsH, Math.max(6, rMain - 1),
                "Open Crow Mods", compact ? "" : modCountSub, true, false, IconKind.MODS, () -> {
            if (client != null) client.setScreen(new CrowModMenuScreen(this));
        }));

        // Unified frosted center icon dock pill
        IconKind[] dockIcons = { IconKind.OPTIONS, IconKind.REALMS, IconKind.LANG, IconKind.ACCESS, IconKind.HUD, IconKind.MODS };
        Runnable[] dockActions = {
                () -> { if (client != null) client.setScreen(new OptionsScreen(this, client.options)); },
                () -> { if (client != null) client.setScreen(new RealmsMainScreen(this)); },
                () -> { if (client != null) client.setScreen(new LanguageOptionsScreen(this, client.options, client.getLanguageManager())); },
                () -> { if (client != null) client.setScreen(new AccessibilityOptionsScreen(this, client.options)); },
                () -> { if (client != null) client.setScreen(new HudEditorScreen()); },
                () -> { if (client != null) client.setScreen(new CrowModMenuScreen(this)); },
        };
        int divGap = 8;
        int innerW = dockIcons.length * dockBtnSize + (dockIcons.length - 1) * dockGap + divGap;
        dockPillW = innerW + dockPad * 2;
        dockPillH = dockBtnSize + dockPad * 2;
        dockPillX = (width - dockPillW) / 2;
        dockPillY = dockY;

        int ix = dockPillX + dockPad;
        int iy = dockPillY + dockPad;
        for (int i = 0; i < dockIcons.length; i++) {
            if (i == 4) {
                dockDividerX = ix + (divGap - dockGap) / 2;
                ix += divGap;
            }
            buttons.add(new GlassBtn("dock_" + i, ix, iy, dockBtnSize, dockBtnSize, 6, "", "", i == 5, false, dockIcons[i], dockActions[i]));
            ix += dockBtnSize + dockGap;
        }

        // Top-right crisp utility controls
        int topBtnH = compact ? 19 : 22;
        buttons.add(new GlassBtn("close", width - topBtnH - 10, 9, topBtnH, topBtnH, 6, "", "", false, false, IconKind.CLOSE, () -> {
            if (client != null) client.scheduleStop();
        }));

        int curScale = (client != null && client.options != null) ? client.options.getGuiScale().getValue() : 2;
        String scaleLabel = "GUI: " + (curScale == 0 ? "Auto" : curScale);
        int sw = textRenderer.getWidth(scaleLabel) + 14;
        buttons.add(new GlassBtn("guiscale", width - topBtnH - 15 - sw, 9, sw, topBtnH, 6, scaleLabel, "", false, false, IconKind.NONE, () -> {
            if (client != null && client.options != null) {
                int s = client.options.getGuiScale().getValue();
                int next = s == 2 ? 1 : (s == 1 ? 0 : 2);
                client.options.getGuiScale().setValue(next);
                client.options.write();
                client.onResolutionChanged();
            }
        }));
    }

    /** Zero-texture, zero-lag animated obsidian aurora backdrop (eliminates startup video/wallpaper glitching). */
    public static void drawWallpaperCover(DrawContext ctx, Identifier tex, int screenW, int screenH, boolean animate) {
        drawWallpaperCoverParallax(ctx, tex, screenW, screenH, animate, 0f, 0f);
    }

    public static void drawWallpaperCoverParallax(DrawContext ctx, Identifier tex, int screenW, int screenH, boolean animate, float offX, float offY) {
        double timeSec = animate ? (System.nanoTime() / 1_000_000_000.0) : 0.0;
        DrawHelper.drawAnimatedBackdrop(ctx, screenW, screenH, CrowClientMod.accentColor, timeSec);
    }

    @Override
    public void renderBackground(DrawContext ctx, int mouseX, int mouseY, float delta) {
        // Rendered explicitly in render()
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        // Subtle mouse-driven parallax offset (clamped inside 1.04x cover margin)
        float targetPX = ((mouseX / (float) Math.max(1, width)) - 0.5f) * -14f;
        float targetPY = ((mouseY / (float) Math.max(1, height)) - 0.5f) * -9f;
        parallaxX += (targetPX - parallaxX) * 0.08f;
        parallaxY += (targetPY - parallaxY) * 0.08f;

        // 1. Live parallax wallpaper
        drawWallpaperCoverParallax(ctx, HOME_BG, width, height, true, parallaxX, parallaxY);

        // 2. Ambient warm fireflies (batched into 1 single draw call for zero lag)
        double now = System.currentTimeMillis() / 1000.0;
        int fc = FIREFLIES.length;
        float[] fxs = new float[fc];
        float[] fys = new float[fc];
        float[] frs = new float[fc];
        int[] fCols = new int[fc];
        int[] cCols = new int[fc];
        float[] crs = new float[fc];
        for (int i = 0; i < fc; i++) {
            float[] f = FIREFLIES[i];
            float px = (f[0] + (float) Math.sin(now * f[2] + f[3]) * 0.025f) * width;
            float py = (f[1] + (float) Math.cos(now * f[2] * 0.8 + f[3]) * 0.03f) * height;
            float pulse = 0.35f + 0.65f * (0.5f + 0.5f * (float) Math.sin(now * 1.4 + f[3]));
            fxs[i] = px;
            fys[i] = py;
            frs[i] = 3.0f;
            crs[i] = 1.1f;
            fCols[i] = (Math.round(pulse * 48f) << 24) | 0xFFE39B;
            cCols[i] = (Math.round(pulse * 170f) << 24) | 0xFFF5D2;
        }
        DrawHelper.fillCirclesBatch(ctx, fxs, fys, frs, fCols, fc, 8);
        DrawHelper.fillCirclesBatch(ctx, fxs, fys, crs, cCols, fc, 6);

        // 2b. Ambient drifting crow feathers
        if (CrowClientMod.ambientFeathers) {
            for (float[] ft : FEATHERS) {
                float fy = (float) (((ft[1] + now * ft[2]) % 1.15) - 0.08) * height;
                float fx = (ft[0] + (float) Math.sin(now * 0.65 + ft[4]) * 0.045f) * width;
                float angle = 0.5f + (float) Math.sin(now * 0.9 + ft[4]) * 0.45f;
                int alpha = Math.round((0.28f + 0.14f * (float) Math.sin(now + ft[4])) * 255f);
                DrawHelper.drawCrowFeather(ctx, fx, fy, ft[3], angle, (alpha << 24) | 0x101725);
            }
        }

        // 3. Cinematic radial scrim so typography and glass pop cleanly
        ctx.fill(0, 0, width, height, 0x3C04060B);
        ctx.fillGradient(0, 0, width, height / 2, 0x52050810, 0x00000000);
        ctx.fillGradient(0, height / 2, width, height, 0x00000000, 0x8F020408);

        // 4. Razor-sharp floating pure-vector Crow emblem (zero blurry PNGs!)
        int floatOffset = compact ? 0 : (int) Math.round(Math.sin(now * 1.15) * 2.0);
        int logoCX = width / 2;
        int logoCY = logoY + logoSize / 2 + floatOffset;
        DrawHelper.drawCrowEmblem(ctx, logoCX, logoCY, logoSize, CrowClientMod.accentColor);

        // 5. Editorial wide-tracked CROW CLIENT lockup + version kicker
        String partA = "CROW  ";
        String partB = "CLIENT";
        int totalTextW = textRenderer.getWidth(partA + partB);
        ctx.getMatrices().push();
        ctx.getMatrices().translate(width / 2f, titleY, 0);
        ctx.getMatrices().scale(titleScale, titleScale, 1f);
        ctx.drawText(textRenderer, partA, -totalTextW / 2, 0, 0xFFFFFFFF, true);
        ctx.drawText(textRenderer, partB, -totalTextW / 2 + textRenderer.getWidth(partA), 0, CrowClientMod.getAccentLight(), true);
        ctx.getMatrices().pop();

        if (!compact) {
            String ver = client != null ? client.getGameVersion() : "1.21.4";
            String kicker = "FABRIC " + ver + "  ·  V4.0";
            int kw = textRenderer.getWidth(kicker);
            ctx.drawText(textRenderer, kicker, width / 2 - kw / 2, kickerY, 0xB8C7DDF0, true);
        }

        // 6. Center icon dock glass container behind dock buttons
        DrawHelper.drawGlassCard(ctx, dockPillX, dockPillY, dockPillW, dockPillH, 9,
                CrowClientMod.panelBg(0x070B12), 0x38FFFFFF);
        ctx.fill(dockDividerX, dockPillY + 6, dockDividerX + 1, dockPillY + dockPillH - 6, 0x28FFFFFF);

        // 7. Render all cards & dock buttons
        for (GlassBtn b : buttons) {
            boolean hovered = !profilePopupOpen && b.contains(mouseX, mouseY);
            float t = hoverMap.getOrDefault(b.key, 0f);
            t += ((hovered ? 1f : 0f) - t) * 0.22f;
            hoverMap.put(b.key, t);

            int drawY = b.y - (b.isCard && hovered ? 1 : 0);

            if (b.isCard) {
                int fill = DrawHelper.lerpColor(CrowClientMod.panelBg(0x090E18), 0xC6162236, t);
                int border = DrawHelper.lerpColor(0x46FFFFFF, CrowClientMod.getAccentLight(), t);
                DrawHelper.drawGlassCard(ctx, b.x, drawY, b.w, b.h, b.r, fill, border);

                // Inner glass icon socket
                int sockSz = compact ? 22 : 28;
                int sockX = b.x + (compact ? 8 : 11);
                int sockY = drawY + (b.h - sockSz) / 2;
                int sockFill = DrawHelper.lerpColor(0x28FFFFFF, CrowClientMod.accentWithAlpha(185), t);
                int sockBd = DrawHelper.lerpColor(0x34FFFFFF, CrowClientMod.getAccentLight(), t);
                DrawHelper.drawGlassCard(ctx, sockX, sockY, sockSz, sockSz, 7, sockFill, sockBd);

                int icx = sockX + sockSz / 2;
                int icy = sockY + sockSz / 2;
                if (b.icon == IconKind.WORLD) DrawHelper.drawIconCube(ctx, icx, icy, 0xFFFFFFFF);
                else if (b.icon == IconKind.SERVER) DrawHelper.drawIconGlobe(ctx, icx, icy, 0xFFFFFFFF);

                // Title + quiet subtitle
                int tx = sockX + sockSz + (compact ? 8 : 10);
                if (compact || b.subtitle.isEmpty()) {
                    ctx.drawText(textRenderer, b.label, tx, drawY + (b.h - 8) / 2 + 1, 0xFFFFFFFF, true);
                } else {
                    ctx.drawText(textRenderer, b.label, tx, drawY + b.h / 2 - 9, 0xFFFFFFFF, true);
                    ctx.drawText(textRenderer, b.subtitle, tx, drawY + b.h / 2 + 2, 0xFF9EB0CC, false);
                }
                // Subtle chevron on right
                ctx.drawText(textRenderer, ">", b.x + b.w - 13, drawY + (b.h - 8) / 2 + 1,
                        DrawHelper.lerpColor(0x66FFFFFF, CrowClientMod.getAccentLight(), t), true);
            } else if ("crow".equals(b.key)) {
                int fill = DrawHelper.lerpColor(CrowClientMod.accentWithAlpha(206), CrowClientMod.accentWithAlpha(248), t);
                int border = DrawHelper.lerpColor(CrowClientMod.accentWithAlpha(210), 0xEEFFFFFF, t);
                DrawHelper.drawGlassCard(ctx, b.x, drawY, b.w, b.h, b.r, fill, border);
                int lw = textRenderer.getWidth(b.label);
                int subW = b.subtitle.isEmpty() ? 0 : textRenderer.getWidth("  ·  " + b.subtitle);
                int startX = b.x + (b.w - (lw + subW + 16)) / 2;
                DrawHelper.drawIconSliders(ctx, startX + 5, drawY + b.h / 2, 0xFFFFFFFF);
                ctx.drawText(textRenderer, b.label, startX + 16, drawY + (b.h - 8) / 2 + 1, 0xFFFFFFFF, true);
                if (subW > 0) {
                    ctx.drawText(textRenderer, "  ·  " + b.subtitle, startX + 16 + lw, drawY + (b.h - 8) / 2 + 1, 0xCCE8F2FF, false);
                }
            } else if (b.key.startsWith("dock_")) {
                if (b.accent || t > 0.02f) {
                    int fill = b.accent
                            ? DrawHelper.lerpColor(CrowClientMod.accentWithAlpha(188), CrowClientMod.accentWithAlpha(245), t)
                            : DrawHelper.lerpColor(0x00FFFFFF, 0x36FFFFFF, t);
                    DrawHelper.fillRounded(ctx, b.x, b.y, b.w, b.h, b.r, fill);
                }
                int icx = b.x + b.w / 2;
                int icy = b.y + b.h / 2;
                int col = b.accent ? 0xFFFFFFFF : DrawHelper.lerpColor(0xFFD0DAEA, 0xFFFFFFFF, t);
                switch (b.icon) {
                    case OPTIONS -> DrawHelper.drawIconGear(ctx, icx, icy, col);
                    case REALMS -> DrawHelper.drawIconCube(ctx, icx, icy, col);
                    case LANG -> DrawHelper.drawIconGlobe(ctx, icx, icy, col);
                    case ACCESS -> DrawHelper.drawIconPerson(ctx, icx, icy, col);
                    case HUD -> DrawHelper.drawIconGrid(ctx, icx, icy, col);
                    case MODS -> DrawHelper.drawIconSliders(ctx, icx, icy, col);
                    default -> {}
                }
            } else {
                // Top-right frosted utility buttons
                int fill = DrawHelper.lerpColor(CrowClientMod.panelBg(0x090D16), "close".equals(b.key) ? 0xD8B02E49 : 0xB8182334, t);
                int border = DrawHelper.lerpColor(0x3AFFFFFF, 0x99FFFFFF, t);
                DrawHelper.drawGlassCard(ctx, b.x, b.y, b.w, b.h, b.r, fill, border);
                if (b.icon == IconKind.CLOSE) {
                    DrawHelper.drawIconClose(ctx, b.x + b.w / 2, b.y + b.h / 2, 0xFFFFFFFF);
                } else {
                    int tw = textRenderer.getWidth(b.label);
                    ctx.drawText(textRenderer, b.label, b.x + (b.w - tw) / 2, b.y + (b.h - 8) / 2 + 1, 0xFFFFFFFF, true);
                }
            }
        }

        // 8. Top-left quiet frosted status chip (clock + live FPS)
        int fps = client != null ? client.getCurrentFps() : 0;
        String clock = LocalTime.now().format(CLOCK_FMT);
        String topMeta = compact
                ? clock
                : clock + (fps > 0 ? "  ·  " + fps + " FPS" : "");
        int tmW = textRenderer.getWidth(topMeta) + 18;
        int tmH = compact ? 19 : 22;
        DrawHelper.drawGlassCard(ctx, 10, 9, tmW, tmH, 6, CrowClientMod.panelBg(0x090D16), 0x36FFFFFF);
        ctx.drawText(textRenderer, topMeta, 19, 9 + (tmH - 8) / 2 + 1, 0xE6E9F1FC, true);

        // 8b. Top-right Account Switcher Pill (1-click into CrowAccountScreen)
        String user = AccountManager.getActiveUsername(client);
        String accLabel = compact ? textRenderer.trimToWidth(user, 58) : user + "  ⇄";
        accBtnH = tmH;
        accBtnW = textRenderer.getWidth(accLabel) + 28;
        accBtnX = width - accBtnW - 10;
        accBtnY = 9;
        boolean accHov = mouseX >= accBtnX && mouseX <= accBtnX + accBtnW && mouseY >= accBtnY && mouseY <= accBtnY + accBtnH;
        DrawHelper.drawGlassCard(ctx, accBtnX, accBtnY, accBtnW, accBtnH, 6,
                accHov ? 0xC816243B : CrowClientMod.panelBg(0x090D16),
                accHov ? CrowClientMod.getAccentLight() : 0x3AFFFFFF);
        int topAv = Math.max(12, accBtnH - 8);
        DrawHelper.drawPlayerAvatar(ctx, user, accBtnX + 5, accBtnY + (accBtnH - topAv) / 2, topAv);
        ctx.drawText(textRenderer, accLabel, accBtnX + 5 + topAv + 6, accBtnY + (accBtnH - 8) / 2 + 1, 0xFFF1F5F9, true);

        // 9. Bottom-left Account & HUD Profile Changer pill
        String activeProf = CrowClientMod.MODULES.getActiveProfileName();
        String profLabel = compact ? activeProf : user + " · " + activeProf;
        profBtnH = dockPillH;
        profBtnW = textRenderer.getWidth(profLabel) + 38;
        profBtnX = 10;
        profBtnY = dockPillY;
        boolean profHov = mouseX >= profBtnX && mouseX <= profBtnX + profBtnW && mouseY >= profBtnY && mouseY <= profBtnY + profBtnH;
        DrawHelper.drawGlassCard(ctx, profBtnX, profBtnY, profBtnW, profBtnH, 9,
                profHov || profilePopupOpen ? 0xC816243B : CrowClientMod.panelBg(0x070B12),
                profHov || profilePopupOpen ? CrowClientMod.getAccentLight() : 0x38FFFFFF);
        int botAv = Math.max(12, profBtnH - 10);
        DrawHelper.drawPlayerAvatar(ctx, user, profBtnX + 6, profBtnY + (profBtnH - botAv) / 2, botAv);
        ctx.drawText(textRenderer, profLabel, profBtnX + 6 + botAv + 6, profBtnY + (profBtnH - 8) / 2 + 1, 0xFFEEF3FB, true);
        ctx.drawText(textRenderer, profilePopupOpen ? "v" : "^", profBtnX + profBtnW - 11, profBtnY + (profBtnH - 8) / 2 + 1, 0xFF9EB0CC, true);

        // 10. Bottom-right Quick Rejoin Server Card
        boolean hasLast = CrowClientMod.lastServerAddress != null && !CrowClientMod.lastServerAddress.isEmpty();
        if (!compact && width >= 540) {
            String title = hasLast ? CrowClientMod.lastServerName : "Quick Play";
            String sub = hasLast ? CrowClientMod.lastServerAddress : "Open multiplayer";
            rejoinW = Math.min(184, Math.max(126, Math.max(textRenderer.getWidth(title), textRenderer.getWidth(sub)) + 48));
            rejoinH = dockPillH;
            rejoinX = width - rejoinW - 10;
            rejoinY = dockPillY;
            boolean rHov = mouseX >= rejoinX && mouseX <= rejoinX + rejoinW && mouseY >= rejoinY && mouseY <= rejoinY + rejoinH;
            DrawHelper.drawGlassCard(ctx, rejoinX, rejoinY, rejoinW, rejoinH, 9,
                    rHov ? CrowClientMod.accentWithAlpha(188) : CrowClientMod.panelBg(0x070B12),
                    rHov ? CrowClientMod.getAccentLight() : 0x38FFFFFF);
            DrawHelper.drawCrowWingMark(ctx, rejoinX + 14, rejoinY + rejoinH / 2, CrowClientMod.getAccentLight());
            int maxTxtW = rejoinW - 44;
            ctx.drawText(textRenderer, textRenderer.trimToWidth(title, maxTxtW), rejoinX + 26, rejoinY + rejoinH / 2 - 9, 0xFFFFFFFF, true);
            ctx.drawText(textRenderer, textRenderer.trimToWidth(sub, maxTxtW), rejoinX + 26, rejoinY + rejoinH / 2 + 2, 0xFFB0C2DA, false);
            ctx.drawText(textRenderer, ">", rejoinX + rejoinW - 12, rejoinY + (rejoinH - 8) / 2 + 1, CrowClientMod.getAccentLight(), true);
        } else {
            rejoinW = 0;
            rejoinH = 0;
        }

        // 11. Profile Changer + Accent Theme popup
        if (profilePopupOpen) {
            renderProfilePopup(ctx, mouseX, mouseY);
        }

        // 12. Toast queue
        HudRenderer.renderToasts(ctx, client);
    }

    private int[] getPopupBounds() {
        List<ModuleProfile> profiles = CrowClientMod.MODULES.getProfiles();
        int rowH = 22;
        int pw = Math.max(182, profBtnW + 18);
        int ph = 54 + profiles.size() * (rowH + 3) + 28 + 30;
        int px = profBtnX;
        int py = profBtnY - ph - 6;
        if (py < 8) py = 8;
        return new int[]{ px, py, pw, ph, rowH };
    }

    private void renderProfilePopup(DrawContext ctx, int mouseX, int mouseY) {
        int[] b = getPopupBounds();
        int px = b[0], py = b[1], pw = b[2], ph = b[3], rowH = b[4];
        DrawHelper.drawGlassCard(ctx, px, py, pw, ph, 10, 0xEC090E18, 0x62FFFFFF);

        // Account Switcher row at top of popup
        String curUser = AccountManager.getActiveUsername(client);
        boolean accRowHov = mouseX >= px + 6 && mouseX <= px + pw - 6 && mouseY >= py + 6 && mouseY <= py + 32;
        DrawHelper.drawGlassCard(ctx, px + 6, py + 6, pw - 12, 26, 7,
                accRowHov ? CrowClientMod.accentWithAlpha(110) : 0x1AFFFFFF,
                accRowHov ? CrowClientMod.getAccentLight() : 0x32FFFFFF);
        DrawHelper.drawPlayerAvatar(ctx, curUser, px + 11, py + 11, 16);
        ctx.drawText(textRenderer, textRenderer.trimToWidth(curUser, pw - 86), px + 32, py + 11, 0xFFFFFFFF, true);
        ctx.drawText(textRenderer, "Switch >", px + pw - 52, py + 15, CrowClientMod.getAccentLight(), false);
        ctx.fill(px + 8, py + 36, px + pw - 8, py + 37, 0x1FFFFFFF);

        ctx.drawText(textRenderer, "HUD PROFILES", px + 10, py + 41, CrowClientMod.getAccentLight(), true);

        int ry = py + 53;
        String active = CrowClientMod.MODULES.getActiveProfileName();
        for (ModuleProfile p : CrowClientMod.MODULES.getProfiles()) {
            boolean isSel = p.name.equals(active);
            boolean hov = mouseX >= px + 6 && mouseX <= px + pw - 6 && mouseY >= ry && mouseY <= ry + rowH;
            int bg = isSel ? CrowClientMod.accentWithAlpha(225) : (hov ? 0x33FFFFFF : 0x12FFFFFF);
            int bd = isSel ? CrowClientMod.getAccentLight() : 0x20FFFFFF;
            DrawHelper.drawGlassCard(ctx, px + 6, ry, pw - 12, rowH, 6, bg, bd);
            ctx.drawText(textRenderer, p.name, px + 13, ry + 7, 0xFFFFFFFF, true);
            if (isSel) {
                ctx.drawText(textRenderer, "ON", px + pw - 24, ry + 7, 0xFFE3F2FF, true);
            }
            ry += rowH + 3;
        }

        boolean addHov = mouseX >= px + 6 && mouseX <= px + pw - 6 && mouseY >= ry + 2 && mouseY <= ry + 22;
        DrawHelper.drawGlassCard(ctx, px + 6, ry + 2, pw - 12, 20, 6, addHov ? 0x38FFFFFF : 0x1CFFFFFF, 0x36FFFFFF);
        ctx.drawCenteredTextWithShadow(textRenderer, "+ New HUD Profile", px + pw / 2, ry + 8, 0xFFDDE7F7);

        int themeY = ry + 28;
        ctx.fill(px + 8, themeY - 3, px + pw - 8, themeY - 2, 0x1FFFFFFF);
        ctx.drawText(textRenderer, "THEME", px + 10, themeY + 6, 0xFF9EB0CC, true);
        int swSz = 12;
        int swGap = 5;
        int swStartX = px + pw - 10 - (CrowClientMod.ACCENT_PRESETS.length * swSz + (CrowClientMod.ACCENT_PRESETS.length - 1) * swGap);
        for (int i = 0; i < CrowClientMod.ACCENT_PRESETS.length; i++) {
            int col = CrowClientMod.ACCENT_PRESETS[i];
            int sx = swStartX + i * (swSz + swGap);
            int sy = themeY + 4;
            DrawHelper.fillRounded(ctx, sx, sy, swSz, swSz, 3, col);
            if (CrowClientMod.accentColor == col) {
                DrawHelper.drawRoundedBorder(ctx, sx - 2, sy - 2, swSz + 4, swSz + 4, 4, 0xFFFFFFFF);
            }
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0) {
            // Top-right Account Switcher pill
            if (mouseX >= accBtnX && mouseX <= accBtnX + accBtnW && mouseY >= accBtnY && mouseY <= accBtnY + accBtnH) {
                CrowClientMod.playUiClick(1.05f);
                profilePopupOpen = false;
                if (client != null) client.setScreen(new CrowAccountScreen(this));
                return true;
            }

            if (profilePopupOpen) {
                int[] b = getPopupBounds();
                int px = b[0], py = b[1], pw = b[2], rowH = b[4];
                if (mouseX >= px + 6 && mouseX <= px + pw - 6 && mouseY >= py + 6 && mouseY <= py + 32) {
                    CrowClientMod.playUiClick(1.08f);
                    profilePopupOpen = false;
                    if (client != null) client.setScreen(new CrowAccountScreen(this));
                    return true;
                }
                int ry = py + 53;
                for (ModuleProfile p : CrowClientMod.MODULES.getProfiles()) {
                    if (mouseX >= px + 6 && mouseX <= px + pw - 6 && mouseY >= ry && mouseY <= ry + rowH) {
                        CrowClientMod.MODULES.switchProfile(p.name);
                        CrowClientMod.saveConfig();
                        CrowClientMod.playUiClick(1.05f);
                        CrowClientMod.pushToast("HUD Profile", p.name, CrowClientMod.getAccentLight());
                        profilePopupOpen = false;
                        return true;
                    }
                    ry += rowH + 3;
                }
                if (mouseX >= px + 6 && mouseX <= px + pw - 6 && mouseY >= ry + 2 && mouseY <= ry + 22) {
                    String newName = "Custom " + (CrowClientMod.MODULES.getProfiles().size() + 1);
                    CrowClientMod.MODULES.saveAsNewProfile(newName);
                    CrowClientMod.saveConfig();
                    CrowClientMod.playUiClick(1.1f);
                    CrowClientMod.pushToast("Profile Saved", newName, CrowClientMod.getAccentLight());
                    return true;
                }
                int themeY = ry + 28;
                int swSz = 12;
                int swGap = 5;
                int swStartX = px + pw - 10 - (CrowClientMod.ACCENT_PRESETS.length * swSz + (CrowClientMod.ACCENT_PRESETS.length - 1) * swGap);
                for (int i = 0; i < CrowClientMod.ACCENT_PRESETS.length; i++) {
                    int sx = swStartX + i * (swSz + swGap);
                    int sy = themeY + 4;
                    if (mouseX >= sx - 2 && mouseX <= sx + swSz + 2 && mouseY >= sy - 2 && mouseY <= sy + swSz + 2) {
                        CrowClientMod.accentColor = CrowClientMod.ACCENT_PRESETS[i];
                        CrowClientMod.saveConfig();
                        CrowClientMod.playUiClick(1.08f);
                        CrowClientMod.pushToast("Theme Updated", CrowClientMod.ACCENT_NAMES[i], CrowClientMod.getAccentLight());
                        return true;
                    }
                }
                if (!(mouseX >= profBtnX && mouseX <= profBtnX + profBtnW && mouseY >= profBtnY && mouseY <= profBtnY + profBtnH)) {
                    profilePopupOpen = false;
                    return true;
                }
            }

            if (mouseX >= profBtnX && mouseX <= profBtnX + profBtnW && mouseY >= profBtnY && mouseY <= profBtnY + profBtnH) {
                profilePopupOpen = !profilePopupOpen;
                CrowClientMod.playUiClick(1.05f);
                return true;
            }

            if (rejoinW > 0 && mouseX >= rejoinX && mouseX <= rejoinX + rejoinW && mouseY >= rejoinY && mouseY <= rejoinY + rejoinH) {
                CrowClientMod.playUiClick(1.1f);
                if (client != null) {
                    if (CrowClientMod.lastServerAddress != null && !CrowClientMod.lastServerAddress.isEmpty()) {
                        try {
                            ServerAddress addr = ServerAddress.parse(CrowClientMod.lastServerAddress);
                            ServerInfo info = new ServerInfo(CrowClientMod.lastServerName, CrowClientMod.lastServerAddress, ServerInfo.ServerType.OTHER);
                            ConnectScreen.connect(this, client, addr, info, false, null);
                        } catch (Throwable ignored) {
                            client.setScreen(new MultiplayerScreen(this));
                        }
                    } else {
                        client.setScreen(new MultiplayerScreen(this));
                    }
                }
                return true;
            }

            for (GlassBtn btn : buttons) {
                if (btn.contains(mouseX, mouseY)) {
                    CrowClientMod.playUiClick(1.0f);
                    btn.action.run();
                    return true;
                }
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean shouldCloseOnEsc() {
        if (profilePopupOpen) {
            profilePopupOpen = false;
            return false;
        }
        return false;
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == 256 && profilePopupOpen) {
            profilePopupOpen = false;
            return true;
        }
        if (CrowClientMod.MENU_KEY.matchesKey(keyCode, scanCode)) {
            if (client != null) client.setScreen(new CrowModMenuScreen(this));
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }
}
