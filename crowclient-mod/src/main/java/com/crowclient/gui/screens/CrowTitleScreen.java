package com.crowclient.gui.screens;

import com.crowclient.CrowClientMod;
import com.crowclient.account.AccountManager;
import com.crowclient.account.CrowAccountScreen;
import com.crowclient.audio.CrowVoice;
import com.crowclient.discord.DiscordRpc;
import com.crowclient.hud.HudRenderer;
import com.crowclient.media.MediaTracker;
import com.crowclient.module.Module;
import com.crowclient.module.ModuleProfile;
import com.crowclient.render.DrawHelper;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.multiplayer.ConnectScreen;
import net.minecraft.client.gui.screen.multiplayer.MultiplayerScreen;
import net.minecraft.client.gui.screen.option.OptionsScreen;
import net.minecraft.client.gui.screen.world.SelectWorldScreen;
import net.minecraft.client.network.ServerAddress;
import net.minecraft.client.network.ServerInfo;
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
 * Crow Client Flagship Home Screen — matches the Mod Preview 1:1:
 * - Animated obsidian aurora backdrop with warm fireflies & drifting crow feathers (zero lag!)
 * - Left/Center command deck: Crow logo, CROW CLIENT, Singleplayer & Multiplayer cards,
 *   Open Command Deck bar, and Waypoints / HUD Editor quick pair
 * - Right side column: Player Skin Card (username on top, clickable outfits, Switch button)
 *   + clickable Discord Rich Presence (Playing Crow Client 1.21.4) card with live timer
 * - Bottom-left: Now Playing Music Player with animated equalizer, progress bar & Prev/Play/Next
 * - Bottom-right: Profile & Theme popup chip + Quick Rejoin server card with live signal bars
 */
public class CrowTitleScreen extends Screen {
    public static final Identifier HOME_BG = Identifier.of("crowclient", "textures/gui/home_bg.png");
    public static final Identifier HOME_BG_BLUR = Identifier.of("crowclient", "textures/gui/home_bg_blur.png");
    private static final DateTimeFormatter CLOCK_FMT = DateTimeFormatter.ofPattern("hh:mm a", Locale.US);
    private static final String[] SKIN_STYLES = { "crow", "knight", "stealth", "cyber" };

    private enum IconKind { NONE, OPTIONS, HUD, MODS, CLOSE, WORLD, SERVER, PIN }

    private record GlassBtn(
            String key, int x, int y, int w, int h, int r,
            String label, String subtitle, boolean isCard,
            IconKind icon, Runnable action
    ) {
        boolean contains(double mx, double my) {
            return mx >= x && mx <= x + w && my >= y && my <= y + h;
        }
    }

    private final List<GlassBtn> buttons = new ArrayList<>();
    private final Map<String, Float> hoverMap = new HashMap<>();

    private boolean compact, showRightRail;
    private int logoSize, logoCX, logoY, titleY, kickerY;
    private float titleScale;
    private int rightX, rightW, skinCardY, skinCardH, discordCardY, discordCardH;
    private int switchBtnX, switchBtnY, switchBtnW, switchBtnH;
    private int musicX, musicY, musicW, musicH;
    private int mPrevX, mPlayX, mNextX, mBtnY, mBtnSz;
    private int profBtnX, profBtnY, profBtnW, profBtnH;
    private int rejoinX, rejoinY, rejoinW, rejoinH;
    private int topAccX, topAccY, topAccW, topAccH;
    private boolean profilePopupOpen = false;
    private float parallaxX = 0f, parallaxY = 0f;

    private static final float[][] FIREFLIES = {
            {0.14f, 0.32f, 0.30f, 0.0f}, {0.32f, 0.25f, 0.22f, 1.2f}, {0.48f, 0.42f, 0.27f, 2.4f},
            {0.62f, 0.30f, 0.19f, 3.6f}, {0.78f, 0.48f, 0.25f, 4.8f}, {0.26f, 0.62f, 0.21f, 0.9f},
            {0.55f, 0.66f, 0.29f, 2.0f}, {0.71f, 0.72f, 0.23f, 3.1f}, {0.41f, 0.54f, 0.18f, 4.2f},
            {0.86f, 0.26f, 0.26f, 5.4f}
    };

    private static final float[][] FEATHERS = {
            {0.10f, 0.10f, 0.036f, 0.95f, 0.4f}, {0.42f, 0.25f, 0.030f, 0.85f, 1.9f},
            {0.72f, 0.06f, 0.042f, 1.05f, 3.2f}, {0.86f, 0.44f, 0.032f, 0.90f, 4.5f},
            {0.24f, 0.58f, 0.038f, 0.92f, 2.6f}
    };

    public CrowTitleScreen() {
        super(Text.literal("Crow Client"));
    }

    private int countEnabledMods() {
        if (CrowClientMod.MODULES == null) return 0;
        int n = 0;
        for (Module m : CrowClientMod.MODULES.getAll()) {
            if (m.isEnabled()) n++;
        }
        return n;
    }

    private int totalMods() {
        return CrowClientMod.MODULES != null ? CrowClientMod.MODULES.getAll().size() : 0;
    }

