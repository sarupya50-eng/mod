package com.crowclient.reconnect;

import com.crowclient.CrowClientMod;
import com.crowclient.account.CrowAccountScreen;
import com.crowclient.gui.screens.CrowTitleScreen;
import com.crowclient.hud.HudRenderer;
import com.crowclient.render.DrawHelper;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.multiplayer.ConnectScreen;
import net.minecraft.client.gui.screen.multiplayer.MultiplayerScreen;
import net.minecraft.client.network.ServerAddress;
import net.minecraft.client.network.ServerInfo;
import net.minecraft.network.DisconnectionInfo;
import net.minecraft.text.OrderedText;
import net.minecraft.text.Text;

import java.util.List;

/**
 * Crow Client v4.2 — Frosted-glass Auto Reconnect & Timeout Screen.
 * Shows live countdown, progress bar, delay pills, Pause/Resume, Switch Account, and Reconnect Now.
 */
public class CrowDisconnectedScreen extends Screen {
    private final Screen parent;
    private final Text reasonTitle;
    private final Text reasonBody;

    private boolean paused = false;
    private long enteredMs;
    private long elapsedPausedMs = 0L;
    private long pauseStartMs = 0L;

    private int px, py, pw, ph;
    private int recX, recY, recW, recH;
    private int pauseX, pauseY, pauseW, pauseH;
    private int accX, accY, accW, accH;
    private int backX, backY, backW, backH;
    private int toggleX, toggleY, toggleW, toggleH;
    private int delayY, delayStartX, delayBtnW, delayBtnH, delayGap;

    public CrowDisconnectedScreen(Screen parent, Text title, DisconnectionInfo info) {
        super(title != null ? title : Text.literal("Disconnected"));
        this.parent = parent;
        this.reasonTitle = title != null ? title : Text.literal("Disconnected");
        this.reasonBody = (info != null && info.reason() != null)
                ? info.reason()
                : Text.literal("Connection timed out");
        this.enteredMs = System.currentTimeMillis();
        CrowClientMod.lastDisconnectReason = this.reasonBody.getString();
    }

    private boolean hasServer() {
        return CrowClientMod.lastServerAddress != null && !CrowClientMod.lastServerAddress.isEmpty();
    }

    private void computeLayout() {
        boolean compact = width < 460 || height < 280;
        pw = Math.min(compact ? 320 : 392, width - 28);
        ph = Math.min(compact ? 218 : 254, height - 24);
        px = (width - pw) / 2;
        py = (height - ph) / 2;

        int pad = compact ? 12 : 18;
        int innerW = pw - pad * 2;
        int btnH = compact ? 22 : 26;
        int rowGap = compact ? 6 : 8;

        backH = compact ? 20 : 22;
        backW = (innerW - rowGap) / 2;
        accW = backW;
        accH = backH;
        backY = py + ph - backH - (compact ? 12 : 14);
        accX = px + pad;
        accY = backY;
        backX = accX + accW + rowGap;

        recH = btnH;
        pauseH = btnH;
        recW = Math.round(innerW * 0.62f);
        pauseW = innerW - recW - rowGap;
        recX = px + pad;
        recY = backY - recH - rowGap;
        pauseX = recX + recW + rowGap;
        pauseY = recY;

        delayBtnH = compact ? 17 : 19;
        delayBtnW = compact ? 28 : 34;
        delayGap = 4;
        delayY = recY - delayBtnH - (compact ? 10 : 12);
        delayStartX = px + pad + (compact ? 42 : 52);

        toggleW = compact ? 58 : 74;
        toggleH = delayBtnH;
        toggleX = px + pw - pad - toggleW;
        toggleY = delayY;
    }

    @Override
    protected void init() {
        computeLayout();
    }

    private long getElapsedMs() {
        long now = System.currentTimeMillis();
        if (paused) {
            return Math.max(0L, pauseStartMs - enteredMs - elapsedPausedMs);
        }
        return Math.max(0L, now - enteredMs - elapsedPausedMs);
    }

