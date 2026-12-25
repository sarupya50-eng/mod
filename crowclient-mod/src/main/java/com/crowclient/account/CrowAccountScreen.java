package com.crowclient.account;

import com.crowclient.CrowClientMod;
import com.crowclient.gui.screens.CrowTitleScreen;
import com.crowclient.hud.HudRenderer;
import com.crowclient.render.DrawHelper;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.text.Text;

import java.util.List;

/**
 * Crow Client v4.1 — Frosted-glass in-game Account Switcher screen.
 * Lets players add, remove, and 1-click switch offline/local accounts or restore their launcher session.
 */
public class CrowAccountScreen extends Screen {
    private final Screen parent;
    private TextFieldWidget nameField;
    private String statusError = "";
    private float scrollOffset = 0f;

    private int px, py, pw, ph;
    private int inputX, inputY, inputW, inputH;
    private int addX, addY, addW, addH;
    private int closeX, closeY, closeSz;
    private int listTop, listBottom, rowH, rowGap;
    private int restoreX, restoreY, restoreW, restoreH;

    public CrowAccountScreen(Screen parent) {
        super(Text.literal("Crow Accounts"));
        this.parent = parent;
    }

    private void computeLayout() {
        boolean compact = width < 480 || height < 290;
        pw = Math.min(compact ? 330 : 390, width - 28);
        ph = Math.min(compact ? 236 : 318, height - 28);
        px = (width - pw) / 2;
        py = (height - ph) / 2;

        closeSz = compact ? 18 : 22;
        closeX = px + pw - closeSz - 10;
        closeY = py + (compact ? 9 : 11);

        int pad = compact ? 10 : 14;
        addW = compact ? 74 : 92;
        addH = compact ? 22 : 26;
        inputH = addH;
        inputX = px + pad;
        inputY = py + (compact ? 38 : 48);
        inputW = pw - pad * 2 - addW - 6;
        addX = inputX + inputW + 6;
        addY = inputY;

        listTop = inputY + inputH + (compact ? 10 : 14);
        listBottom = py + ph - (compact ? 44 : 52);
        rowH = compact ? 30 : 36;
        rowGap = compact ? 5 : 6;

        restoreW = compact ? 102 : 120;
        restoreH = compact ? 19 : 22;
        restoreX = px + pad;
        restoreY = py + ph - restoreH - (compact ? 12 : 14);
    }

    @Override
    protected void init() {
        computeLayout();
        String prev = nameField != null ? nameField.getText() : "";
        nameField = new TextFieldWidget(
                textRenderer,
                inputX + 8,
                inputY + (inputH - 8) / 2 + 1,
                Math.max(60, inputW - 16),
                12,
                Text.literal("Username")
        );
        nameField.setMaxLength(16);
        nameField.setDrawsBackground(false);
        nameField.setText(prev);
        nameField.setPlaceholder(Text.literal("Username (3-16 chars)..."));
        nameField.setChangedListener(s -> statusError = "");
        addSelectableChild(nameField);
        setInitialFocus(nameField);
    }