    @Override
    protected void init() {
        buttons.clear();

        compact = height < 270 || width < 480;
        showRightRail = width >= 540 && height >= 260;
        boolean tight = height < 350;

        int pad = compact ? 8 : 12;
        int topH = compact ? 18 : 22;
        int botH = compact ? 28 : 36;
        int botY = height - botH - pad;

        // Right-side column (Skin Card + Discord Playing Card)
        rightW = showRightRail ? (width >= 760 ? 156 : 132) : 0;
        rightX = width - rightW - pad;

        int midTop = pad + topH + (compact ? 6 : 10);
        int midBottom = botY - (compact ? 6 : 10);
        int midH = Math.max(120, midBottom - midTop);

        if (showRightRail) {
            discordCardH = tight ? 46 : 52;
            int gap = 7;
            skinCardH = Math.min(tight ? 116 : 148, Math.max(96, midH - discordCardH - gap));
            int railTotalH = skinCardH + gap + discordCardH;
            skinCardY = midTop + Math.max(0, (midH - railTotalH) / 2);
            discordCardY = skinCardY + skinCardH + gap;
            switchBtnW = 42;
            switchBtnH = 14;
            switchBtnX = rightX + rightW - switchBtnW - 6;
            switchBtnY = skinCardY + 6;
        }

        // Center/Left Command Deck
        int deckAreaLeft = pad;
        int deckAreaRight = showRightRail ? (rightX - 18) : (width - pad);
        int deckAreaW = Math.max(220, deckAreaRight - deckAreaLeft);
        int deckW = Math.min(compact ? 290 : 356, deckAreaW - 8);
        int deckX = deckAreaLeft + (deckAreaW - deckW) / 2;
        logoCX = deckX + deckW / 2;

        logoSize = compact ? 30 : (tight ? 38 : 48);
        titleScale = compact ? 1.05f : (tight ? 1.24f : 1.48f);
        int titleH = Math.round(9 * titleScale);
        int kickerH = compact ? 0 : 12;

        int cardGap = compact ? 6 : 8;
        int cardW = (deckW - cardGap) / 2;
        int cardH = compact ? 32 : (tight ? 38 : 44);
        int deckBtnH = compact ? 24 : (tight ? 27 : 30);
        int utilH = compact ? 20 : 24;
        int rowGap = compact ? 5 : 7;

        int deckButtonsH = cardH + rowGap + deckBtnH + rowGap + utilH;
        int stackH = logoSize + (compact ? 5 : 8) + titleH + (compact ? 0 : 5) + kickerH + (compact ? 8 : 14) + deckButtonsH;
        int stackTop = midTop + Math.max(0, (midH - stackH) / 2);

        logoY = stackTop;
        titleY = logoY + logoSize + (compact ? 5 : 8);
        kickerY = titleY + titleH + (compact ? 0 : 5);
        int btnsY = kickerY + kickerH + (compact ? 8 : 14);
        int rMain = Math.max(6, Math.min(13, CrowClientMod.cornerRadius));

        // 1. Side-by-side Singleplayer & Multiplayer
        buttons.add(new GlassBtn("sp", deckX, btnsY, cardW, cardH, rMain,
                "Singleplayer", compact ? "" : "Worlds & saves", true, IconKind.WORLD, () -> {
            if (client != null) client.setScreen(new SelectWorldScreen(this));
        }));
        buttons.add(new GlassBtn("mp", deckX + cardW + cardGap, btnsY, cardW, cardH, rMain,
                "Multiplayer", compact ? "" : "Servers & live ms", true, IconKind.SERVER, () -> {
            if (client != null) client.setScreen(new MultiplayerScreen(this));
        }));

        // 2. Primary Open Command Deck bar
        int y2 = btnsY + cardH + rowGap;
        buttons.add(new GlassBtn("deck", deckX, y2, deckW, deckBtnH, Math.max(6, rMain - 2),
                "Open Command Deck", compact ? "" : totalMods() + " MODS · RSHIFT", false, IconKind.MODS, () -> {
            if (client != null) client.setScreen(new CrowModMenuScreen(this));
        }));

        // 3. Quick Utility Pair: Waypoints | HUD Editor
        int y3 = y2 + deckBtnH + rowGap;
        buttons.add(new GlassBtn("wp", deckX, y3, cardW, utilH, 7,
                "Waypoints", "", false, IconKind.PIN, () -> {
            if (client != null) client.setScreen(new CrowModMenuScreen(this, CrowModMenuScreen.Tab.WAYPOINTS));
        }));
        buttons.add(new GlassBtn("hud", deckX + cardW + cardGap, y3, cardW, utilH, 7,
                "HUD Editor", "", false, IconKind.HUD, () -> {
            if (client != null) client.setScreen(new HudEditorScreen());
        }));

        // Top-right compact controls (Close + Options + GUI Scale)
        int topBtnY = pad;
        int curX = width - pad;
        int closeSz = topH;
        curX -= closeSz;
        buttons.add(new GlassBtn("close", curX, topBtnY, closeSz, topH, 6, "", "", false, IconKind.CLOSE, () -> {
            if (client != null) client.scheduleStop();
        }));
        curX -= 5 + closeSz;
        buttons.add(new GlassBtn("opts", curX, topBtnY, closeSz, topH, 6, "", "", false, IconKind.OPTIONS, () -> {
            if (client != null) client.setScreen(new OptionsScreen(this, client.options));
        }));
        if (!compact) {
            int curScale = (client != null && client.options != null) ? client.options.getGuiScale().getValue() : 2;
            String scaleLbl = "GUI " + (curScale == 0 ? "Auto" : curScale);
            int sw = textRenderer.getWidth(scaleLbl) + 12;
            curX -= 5 + sw;
            buttons.add(new GlassBtn("guiscale", curX, topBtnY, sw, topH, 6, scaleLbl, "", false, IconKind.NONE, () -> {
                if (client != null && client.options != null) {
                    int s = client.options.getGuiScale().getValue();
                    int next = s == 2 ? 1 : (s == 1 ? 0 : 2);
                    client.options.getGuiScale().setValue(next);
                    client.options.write();
                    client.onResolutionChanged();
                }
            }));

            int bootW = textRenderer.getWidth("Boot") + 14;
            curX -= 5 + bootW;
            buttons.add(new GlassBtn("boot", curX, topBtnY, bootW, topH, 6, "Boot", "", false, IconKind.NONE, () -> {
                if (client != null) client.setScreen(new CrowBootScreen(this));
            }));

            int voiceW = textRenderer.getWidth("Voice") + 14;
            curX -= 5 + voiceW;
            buttons.add(new GlassBtn("voice", curX, topBtnY, voiceW, topH, 6, "Voice", "", false, IconKind.NONE, () -> {
                CrowClientMod.voiceEnabled = !CrowClientMod.voiceEnabled;
                CrowClientMod.saveConfig();
                if (CrowClientMod.voiceEnabled) CrowVoice.speak("Crow Client voice online", true);
                CrowClientMod.pushToast("Voice Announcer", CrowClientMod.voiceEnabled ? "ON" : "OFF", CrowClientMod.getAccentLight());
            }));
        }
        String user = AccountManager.getActiveUsername(client);
        String accLabel = compact ? textRenderer.trimToWidth(user, 56) : user;
        topAccW = Math.min(130, textRenderer.getWidth(accLabel) + 34);
        topAccH = topH;
        topAccX = curX - 6 - topAccW;
        topAccY = topBtnY;

        // Bottom-left Music Player (Now Playing)
        musicW = compact ? Math.min(190, width / 2 - pad) : Math.min(224, width - 260);
        musicH = botH;
        musicX = pad;
        musicY = botY;
        mBtnSz = compact ? 14 : 16;
        mBtnY = musicY + (musicH - mBtnSz) / 2;
        mNextX = musicX + musicW - mBtnSz - 6;
        mPlayX = mNextX - mBtnSz - 3;
        mPrevX = mPlayX - mBtnSz - 3;

        // Bottom-right Quick Rejoin + Profile Pill
        rejoinW = compact ? 0 : (width >= 600 ? 158 : 130);
        rejoinH = botH;
        rejoinX = width - rejoinW - pad;
        rejoinY = botY;

        String activeProf = CrowClientMod.MODULES != null ? CrowClientMod.MODULES.getActiveProfileName() : "Main";
        String profLbl = compact ? activeProf : activeProf + " · " + countEnabledMods() + " ON";
        profBtnH = botH;
        profBtnW = textRenderer.getWidth(profLbl) + 22;
        profBtnX = (rejoinW > 0 ? rejoinX - 6 : width - pad) - profBtnW;
        profBtnY = botY;
    }