    private void resetTimer() {
        enteredMs = System.currentTimeMillis();
        elapsedPausedMs = 0L;
        if (paused) pauseStartMs = enteredMs;
    }

    private void triggerReconnect() {
        if (client == null || !hasServer()) return;
        CrowClientMod.reconnectAttempts++;
        CrowClientMod.playUiClick(1.1f);
        try {
            ServerAddress addr = ServerAddress.parse(CrowClientMod.lastServerAddress);
            String name = (CrowClientMod.lastServerName == null || CrowClientMod.lastServerName.isEmpty())
                    ? CrowClientMod.lastServerAddress
                    : CrowClientMod.lastServerName;
            ServerInfo info = new ServerInfo(name, CrowClientMod.lastServerAddress, ServerInfo.ServerType.OTHER);
            Screen targetParent = parent != null ? parent : new MultiplayerScreen(new CrowTitleScreen());
            ConnectScreen.connect(targetParent, client, addr, info, false, null);
        } catch (Throwable ignored) {
            client.setScreen(parent != null ? parent : new CrowTitleScreen());
        }
    }

    @Override
    public void tick() {
        if (!CrowClientMod.autoReconnect || paused || !hasServer()) return;
        if (ReconnectPolicy.isAttemptCapped()) return;
        if (getElapsedMs() >= ReconnectPolicy.getTargetDelayMs()) {
            triggerReconnect();
        }
    }