    @Override
    public void renderBackground(DrawContext ctx, int mouseX, int mouseY, float delta) {
        // Explicit blurred background rendered once inside render()
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        // 1. Blurred world / wallpaper backdrop
        if (client != null && client.world != null) {
            try {
                super.renderBackground(ctx, mouseX, mouseY, delta);
            } catch (Throwable ignored) {
                ctx.fillGradient(0, 0, width, height, 0x80060911, 0x90040508);
            }
            ctx.fill(0, 0, width, height, 0x62050810);
        } else {
            CrowTitleScreen.drawWallpaperCover(ctx, CrowTitleScreen.HOME_BG_BLUR, width, height, true);
            ctx.fill(0, 0, width, height, 0x6E04070D);
        }

        boolean compact = width < 480 || height < 290;
        int pad = compact ? 10 : 14;
        int panelR = Math.min(14, CrowClientMod.cornerRadius);
        DrawHelper.drawGlassCard(ctx, px, py, pw, ph, panelR, CrowClientMod.panelBg(0x090D16), 0x5CFFFFFF);

        // Header bar
        int topH = compact ? 34 : 42;
        DrawHelper.fillRounded(ctx, px + 1, py + 1, pw - 2, topH - 1, Math.max(3, panelR - 1), 0x5A06080E);
        ctx.fill(px + 1, py + topH, px + pw - 1, py + topH + 1, 0x24FFFFFF);

        String activeUser = AccountManager.getActiveUsername(client);
        int avSz = compact ? 16 : 20;
        DrawHelper.drawPlayerAvatar(ctx, activeUser, px + pad, py + (topH - avSz) / 2, avSz);
        ctx.drawText(textRenderer, "ACCOUNTS", px + pad + avSz + 7, py + (topH - 8) / 2 - (compact ? 0 : 4), 0xFFFFFFFF, true);
        if (!compact) {
            ctx.drawText(textRenderer, "Active: " + activeUser, px + pad + avSz + 7, py + (topH - 8) / 2 + 6, CrowClientMod.getAccentLight(), false);
        }

        // Close button
        boolean cHov = inRect(mouseX, mouseY, closeX, closeY, closeSz, closeSz);
        DrawHelper.drawGlassCard(ctx, closeX, closeY, closeSz, closeSz, 6, cHov ? 0xA8BE3450 : 0x2CFFFFFF, cHov ? 0xFFFF6B81 : 0x36FFFFFF);
        DrawHelper.drawIconClose(ctx, closeX + closeSz / 2, closeY + closeSz / 2, 0xFFFFFFFF);

        // Add account input + button
        DrawHelper.drawGlassCard(ctx, inputX, inputY, inputW, inputH, 7, 0x99060910,
                nameField != null && nameField.isFocused() ? CrowClientMod.getAccentLight() : 0x30FFFFFF);
        if (nameField != null) {
            nameField.render(ctx, mouseX, mouseY, delta);
        }
        boolean aHov = inRect(mouseX, mouseY, addX, addY, addW, addH);
        DrawHelper.drawGlassCard(ctx, addX, addY, addW, addH, 7,
                aHov ? CrowClientMod.accentWithAlpha(245) : CrowClientMod.accentWithAlpha(212),
                CrowClientMod.getAccentLight());
        ctx.drawCenteredTextWithShadow(textRenderer, compact ? "+ Switch" : "+ Add & Switch", addX + addW / 2, addY + (addH - 8) / 2 + 1, 0xFFFFFFFF);

        if (!statusError.isEmpty()) {
            ctx.drawText(textRenderer, statusError, inputX + 2, inputY + inputH + 2, 0xFFFF6B81, false);
        }

        // Saved Accounts List (clipped)
        List<String> accounts = AccountManager.getAccounts();
        String origUser = AccountManager.getOriginalUsername();
        int maxScroll = Math.max(0, accounts.size() * (rowH + rowGap) - rowGap - (listBottom - listTop));
        if (scrollOffset > maxScroll) scrollOffset = maxScroll;
        if (scrollOffset < 0) scrollOffset = 0;

        ctx.enableScissor(px + pad, listTop, px + pw - pad, listBottom);
        int ry = listTop - Math.round(scrollOffset);
        for (String acc : accounts) {
            if (ry + rowH >= listTop && ry <= listBottom) {
                boolean isActive = acc.equalsIgnoreCase(activeUser);
                boolean isOrig = !origUser.isEmpty() && acc.equalsIgnoreCase(origUser);
                boolean hov = inRect(mouseX, mouseY, px + pad, ry, pw - pad * 2, rowH);

                int bg = isActive ? CrowClientMod.accentWithAlpha(78) : (hov ? 0x26FFFFFF : 0x14FFFFFF);
                int bd = isActive ? CrowClientMod.getAccentLight() : (hov ? 0x48FFFFFF : 0x20FFFFFF);
                DrawHelper.drawGlassCard(ctx, px + pad, ry, pw - pad * 2, rowH, 8, bg, bd);

                int rAv = compact ? 18 : 22;
                DrawHelper.drawPlayerAvatar(ctx, acc, px + pad + 7, ry + (rowH - rAv) / 2, rAv);

                int textX = px + pad + 7 + rAv + 8;
                ctx.drawText(textRenderer, acc, textX, ry + (compact ? 6 : 8), 0xFFFFFFFF, true);
                String tag = isActive && isOrig ? "Active · Launcher"
                        : isActive ? "Active · Offline"
                        : isOrig ? "Launcher session"
                        : "Offline account";
                int tagCol = isActive ? CrowClientMod.getAccentLight() : 0xFF9EB0CC;
                ctx.drawText(textRenderer, tag, textX, ry + (compact ? 17 : 20), tagCol, false);

                // Delete X button (only for non-active, non-original saved accounts)
                int rightX = px + pw - pad - 8;
                if (!isActive && !isOrig) {
                    int delSz = 16;
                    int delX = rightX - delSz;
                    int delY = ry + (rowH - delSz) / 2;
                    boolean dHov = inRect(mouseX, mouseY, delX, delY, delSz, delSz);
                    DrawHelper.drawGlassCard(ctx, delX, delY, delSz, delSz, 4, dHov ? 0xA8BE3450 : 0x1EFFFFFF, dHov ? 0xFFFF6B81 : 0x24FFFFFF);
                    DrawHelper.drawIconClose(ctx, delX + delSz / 2, delY + delSz / 2, 0xFFE2E8F0);
                    rightX = delX - 6;
                }

                // Switch / Active button
                int btnW = compact ? 48 : 56;
                int btnH = compact ? 17 : 19;
                int btnX = rightX - btnW;
                int btnY = ry + (rowH - btnH) / 2;
                if (isActive) {
                    DrawHelper.drawGlassCard(ctx, btnX, btnY, btnW, btnH, 5, CrowClientMod.accentWithAlpha(210), CrowClientMod.getAccentLight());
                    ctx.drawCenteredTextWithShadow(textRenderer, "ACTIVE", btnX + btnW / 2, btnY + (btnH - 8) / 2 + 1, 0xFFFFFFFF);
                } else {
                    boolean sHov = inRect(mouseX, mouseY, btnX, btnY, btnW, btnH);
                    DrawHelper.drawGlassCard(ctx, btnX, btnY, btnW, btnH, 5, sHov ? 0x42FFFFFF : 0x22FFFFFF, sHov ? 0x7AFFFFFF : 0x36FFFFFF);
                    ctx.drawCenteredTextWithShadow(textRenderer, "Switch", btnX + btnW / 2, btnY + (btnH - 8) / 2 + 1, 0xFFEFF6FF);
                }
            }
            ry += rowH + rowGap;
        }
        ctx.disableScissor();

        // Footer divider + Restore Original + note
        ctx.fill(px + 1, listBottom + 6, px + pw - 1, listBottom + 7, 0x1AFFFFFF);
        boolean usingOrig = AccountManager.isUsingOriginal(client);
        if (!usingOrig && !origUser.isEmpty()) {
            boolean rHov = inRect(mouseX, mouseY, restoreX, restoreY, restoreW, restoreH);
            DrawHelper.drawGlassCard(ctx, restoreX, restoreY, restoreW, restoreH, 6, rHov ? 0x3CFFFFFF : 0x1CFFFFFF, 0x38FFFFFF);
            ctx.drawCenteredTextWithShadow(textRenderer, "Restore " + trim(origUser, 10), restoreX + restoreW / 2, restoreY + (restoreH - 8) / 2 + 1, 0xFFE2E8F0);
            ctx.drawText(textRenderer, "Offline accounts only", restoreX + restoreW + 10, restoreY + (restoreH - 8) / 2 + 1, 0xFF8EA0BC, false);
        } else {
            ctx.drawText(textRenderer, compact ? "Offline/local accounts · No passwords saved" : "Offline/local accounts switch instantly · No passwords stored",
                    px + pad, restoreY + (restoreH - 8) / 2 + 1, 0xFF8EA0BC, false);
        }

        if (client != null && client.world == null) {
            HudRenderer.renderToasts(ctx, client);
        }
    }