    public static void drawWallpaperCover(DrawContext ctx, Identifier tex, int screenW, int screenH, boolean animate) {
        drawWallpaperCoverParallax(ctx, tex, screenW, screenH, animate, 0f, 0f);
    }

    public static void drawWallpaperCoverParallax(DrawContext ctx, Identifier tex, int screenW, int screenH, boolean animate, float offX, float offY) {
        double timeSec = animate ? (System.nanoTime() / 1_000_000_000.0) : 0.0;
        DrawHelper.drawAnimatedBackdrop(ctx, screenW, screenH, CrowClientMod.accentColor, timeSec);
    }

    @Override
    public void renderBackground(DrawContext ctx, int mouseX, int mouseY, float delta) {
        // Rendered inside render()
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        MediaTracker.ensureStarted();

        float targetPX = ((mouseX / (float) Math.max(1, width)) - 0.5f) * -12f;
        float targetPY = ((mouseY / (float) Math.max(1, height)) - 0.5f) * -8f;
        parallaxX += (targetPX - parallaxX) * 0.08f;
        parallaxY += (targetPY - parallaxY) * 0.08f;

        // 1. Animated obsidian aurora backdrop (1 OpenGL draw call, zero stutter!)
        drawWallpaperCoverParallax(ctx, HOME_BG, width, height, true, parallaxX, parallaxY);

        // 2. Ambient warm fireflies (batched into 1 draw call)
        double now = System.currentTimeMillis() / 1000.0;
        int fc = FIREFLIES.length;
        float[] fxs = new float[fc], fys = new float[fc], frs = new float[fc], crs = new float[fc];
        int[] fCols = new int[fc], cCols = new int[fc];
        for (int i = 0; i < fc; i++) {
            float[] f = FIREFLIES[i];
            float px = (f[0] + (float) Math.sin(now * f[2] + f[3]) * 0.025f) * width;
            float py = (f[1] + (float) Math.cos(now * f[2] * 0.8 + f[3]) * 0.03f) * height;
            float pulse = 0.35f + 0.65f * (0.5f + 0.5f * (float) Math.sin(now * 1.4 + f[3]));
            fxs[i] = px; fys[i] = py; frs[i] = 2.8f; crs[i] = 1.0f;
            fCols[i] = (Math.round(pulse * 42f) << 24) | 0xFFE39B;
            cCols[i] = (Math.round(pulse * 155f) << 24) | 0xFFF5D2;
        }
        DrawHelper.fillCirclesBatch(ctx, fxs, fys, frs, fCols, fc, 8);
        DrawHelper.fillCirclesBatch(ctx, fxs, fys, crs, cCols, fc, 6);

        // 2b. Optional drifting crow feathers
        if (CrowClientMod.ambientFeathers) {
            for (float[] ft : FEATHERS) {
                float fy = (float) (((ft[1] + now * ft[2]) % 1.15) - 0.08) * height;
                float fx = (ft[0] + (float) Math.sin(now * 0.65 + ft[4]) * 0.045f) * width;
                float angle = 0.5f + (float) Math.sin(now * 0.9 + ft[4]) * 0.45f;
                int alpha = Math.round((0.26f + 0.14f * (float) Math.sin(now + ft[4])) * 255f);
                DrawHelper.drawCrowFeather(ctx, fx, fy, ft[3], angle, (alpha << 24) | 0x101725);
            }
        }

        // 3. Soft vignette scrim so frosted glass & typography pop
        ctx.fillGradient(0, 0, width, height / 2, 0x5204070E, 0x00000000);
        ctx.fillGradient(0, height / 2, width, height, 0x00000000, 0x90020409);

        // 4. Center/Left Hero Logo + Title
        int floatOffset = compact ? 0 : (int) Math.round(Math.sin(now * 1.15) * 2.0);
        DrawHelper.drawCrowEmblem(ctx, logoCX, logoY + logoSize / 2f + floatOffset, logoSize, CrowClientMod.accentColor);

        String partA = "CROW ";
        String partB = "CLIENT";
        int totalTextW = textRenderer.getWidth(partA + partB);
        ctx.getMatrices().push();
        ctx.getMatrices().translate(logoCX, titleY, 0);
        ctx.getMatrices().scale(titleScale, titleScale, 1f);
        ctx.drawText(textRenderer, partA, -totalTextW / 2, 0, 0xFFFFFFFF, true);
        ctx.drawText(textRenderer, partB, -totalTextW / 2 + textRenderer.getWidth(partA), 0, CrowClientMod.getAccentLight(), true);
        ctx.getMatrices().pop();

        if (!compact) {
            String ver = client != null ? client.getGameVersion() : "1.21.4";
            String kicker = totalMods() + " MODULES  ·  FABRIC " + ver;
            int kw = textRenderer.getWidth(kicker);
            ctx.drawText(textRenderer, kicker, logoCX - kw / 2, kickerY, 0xB8C7DDF0, true);
        }

        // 5. Render Deck & Top Buttons
        for (GlassBtn b : buttons) {
            boolean hovered = !profilePopupOpen && b.contains(mouseX, mouseY);
            float t = hoverMap.getOrDefault(b.key, 0f);
            t += ((hovered ? 1f : 0f) - t) * 0.22f;
            hoverMap.put(b.key, t);

            int drawY = b.y - (b.isCard && hovered ? 1 : 0);
            if (b.isCard) {
                int fill = DrawHelper.lerpColor(CrowClientMod.panelBg(0x090E18), 0xCC162238, t);
                int border = DrawHelper.lerpColor(0x40FFFFFF, CrowClientMod.getAccentLight(), t);
                DrawHelper.drawGlassCard(ctx, b.x, drawY, b.w, b.h, b.r, fill, border);

                int sockSz = compact ? 20 : 26;
                int sockX = b.x + (compact ? 7 : 10);
                int sockY = drawY + (b.h - sockSz) / 2;
                int sockFill = DrawHelper.lerpColor(CrowClientMod.accentWithAlpha(60), CrowClientMod.accentWithAlpha(165), t);
                int sockBd = DrawHelper.lerpColor(CrowClientMod.accentWithAlpha(130), CrowClientMod.getAccentLight(), t);
                DrawHelper.drawGlassCard(ctx, sockX, sockY, sockSz, sockSz, 7, sockFill, sockBd);

                int icx = sockX + sockSz / 2;
                int icy = sockY + sockSz / 2;
                if (b.icon == IconKind.WORLD) DrawHelper.drawIconCube(ctx, icx, icy, CrowClientMod.getAccentLight());
                else if (b.icon == IconKind.SERVER) DrawHelper.drawIconGlobe(ctx, icx, icy, CrowClientMod.getAccentLight());

                int tx = sockX + sockSz + 8;
                if (compact || b.subtitle.isEmpty()) {
                    ctx.drawText(textRenderer, b.label, tx, drawY + (b.h - 8) / 2 + 1, 0xFFFFFFFF, true);
                } else {
                    ctx.drawText(textRenderer, b.label, tx, drawY + b.h / 2 - 9, 0xFFFFFFFF, true);
                    ctx.drawText(textRenderer, textRenderer.trimToWidth(b.subtitle, b.w - (tx - b.x) - 14), tx, drawY + b.h / 2 + 2, 0xFF9EB0CC, false);
                }
                ctx.drawText(textRenderer, ">", b.x + b.w - 11, drawY + (b.h - 8) / 2 + 1,
                        DrawHelper.lerpColor(0x66FFFFFF, CrowClientMod.getAccentLight(), t), true);
            } else if ("deck".equals(b.key)) {
                int fill = DrawHelper.lerpColor(CrowClientMod.accentWithAlpha(224), CrowClientMod.accentWithAlpha(252), t);
                int border = DrawHelper.lerpColor(CrowClientMod.getAccentLight(), 0xFFFFFFFF, t);
                DrawHelper.drawGlassCard(ctx, b.x, drawY, b.w, b.h, b.r, fill, border);
                int lw = textRenderer.getWidth(b.label);
                int subW = b.subtitle.isEmpty() ? 0 : textRenderer.getWidth("  ·  " + b.subtitle);
                int startX = b.x + (b.w - (lw + subW + 15)) / 2;
                DrawHelper.drawIconSliders(ctx, startX + 5, drawY + b.h / 2, 0xFFFFFFFF);
                ctx.drawText(textRenderer, b.label, startX + 15, drawY + (b.h - 8) / 2 + 1, 0xFFFFFFFF, true);
                if (subW > 0) {
                    ctx.drawText(textRenderer, "  ·  " + b.subtitle, startX + 15 + lw, drawY + (b.h - 8) / 2 + 1, 0xDDE8F4FF, false);
                }
            } else if ("wp".equals(b.key) || "hud".equals(b.key)) {
                int fill = DrawHelper.lerpColor(CrowClientMod.panelBg(0x070B14), 0xB8141E32, t);
                int border = DrawHelper.lerpColor(0x32FFFFFF, 0x70FFFFFF, t);
                DrawHelper.drawGlassCard(ctx, b.x, drawY, b.w, b.h, b.r, fill, border);
                int lw = textRenderer.getWidth(b.label);
                int sx = b.x + (b.w - (lw + 15)) / 2;
                if (b.icon == IconKind.PIN) DrawHelper.drawIconPin(ctx, sx + 5, drawY + b.h / 2, CrowClientMod.getAccentLight());
                else DrawHelper.drawIconGrid(ctx, sx + 5, drawY + b.h / 2, CrowClientMod.getAccentLight());
                ctx.drawText(textRenderer, b.label, sx + 15, drawY + (b.h - 8) / 2 + 1, 0xFFE2E8F0, true);
            } else {
                boolean isVoiceOn = "voice".equals(b.key) && CrowClientMod.voiceEnabled;
                int baseFill = isVoiceOn ? CrowClientMod.accentWithAlpha(110) : CrowClientMod.panelBg(0x070B14);
                int fill = DrawHelper.lerpColor(baseFill, "close".equals(b.key) ? 0xD8B02E49 : 0xB8182334, t);
                int border = DrawHelper.lerpColor(isVoiceOn ? CrowClientMod.getAccentLight() : 0x36FFFFFF, 0x88FFFFFF, t);
                DrawHelper.drawGlassCard(ctx, b.x, b.y, b.w, b.h, b.r, fill, border);
                if (b.icon == IconKind.CLOSE) DrawHelper.drawIconClose(ctx, b.x + b.w / 2, b.y + b.h / 2, 0xFFFFFFFF);
                else if (b.icon == IconKind.OPTIONS) DrawHelper.drawIconGear(ctx, b.x + b.w / 2, b.y + b.h / 2, 0xFFDCE7F7);
                else ctx.drawCenteredTextWithShadow(textRenderer, b.label, b.x + b.w / 2, b.y + (b.h - 8) / 2 + 1,
                        isVoiceOn ? CrowClientMod.getAccentLight() : 0xFFE2E8F0);
            }
        }

        // 6. Top-left Telemetry Pill (live dot + clock + FPS + ms/MENU)
        int fps = client != null ? client.getCurrentFps() : 0;
        String clock = LocalTime.now().format(CLOCK_FMT);
        int tx = compact ? 8 : 12;
        int ty = compact ? 8 : 12;
        int tmH = compact ? 18 : 22;
        String fpsPart = fps + " FPS";
        String pingPart = (client != null && client.getNetworkHandler() != null) ? "LIVE" : "MENU";
        String topMeta = compact ? clock : clock + "  |  " + fpsPart + "  |  " + pingPart;
        int tmW = textRenderer.getWidth(topMeta) + 24;
        DrawHelper.drawGlassCard(ctx, tx, ty, tmW, tmH, 7, CrowClientMod.panelBg(0x070B14), 0x36FFFFFF);
        DrawHelper.fillCircle(ctx, tx + 8, ty + tmH * 0.5f, 2.2f, 0xFF34D399);
        int curTX = tx + 15;
        int tTextY = ty + (tmH - 8) / 2 + 1;
        if (compact) {
            ctx.drawText(textRenderer, clock, curTX, tTextY, 0xFFE8F1FC, true);
        } else {
            ctx.drawText(textRenderer, clock + "  |  ", curTX, tTextY, 0xFFE8F1FC, true);
            curTX += textRenderer.getWidth(clock + "  |  ");
            ctx.drawText(textRenderer, fpsPart, curTX, tTextY, 0xFF7CF0BA, true);
            curTX += textRenderer.getWidth(fpsPart);
            ctx.drawText(textRenderer, "  |  ", curTX, tTextY, 0x44FFFFFF, false);
            curTX += textRenderer.getWidth("  |  ");
            ctx.drawText(textRenderer, pingPart, curTX, tTextY, 0xFF38BDF8, true);
        }

        // 7. Top-right Account Switcher Pill
        String user = AccountManager.getActiveUsername(client);
        boolean accHov = !profilePopupOpen && inRect(mouseX, mouseY, topAccX, topAccY, topAccW, topAccH);
        DrawHelper.drawGlassCard(ctx, topAccX, topAccY, topAccW, topAccH, 7,
                accHov ? 0xC816243B : CrowClientMod.panelBg(0x070B14),
                accHov ? CrowClientMod.getAccentLight() : 0x38FFFFFF);
        int av = Math.max(11, topAccH - 7);
        DrawHelper.drawPlayerAvatar(ctx, user, topAccX + 4, topAccY + (topAccH - av) / 2, av);
        ctx.drawText(textRenderer, textRenderer.trimToWidth(user, topAccW - av - 16),
                topAccX + av + 8, topAccY + (topAccH - 8) / 2 + 1, 0xFFF1F5F9, true);

        // 8. RIGHT SIDE: Skin Viewer Card (username ON TOP!) + Discord Playing Card
        if (showRightRail) {
            renderRightRail(ctx, user, mouseX, mouseY, now);
        }

        // 9. BOTTOM-LEFT: Now Playing Music Player Card
        renderMusicPlayer(ctx, mouseX, mouseY, now);

        // 10. BOTTOM-RIGHT: Profile Chip + Quick Rejoin Server Card
        renderBottomRight(ctx, mouseX, mouseY);

        // 11. Profile & Theme Changer Popup
        if (profilePopupOpen) {
            renderProfilePopup(ctx, mouseX, mouseY);
        }

        // 12. Toasts
        HudRenderer.renderToasts(ctx, client);
    }