    @Override
    public void renderBackground(DrawContext ctx, int mouseX, int mouseY, float delta) {
        // Explicit blurred background rendered once inside render()
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        CrowTitleScreen.drawWallpaperCover(ctx, CrowTitleScreen.HOME_BG_BLUR, width, height, true);
        ctx.fill(0, 0, width, height, 0x7A04070D);

        boolean compact = width < 460 || height < 280;
        int pad = compact ? 12 : 18;
        int innerW = pw - pad * 2;
        int r = Math.min(14, CrowClientMod.cornerRadius);
        DrawHelper.drawGlassCard(ctx, px, py, pw, ph, r, CrowClientMod.panelBg(0x090D16), 0x5CFFFFFF);

        // Status accent header bar
        boolean isTimeout = ReconnectPolicy.isTimeoutReason(reasonBody.getString());
        int statusCol = isTimeout ? 0xFFFFB636 : 0xFFFF5E7E;
        String statusTag = isTimeout ? "CONNECTION TIMED OUT" : "DISCONNECTED";
        DrawHelper.fillRounded(ctx, px + pad, py + (compact ? 11 : 15), 4, compact ? 18 : 22, 2, statusCol);
        ctx.drawText(textRenderer, statusTag, px + pad + 10, py + (compact ? 11 : 15), statusCol, true);

        String serverTxt = hasServer()
                ? CrowClientMod.lastServerName + "  ·  " + CrowClientMod.lastServerAddress
                : reasonTitle.getString();
        ctx.drawText(textRenderer, textRenderer.trimToWidth(serverTxt, innerW - 14),
                px + pad + 10, py + (compact ? 22 : 27), 0xFFE2E8F0, true);

        // Reason box
        int boxY = py + (compact ? 38 : 48);
        int boxH = compact ? 42 : 52;
        DrawHelper.drawGlassCard(ctx, px + pad, boxY, innerW, boxH, 8, 0x7A05080F, 0x24FFFFFF);
        List<OrderedText> lines = textRenderer.wrapLines(reasonBody, innerW - 16);
        int ly = boxY + 8;
        int maxLines = compact ? 2 : 3;
        for (int i = 0; i < Math.min(maxLines, lines.size()); i++) {
            ctx.drawText(textRenderer, lines.get(i), px + pad + 8, ly, 0xFFB8C6DA, false);
            ly += 11;
        }

        // Countdown label & progress bar
        int progY = boxY + boxH + (compact ? 9 : 13);
        int maxAtt = CrowClientMod.reconnectMaxAttempts;
        boolean capped = ReconnectPolicy.isAttemptCapped();
        float frac = 0f;
        String timerText;
        if (!hasServer()) {
            timerText = "No recent server saved";
        } else if (!CrowClientMod.autoReconnect) {
            timerText = "Auto reconnect is OFF";
        } else if (capped) {
            timerText = "Max attempts reached (" + maxAtt + ")";
            frac = 1f;
        } else if (paused) {
            timerText = "Paused · " + ReconnectPolicy.getRemainingSeconds(getElapsedMs()) + "s left";
            frac = ReconnectPolicy.getProgress(getElapsedMs());
        } else {
            timerText = "Reconnecting in " + ReconnectPolicy.getRemainingSeconds(getElapsedMs()) + "s  ·  " + ReconnectPolicy.formatAttemptBadge();
            frac = ReconnectPolicy.getProgress(getElapsedMs());
        }
        ctx.drawText(textRenderer, timerText, px + pad, progY, 0xFFEAF2FF, true);
        DrawHelper.fillRounded(ctx, px + pad, progY + 13, innerW, 5, 2, 0x26FFFFFF);
        if (frac > 0.01f) {
            int fillW = Math.max(6, Math.round(innerW * frac));
            DrawHelper.fillRounded(ctx, px + pad, progY + 13, fillW, 5, 2, capped ? statusCol : CrowClientMod.accentColor);
        }

        // Delay selector row + Auto ON/OFF pill
        ctx.drawText(textRenderer, "DELAY", px + pad, delayY + (delayBtnH - 8) / 2 + 1, 0xFF8FA3BF, true);
        for (int i = 0; i < ReconnectPolicy.DELAY_OPTIONS.length; i++) {
            int bx = delayStartX + i * (delayBtnW + delayGap);
            boolean sel = CrowClientMod.reconnectDelaySec == ReconnectPolicy.DELAY_OPTIONS[i];
            boolean hov = inRect(mouseX, mouseY, bx, delayY, delayBtnW, delayBtnH);
            DrawHelper.drawGlassCard(ctx, bx, delayY, delayBtnW, delayBtnH, 5,
                    sel ? CrowClientMod.accentWithAlpha(220) : (hov ? 0x30FFFFFF : 0x16FFFFFF),
                    sel ? CrowClientMod.getAccentLight() : 0x24FFFFFF);
            ctx.drawCenteredTextWithShadow(textRenderer, ReconnectPolicy.DELAY_OPTIONS[i] + "s", bx + delayBtnW / 2, delayY + (delayBtnH - 7) / 2, 0xFFFFFFFF);
        }
        boolean autoHov = inRect(mouseX, mouseY, toggleX, toggleY, toggleW, toggleH);
        DrawHelper.drawGlassCard(ctx, toggleX, toggleY, toggleW, toggleH, 5,
                CrowClientMod.autoReconnect ? 0xDD1B9E63 : (autoHov ? 0x36FFFFFF : 0x1CFFFFFF),
                CrowClientMod.autoReconnect ? 0xFF5CE6A0 : 0x30FFFFFF);
        ctx.drawCenteredTextWithShadow(textRenderer, CrowClientMod.autoReconnect ? "Auto: ON" : "Auto: OFF",
                toggleX + toggleW / 2, toggleY + (toggleH - 7) / 2, 0xFFFFFFFF);

        // Primary Reconnect Now + Pause/Resume
        boolean rHov = inRect(mouseX, mouseY, recX, recY, recW, recH);
        DrawHelper.drawGlassCard(ctx, recX, recY, recW, recH, 8,
                rHov ? CrowClientMod.accentWithAlpha(248) : CrowClientMod.accentWithAlpha(216),
                CrowClientMod.getAccentLight());
        ctx.drawCenteredTextWithShadow(textRenderer, "Reconnect Now", recX + recW / 2, recY + (recH - 8) / 2 + 1, 0xFFFFFFFF);

        boolean pHov = inRect(mouseX, mouseY, pauseX, pauseY, pauseW, pauseH);
        DrawHelper.drawGlassCard(ctx, pauseX, pauseY, pauseW, pauseH, 8,
                pHov ? 0x38FFFFFF : 0x1CFFFFFF, 0x38FFFFFF);
        ctx.drawCenteredTextWithShadow(textRenderer, paused ? "Resume" : "Pause", pauseX + pauseW / 2, pauseY + (pauseH - 8) / 2 + 1, 0xFFF1F5F9);

        // Secondary Switch Account + Back to Servers
        boolean aHov = inRect(mouseX, mouseY, accX, accY, accW, accH);
        DrawHelper.drawGlassCard(ctx, accX, accY, accW, accH, 7, aHov ? 0x30FFFFFF : 0x14FFFFFF, 0x2CFFFFFF);
        ctx.drawCenteredTextWithShadow(textRenderer, "Switch Account", accX + accW / 2, accY + (accH - 7) / 2, 0xFFE2E8F0);

        boolean bHov = inRect(mouseX, mouseY, backX, backY, backW, backH);
        DrawHelper.drawGlassCard(ctx, backX, backY, backW, backH, 7, bHov ? 0x30FFFFFF : 0x14FFFFFF, 0x2CFFFFFF);
        ctx.drawCenteredTextWithShadow(textRenderer, "Back to Servers", backX + backW / 2, backY + (backH - 7) / 2, 0xFFE2E8F0);

        HudRenderer.renderToasts(ctx, client);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button != 0) return super.mouseClicked(mouseX, mouseY, button);