    private void tryAddAndSwitch() {
        if (nameField == null) return;
        String val = nameField.getText().trim();
        if (!AccountManager.isValidUsername(val)) {
            statusError = "Use 3-16 letters, numbers, or _";
            CrowClientMod.playUiClick(0.75f);
            return;
        }
        AccountManager.switchToAccount(client, val);
        nameField.setText("");
        statusError = "";
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button != 0) return super.mouseClicked(mouseX, mouseY, button);

        if (inRect(mouseX, mouseY, closeX, closeY, closeSz, closeSz)) {
            close();
            return true;
        }

        if (nameField != null) {
            if (inRect(mouseX, mouseY, inputX, inputY, inputW, inputH)) {
                nameField.setFocused(true);
                setFocused(nameField);
                nameField.mouseClicked(mouseX, mouseY, button);
                return true;
            } else {
                nameField.setFocused(false);
            }
        }

        if (inRect(mouseX, mouseY, addX, addY, addW, addH)) {
            tryAddAndSwitch();
            return true;
        }

        if (!AccountManager.isUsingOriginal(client) && inRect(mouseX, mouseY, restoreX, restoreY, restoreW, restoreH)) {
            AccountManager.restoreOriginal(client);
            return true;
        }

        // List row clicks
        if (mouseY >= listTop && mouseY <= listBottom) {
            boolean compact = width < 480 || height < 290;
            int pad = compact ? 10 : 14;
            List<String> accounts = AccountManager.getAccounts();
            String activeUser = AccountManager.getActiveUsername(client);
            String origUser = AccountManager.getOriginalUsername();
            int ry = listTop - Math.round(scrollOffset);
            for (String acc : accounts) {
                if (ry + rowH >= listTop && ry <= listBottom && inRect(mouseX, mouseY, px + pad, ry, pw - pad * 2, rowH)) {
                    boolean isActive = acc.equalsIgnoreCase(activeUser);
                    boolean isOrig = !origUser.isEmpty() && acc.equalsIgnoreCase(origUser);
                    int rightX = px + pw - pad - 8;
                    if (!isActive && !isOrig) {
                        int delSz = 16;
                        int delX = rightX - delSz;
                        int delY = ry + (rowH - delSz) / 2;
                        if (inRect(mouseX, mouseY, delX, delY, delSz, delSz)) {
                            AccountManager.removeAccount(client, acc);
                            CrowClientMod.playUiClick(0.9f);
                            CrowClientMod.pushToast("Account Removed", acc, 0xFFFF6B81);
                            return true;
                        }
                    }
                    if (!isActive) {
                        AccountManager.switchToAccount(client, acc);
                    }
                    return true;
                }
                ry += rowH + rowGap;
            }
        }

        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
        if (mouseY >= listTop && mouseY <= listBottom) {
            scrollOffset -= (float) (verticalAmount * 22);
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == 256) {
            close();
            return true;
        }
        if ((keyCode == 257 || keyCode == 335) && nameField != null && nameField.isFocused()) {
            tryAddAndSwitch();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public void close() {
        CrowClientMod.playUiClick(0.95f);
        if (client != null) client.setScreen(parent);
    }

    private String trim(String s, int maxChars) {
        return s.length() <= maxChars ? s : s.substring(0, maxChars - 1) + "…";
    }

    private boolean inRect(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx <= x + w && my >= y && my <= y + h;
    }
}