    private void renderRightRail(DrawContext ctx, String user, int mouseX, int mouseY, double now) {
        // ---- Skin Viewer Card (Username on top!) ----
        boolean skinHov = !profilePopupOpen && inRect(mouseX, mouseY, rightX, skinCardY, rightW, skinCardH);
        DrawHelper.drawGlassCard(ctx, rightX, skinCardY, rightW, skinCardH, 12,
                skinHov ? 0xD80A1120 : 0xC8070C17,
                skinHov ? CrowClientMod.accentWithAlpha(185) : 0x3AFFFFFF);

        // Top row: Username + Switch button
        ctx.drawText(textRenderer, textRenderer.trimToWidth(user, rightW - switchBtnW - 18),
                rightX + 8, skinCardY + 9, 0xFFFFFFFF, true);

        boolean swHov = !profilePopupOpen && inRect(mouseX, mouseY, switchBtnX, switchBtnY, switchBtnW, switchBtnH);
        DrawHelper.drawGlassCard(ctx, switchBtnX, switchBtnY, switchBtnW, switchBtnH, 5,
                swHov ? CrowClientMod.accentWithAlpha(200) : 0x22FFFFFF,
                swHov ? CrowClientMod.getAccentLight() : 0x36FFFFFF);
        ctx.drawCenteredTextWithShadow(textRenderer, "Switch", switchBtnX + switchBtnW / 2, switchBtnY + 3, 0xFFFFFFFF);

        // Divider below header
        ctx.fill(rightX + 8, skinCardY + 24, rightX + rightW - 8, skinCardY + 25, 0x1EFFFFFF);

        // Stylized Player Character (click to cycle outfits!)
        float bob = (float) Math.sin(now * 1.8) * 1.6f;
        float charScale = skinCardH >= 132 ? 1.25f : 0.96f;
        float charCX = rightX + rightW * 0.5f;
        float charCY = skinCardY + 28 + (skinCardH - 46) * 0.52f + bob;
        DrawHelper.drawSkinCharacter(ctx, charCX, charCY, charScale, CrowClientMod.skinStyle, CrowClientMod.accentColor);

        // Bottom pill inside Skin Card: Outfit & Profile
        String styleName = CrowClientMod.skinStyle.toUpperCase(Locale.ROOT);
        String activeProf = CrowClientMod.MODULES != null ? CrowClientMod.MODULES.getActiveProfileName() : "Main";
        String footer = styleName + " · " + activeProf;
        ctx.drawCenteredTextWithShadow(textRenderer, textRenderer.trimToWidth(footer, rightW - 14),
                rightX + rightW / 2, skinCardY + skinCardH - 13, CrowClientMod.getAccentLight());

        // ---- Discord Rich Presence (Playing) Card ----
        boolean dOn = CrowClientMod.discordRpc;
        boolean dHov = !profilePopupOpen && inRect(mouseX, mouseY, rightX, discordCardY, rightW, discordCardH);
        int dBg = dOn ? (dHov ? 0xE60F1528 : 0xD80B0F1E) : 0x9C070B14;
        int dBd = dOn ? (dHov ? 0xFF7289DA : 0x8C5865F2) : 0x26FFFFFF;
        DrawHelper.drawGlassCard(ctx, rightX, discordCardY, rightW, discordCardH, 10, dBg, dBd);

        // Header label + live IPC dot (green=connected, amber=waiting/needs App ID, gray=hidden)
        boolean dLive = DiscordRpc.isConnected();
        String dStatus = DiscordRpc.getStatus();
        int dotCol = !dOn ? 0xFF64748B : (dLive ? 0xFF3BA55D : 0xFFFBBF24);
        ctx.drawText(textRenderer, dOn ? "DISCORD · PLAYING" : "DISCORD · HIDDEN",
                rightX + 8, discordCardY + 6, dOn ? 0xFF8EA1FF : 0xFF64748B, false);
        DrawHelper.fillCircle(ctx, rightX + rightW - 10, discordCardY + 9.5f, 2.4f, dotCol);

        // Mini Crow icon box + game details + live elapsed timer / IPC state
        int boxSz = 24;
        DrawHelper.drawGlassCard(ctx, rightX + 8, discordCardY + 19, boxSz, boxSz, 6, 0xFF101828, 0x2EFFFFFF);
        DrawHelper.drawCrowEmblem(ctx, rightX + 8 + boxSz * 0.5f, discordCardY + 19 + boxSz * 0.5f, 16f, CrowClientMod.accentColor);

        int dtx = rightX + 37;
        int maxDW = rightW - 44;
        long sec = Math.max(0L, (System.currentTimeMillis() - CrowClientMod.sessionStartMs) / 1000L);
        String elapsed = String.format(Locale.US, "%02d:%02d", sec / 60L, sec % 60L);
        String bottomLine = (!dOn || dLive) ? (elapsed + " elapsed") : dStatus;
        ctx.drawText(textRenderer, textRenderer.trimToWidth("Crow Client 1.21.4", maxDW), dtx, discordCardY + 19, 0xFFFFFFFF, true);
        ctx.drawText(textRenderer, textRenderer.trimToWidth(countEnabledMods() + " mods ON · Menu", maxDW), dtx, discordCardY + 29, 0xFF9EB0CC, false);
        ctx.drawText(textRenderer, textRenderer.trimToWidth(bottomLine, maxDW), dtx, discordCardY + 39, dLive ? 0xFF7CF0BA : 0xFF7C8EA8, false);
    }