        for (int i = 0; i < ReconnectPolicy.DELAY_OPTIONS.length; i++) {
            int bx = delayStartX + i * (delayBtnW + delayGap);
            if (inRect(mouseX, mouseY, bx, delayY, delayBtnW, delayBtnH)) {
                ReconnectPolicy.setDelaySeconds(ReconnectPolicy.DELAY_OPTIONS[i]);
                resetTimer();
                CrowClientMod.playUiClick(1.06f);
                CrowClientMod.pushToast("Reconnect Delay", ReconnectPolicy.DELAY_OPTIONS[i] + "s", CrowClientMod.getAccentLight());
                return true;
            }
        }
        if (inRect(mouseX, mouseY, toggleX, toggleY, toggleW, toggleH)) {
            CrowClientMod.autoReconnect = !CrowClientMod.autoReconnect;
            if (CrowClientMod.MODULES != null && CrowClientMod.MODULES.get("auto_reconnect") != null) {
                CrowClientMod.MODULES.get("auto_reconnect").setEnabled(CrowClientMod.autoReconnect);
            }
            resetTimer();
            CrowClientMod.saveConfig();
            CrowClientMod.playUiClick(1.05f);
            CrowClientMod.pushToast("Auto Reconnect", CrowClientMod.autoReconnect ? "ON" : "OFF", CrowClientMod.getAccentLight());
            return true;
        }
        if (inRect(mouseX, mouseY, recX, recY, recW, recH)) {
            ReconnectPolicy.resetAttempts();
            triggerReconnect();
            return true;
        }
        if (inRect(mouseX, mouseY, pauseX, pauseY, pauseW, pauseH)) {
            if (!paused) {
                paused = true;
                pauseStartMs = System.currentTimeMillis();
            } else {
                elapsedPausedMs += System.currentTimeMillis() - pauseStartMs;
                paused = false;
            }
            CrowClientMod.playUiClick(0.98f);
            return true;
        }
        if (inRect(mouseX, mouseY, accX, accY, accW, accH)) {
            CrowClientMod.playUiClick(1.05f);
            if (client != null) client.setScreen(new CrowAccountScreen(this));
            return true;
        }
        if (inRect(mouseX, mouseY, backX, backY, backW, backH)) {
            close();
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public void close() {
        ReconnectPolicy.resetAttempts();
        if (client != null) {
            client.setScreen(parent != null ? parent : new CrowTitleScreen());
        }
    }

    private boolean inRect(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx <= x + w && my >= y && my <= y + h;
    }
}