    private void renderMusicPlayer(DrawContext ctx, int mouseX, int mouseY, double now) {
        int srcCol = MediaTracker.getSourceColor();
        boolean isPlaying = MediaTracker.isDisplayPlaying();
        DrawHelper.drawGlassCard(ctx, musicX, musicY, musicW, musicH, 10, 0xD4070B14, 0x38FFFFFF);

        // Album / equalizer box
        int eqSz = musicH - 10;
        int eqX = musicX + 5;
        int eqY = musicY + 5;
        DrawHelper.drawGlassCard(ctx, eqX, eqY, eqSz, eqSz, 6,
                (0x36 << 24) | (srcCol & 0x00FFFFFF),
                (0x88 << 24) | (srcCol & 0x00FFFFFF));
        for (int i = 0; i < 4; i++) {
            int maxH = Math.max(4, eqSz - 8);
            int bh = isPlaying ? Math.max(3, Math.round((float) (Math.abs(Math.sin(now * 5.2 + i * 1.15)) * maxH))) : 3;
            DrawHelper.fillRounded(ctx, eqX + 4 + i * 4, eqY + eqSz - 4 - bh, 2, bh, 1, srcCol);
        }

        // Title + Source · Artist + Progress bar
        int tx = eqX + eqSz + 7;
        int maxTW = Math.max(40, mPrevX - tx - 5);
        ctx.drawText(textRenderer, textRenderer.trimToWidth(MediaTracker.getDisplayTitle(), maxTW), tx, musicY + 5, 0xFFFFFFFF, true);
        String sub = MediaTracker.getDisplaySource() + " · " + MediaTracker.getDisplayArtist();
        ctx.drawText(textRenderer, textRenderer.trimToWidth(sub, maxTW), tx, musicY + 16, 0xFF9EB0CC, false);

        int barY = musicY + musicH - 7;
        int barW = Math.max(24, mPrevX - tx - 6);
        DrawHelper.fillRounded(ctx, tx, barY, barW, 2, 1, 0x26FFFFFF);
        DrawHelper.fillRounded(ctx, tx, barY, Math.max(3, Math.round(barW * MediaTracker.getDisplayProgress())), 2, 1, srcCol);

        // Prev / Play-Pause / Next buttons
        boolean hPrev = !profilePopupOpen && inRect(mouseX, mouseY, mPrevX, mBtnY, mBtnSz, mBtnSz);
        boolean hPlay = !profilePopupOpen && inRect(mouseX, mouseY, mPlayX, mBtnY, mBtnSz, mBtnSz);
        boolean hNext = !profilePopupOpen && inRect(mouseX, mouseY, mNextX, mBtnY, mBtnSz, mBtnSz);

        DrawHelper.fillRounded(ctx, mPrevX, mBtnY, mBtnSz, mBtnSz, 4, hPrev ? 0x3AFFFFFF : 0x16FFFFFF);
        DrawHelper.drawIconPrev(ctx, mPrevX + mBtnSz * 0.5f, mBtnY + mBtnSz * 0.5f, 0xFFFFFFFF);

        DrawHelper.fillRounded(ctx, mPlayX, mBtnY, mBtnSz, mBtnSz, 4, hPlay ? 0xFFFFFFFF : srcCol);
        int playFg = hPlay ? 0xFF070B14 : 0xFFFFFFFF;
        if (isPlaying) DrawHelper.drawIconPause(ctx, mPlayX + mBtnSz * 0.5f, mBtnY + mBtnSz * 0.5f, playFg);
        else DrawHelper.drawIconPlay(ctx, mPlayX + mBtnSz * 0.5f + 0.5f, mBtnY + mBtnSz * 0.5f, playFg);

        DrawHelper.fillRounded(ctx, mNextX, mBtnY, mBtnSz, mBtnSz, 4, hNext ? 0x3AFFFFFF : 0x16FFFFFF);
        DrawHelper.drawIconNext(ctx, mNextX + mBtnSz * 0.5f, mBtnY + mBtnSz * 0.5f, 0xFFFFFFFF);
    }

    private void renderBottomRight(DrawContext ctx, int mouseX, int mouseY) {
        // Profile chip (opens profile & accent theme popup)
        String activeProf = CrowClientMod.MODULES != null ? CrowClientMod.MODULES.getActiveProfileName() : "Main";
        String profLbl = compact ? activeProf : activeProf + " · " + countEnabledMods() + " ON";
        boolean profHov = !profilePopupOpen && inRect(mouseX, mouseY, profBtnX, profBtnY, profBtnW, profBtnH);
        DrawHelper.drawGlassCard(ctx, profBtnX, profBtnY, profBtnW, profBtnH, 9,
                profHov || profilePopupOpen ? 0xCC16243B : 0xD0070B14,
                profHov || profilePopupOpen ? CrowClientMod.getAccentLight() : 0x34FFFFFF);
        ctx.drawCenteredTextWithShadow(textRenderer, profLbl, profBtnX + profBtnW / 2, profBtnY + (profBtnH - 8) / 2 + 1, 0xFFE6EEF9);

        // Quick Rejoin Server Card
        if (rejoinW > 0) {
            boolean hasLast = CrowClientMod.lastServerAddress != null && !CrowClientMod.lastServerAddress.isEmpty();
            String title = hasLast ? CrowClientMod.lastServerName : "Quick Join";
            String sub = hasLast ? CrowClientMod.lastServerAddress : "Open multiplayer";
            boolean rHov = !profilePopupOpen && inRect(mouseX, mouseY, rejoinX, rejoinY, rejoinW, rejoinH);
            DrawHelper.drawGlassCard(ctx, rejoinX, rejoinY, rejoinW, rejoinH, 9,
                    rHov ? CrowClientMod.accentWithAlpha(182) : 0xD0070B14,
                    rHov ? CrowClientMod.getAccentLight() : CrowClientMod.accentWithAlpha(125));
            DrawHelper.fillCircle(ctx, rejoinX + 10, rejoinY + rejoinH * 0.5f, 2.5f, 0xFF34D399);
            int maxW = rejoinW - 54;
            ctx.drawText(textRenderer, textRenderer.trimToWidth(title, maxW), rejoinX + 18, rejoinY + rejoinH / 2 - 9, 0xFFFFFFFF, true);
            ctx.drawText(textRenderer, textRenderer.trimToWidth(sub, maxW), rejoinX + 18, rejoinY + rejoinH / 2 + 2, 0xFF9EB0CC, false);
            // 4-bar crisp signal indicator
            int sigX = rejoinX + rejoinW - 28;
            int sigBaseY = rejoinY + rejoinH / 2 + 5;
            for (int i = 0; i < 4; i++) {
                int bh = 3 + i * 2;
                ctx.fill(sigX + i * 4, sigBaseY - bh, sigX + i * 4 + 2, sigBaseY, hasLast ? 0xFF34D399 : 0xFF38BDF8);
            }
            ctx.drawText(textRenderer, ">", rejoinX + rejoinW - 10, rejoinY + (rejoinH - 8) / 2 + 1, CrowClientMod.getAccentLight(), true);
        }
    }

    private int[] getPopupBounds() {
        List<ModuleProfile> profiles = CrowClientMod.MODULES.getProfiles();
        int rowH = 21;
        int pw = 178;
        int ph = 24 + profiles.size() * (rowH + 3) + 26 + 26;
        int px = Math.min(width - pw - 8, Math.max(8, profBtnX + profBtnW - pw));
        int py = Math.max(8, profBtnY - ph - 6);
        return new int[]{ px, py, pw, ph, rowH };
    }

    private void renderProfilePopup(DrawContext ctx, int mouseX, int mouseY) {
        int[] b = getPopupBounds();
        int px = b[0], py = b[1], pw = b[2], ph = b[3], rowH = b[4];
        DrawHelper.drawGlassCard(ctx, px, py, pw, ph, 10, 0xF0090E18, 0x66FFFFFF);
        ctx.drawText(textRenderer, "HUD PROFILES", px + 10, py + 9, CrowClientMod.getAccentLight(), true);

        int ry = py + 22;
        String active = CrowClientMod.MODULES.getActiveProfileName();
        for (ModuleProfile p : CrowClientMod.MODULES.getProfiles()) {
            boolean isSel = p.name.equals(active);
            boolean hov = inRect(mouseX, mouseY, px + 6, ry, pw - 12, rowH);
            DrawHelper.drawGlassCard(ctx, px + 6, ry, pw - 12, rowH, 6,
                    isSel ? CrowClientMod.accentWithAlpha(225) : (hov ? 0x33FFFFFF : 0x12FFFFFF),
                    isSel ? CrowClientMod.getAccentLight() : 0x20FFFFFF);
            ctx.drawText(textRenderer, p.name, px + 12, ry + 6, 0xFFFFFFFF, true);
            if (isSel) ctx.drawText(textRenderer, "ON", px + pw - 24, ry + 6, 0xFFE3F2FF, true);
            ry += rowH + 3;
        }

        boolean addHov = inRect(mouseX, mouseY, px + 6, ry + 2, pw - 12, 19);
        DrawHelper.drawGlassCard(ctx, px + 6, ry + 2, pw - 12, 19, 6, addHov ? 0x38FFFFFF : 0x1CFFFFFF, 0x36FFFFFF);
        ctx.drawCenteredTextWithShadow(textRenderer, "+ New Profile", px + pw / 2, ry + 7, 0xFFDDE7F7);

        int themeY = ry + 26;
        ctx.fill(px + 8, themeY - 2, px + pw - 8, themeY - 1, 0x1FFFFFFF);
        ctx.drawText(textRenderer, "THEME", px + 10, themeY + 6, 0xFF9EB0CC, true);
        int swSz = 12, swGap = 5;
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
        if (button != 0) return super.mouseClicked(mouseX, mouseY, button);

        if (profilePopupOpen) {
            int[] b = getPopupBounds();
            int px = b[0], py = b[1], pw = b[2], rowH = b[4];
            int ry = py + 22;
            for (ModuleProfile p : CrowClientMod.MODULES.getProfiles()) {
                if (inRect(mouseX, mouseY, px + 6, ry, pw - 12, rowH)) {
                    CrowClientMod.MODULES.switchProfile(p.name);
                    CrowClientMod.saveConfig();
                    CrowClientMod.playUiClick(1.06f);
                    CrowClientMod.pushToast("HUD Profile", p.name, CrowClientMod.getAccentLight());
                    profilePopupOpen = false;
                    return true;
                }
                ry += rowH + 3;
            }
            if (inRect(mouseX, mouseY, px + 6, ry + 2, pw - 12, 19)) {
                String newName = "Custom " + (CrowClientMod.MODULES.getProfiles().size() + 1);
                CrowClientMod.MODULES.saveAsNewProfile(newName);
                CrowClientMod.saveConfig();
                CrowClientMod.playUiClick(1.1f);
                CrowClientMod.pushToast("Profile Saved", newName, CrowClientMod.getAccentLight());
                return true;
            }
            int themeY = ry + 26;
            int swSz = 12, swGap = 5;
            int swStartX = px + pw - 10 - (CrowClientMod.ACCENT_PRESETS.length * swSz + (CrowClientMod.ACCENT_PRESETS.length - 1) * swGap);
            for (int i = 0; i < CrowClientMod.ACCENT_PRESETS.length; i++) {
                int sx = swStartX + i * (swSz + swGap);
                int sy = themeY + 4;
                if (inRect(mouseX, mouseY, sx - 2, sy - 2, swSz + 4, swSz + 4)) {
                    CrowClientMod.accentColor = CrowClientMod.ACCENT_PRESETS[i];
                    CrowClientMod.saveConfig();
                    CrowClientMod.playUiClick(1.08f);
                    CrowClientMod.pushToast("Theme Updated", CrowClientMod.ACCENT_NAMES[i], CrowClientMod.getAccentLight());
                    return true;
                }
            }
            if (!inRect(mouseX, mouseY, profBtnX, profBtnY, profBtnW, profBtnH)) {
                profilePopupOpen = false;
                return true;
            }
        }

        // Top-right Account Switcher
        if (inRect(mouseX, mouseY, topAccX, topAccY, topAccW, topAccH)) {
            CrowClientMod.playUiClick(1.06f);
            if (client != null) client.setScreen(new CrowAccountScreen(this));
            return true;
        }

        // Right-side Skin Card & Discord Card
        if (showRightRail) {
            if (inRect(mouseX, mouseY, switchBtnX, switchBtnY, switchBtnW, switchBtnH)) {
                CrowClientMod.playUiClick(1.08f);
                if (client != null) client.setScreen(new CrowAccountScreen(this));
                return true;
            }
            if (inRect(mouseX, mouseY, rightX, skinCardY, rightW, skinCardH)) {
                int idx = 0;
                for (int i = 0; i < SKIN_STYLES.length; i++) {
                    if (SKIN_STYLES[i].equalsIgnoreCase(CrowClientMod.skinStyle)) { idx = i; break; }
                }
                CrowClientMod.skinStyle = SKIN_STYLES[(idx + 1) % SKIN_STYLES.length];
                CrowClientMod.saveConfig();
                CrowClientMod.playUiClick(1.12f);
                CrowClientMod.pushToast("Skin Style", CrowClientMod.skinStyle.toUpperCase(Locale.ROOT), CrowClientMod.getAccentLight());
                return true;
            }
            if (inRect(mouseX, mouseY, rightX, discordCardY, rightW, discordCardH)) {
                CrowClientMod.discordRpc = !CrowClientMod.discordRpc;
                DiscordRpc.requestUpdate();
                CrowClientMod.saveConfig();
                CrowClientMod.playUiClick(CrowClientMod.discordRpc ? 1.12f : 0.9f);
                String msg = !CrowClientMod.discordRpc ? "Hidden"
                        : (DiscordRpc.hasValidAppId() ? "Showing Play status" : "Set App ID in Settings");
                CrowClientMod.pushToast("Discord Presence", msg, 0xFF5865F2);
                return true;
            }
        }

        // Bottom-left Music Player controls
        if (inRect(mouseX, mouseY, mPrevX, mBtnY, mBtnSz, mBtnSz)) {
            MediaTracker.prevTrack();
            CrowClientMod.playUiClick(0.95f);
            return true;
        }
        if (inRect(mouseX, mouseY, mPlayX, mBtnY, mBtnSz, mBtnSz)) {
            MediaTracker.togglePlayPause();
            CrowClientMod.playUiClick(1.06f);
            return true;
        }
        if (inRect(mouseX, mouseY, mNextX, mBtnY, mBtnSz, mBtnSz)) {
            MediaTracker.nextTrack();
            CrowClientMod.playUiClick(1.1f);
            return true;
        }

        // Bottom-right Profile Chip
        if (inRect(mouseX, mouseY, profBtnX, profBtnY, profBtnW, profBtnH)) {
            profilePopupOpen = !profilePopupOpen;
            CrowClientMod.playUiClick(1.05f);
            return true;
        }

        // Bottom-right Quick Rejoin Server Card
        if (rejoinW > 0 && inRect(mouseX, mouseY, rejoinX, rejoinY, rejoinW, rejoinH)) {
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
                CrowClientMod.playUiClick(1.04f);
                btn.action.run();
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    private static boolean inRect(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx <= x + w && my >= y && my <= y + h;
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
