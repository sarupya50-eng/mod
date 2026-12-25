package com.crowclient.gui.screens;

import com.crowclient.CrowClientMod;
import com.crowclient.account.AccountManager;
import com.crowclient.account.CrowAccountScreen;
import com.crowclient.audio.CrowVoice;
import com.crowclient.background.BackgroundManager;
import com.crowclient.discord.DiscordRpc;
import com.crowclient.gui.components.UiComponents;
import com.crowclient.hud.HudRenderer;
import com.crowclient.module.Module;
import com.crowclient.module.ModuleCategory;
import com.crowclient.module.ModuleProfile;
import com.crowclient.module.ModuleSetting;
import com.crowclient.preset.PresetManager;
import com.crowclient.render.DrawHelper;
import com.crowclient.waypoint.Waypoint;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.text.Text;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Crow Deck (Right Shift Mod Menu) — matches the Mod Preview 1:1:
 * - Compact horizontal icon-tile cards (NO bulky empty circles, NO card images!)
 * - Star favorites toggle + ALL / ON / ★ filter pills + live search
 * - Full per-mod Config panel with Live Preview strip, Reset Defaults,
 *   and every module's real BOOLEAN / NUMBER / COLOR settings
 * - Frosted obsidian glass with dynamic Accent Theme, Glass Opacity & Roundness
 */
public class CrowModMenuScreen extends Screen {
    public enum Tab { MODS, WAYPOINTS, SETTINGS }
    private enum FilterMode { ALL, ON, FAV }

    private static int categoryAccent(Module m) {
        String cat = m.getCategory() != null ? m.getCategory().getLabel() : "";
        if ("PvP".equals(cat)) return 0xFFFF5E7E;
        if ("Visual".equals(cat)) return 0xFFA86BFF;
        if ("Server".equals(cat)) return 0xFF2AD4E8;
        if ("Mechanic".equals(cat)) return 0xFFFFB636;
        if ("HUD".equals(cat)) return 0xFF22C98A;
        return CrowClientMod.getAccentLight();
    }

    private static final int[] COLOR_SWATCHES = {
            0xFFFFFFFF, 0xFF38BDF8, 0xFF22C98A, 0xFFA86BFF, 0xFFFFB636, 0xFFFF5E7E, 0xFF2AD4E8, 0xFFFB923C
    };

    private final Screen parent;
    private Tab activeTab;
    private ModuleCategory activeCategory = ModuleCategory.ALL;
    private FilterMode filterMode = FilterMode.ALL;
    private TextFieldWidget searchField;
    private TextFieldWidget discordAppIdField;
    private String searchQuery = "";
    private float scrollOffset = 0f;
    private float targetScroll = 0f;
    private float cfgScroll = 0f;
    private float targetCfgScroll = 0f;
    private float settingsScroll = 0f;
    private float targetSettingsScroll = 0f;
    private Module optionsTarget = null;

    // Shared responsive layout coordinates
    private boolean compact;
    private int px, py, panelW, panelH, topH, sideW, contentX, contentW;
    private int searchX, searchY, searchW, searchH, chipsY, gridTop, gridBottom;
    private int cols, cardW, cardH, cardGap;

    public CrowModMenuScreen() {
        this(null, Tab.MODS);
    }

    public CrowModMenuScreen(Screen parent) {
        this(parent, Tab.MODS);
    }

    public CrowModMenuScreen(Screen parent, Tab initialTab) {
        super(Text.literal("Crow Deck"));
        this.parent = parent;
        this.activeTab = initialTab != null ? initialTab : Tab.MODS;
    }

    private void computeLayout() {
        compact = width < 560 || height < 300;
        panelW = Math.max(300, Math.min(width - (compact ? 14 : 34), 800));
        panelH = Math.max(190, Math.min(height - (compact ? 12 : 34), 450));
        px = (width - panelW) / 2;
        py = (height - panelH) / 2;

        topH = compact ? 30 : 38;
        sideW = compact ? 84 : 132;
        int pad = compact ? 6 : 12;
        contentX = px + sideW + pad;
        contentW = (px + panelW) - contentX - pad;

        if (compact) {
            searchX = contentX;
            searchY = py + topH + 5;
            searchW = contentW;
            searchH = 18;
            chipsY = searchY + 22;
            gridTop = chipsY + 22;
        } else {
            searchW = Math.min(144, Math.max(96, contentW / 4));
            searchH = 20;
            searchX = contentX + contentW - searchW;
            searchY = py + topH + 8;
            chipsY = searchY;
            gridTop = py + topH + 34;
        }
        gridBottom = py + panelH - (compact ? 8 : 10);

        cardGap = compact ? 5 : 8;
        int areaW = contentW - 8;
        if (areaW < 235) cols = 1;
        else if (areaW < 450) cols = 2;
        else cols = 3;
        cardW = Math.max(100, (areaW - cardGap * (cols - 1)) / cols);
        cardH = compact ? 62 : 76;

        if (searchField != null) {
            searchField.setX(searchX + 7);
            searchField.setY(searchY + (searchH - 8) / 2 + 1);
            searchField.setWidth(Math.max(36, searchW - 14));
        }
    }

    @Override
    protected void init() {
        computeLayout();
        if (activeTab == Tab.MODS && optionsTarget == null) {
            searchField = new TextFieldWidget(
                    textRenderer,
                    searchX + 7,
                    searchY + (searchH - 8) / 2 + 1,
                    Math.max(36, searchW - 14),
                    12,
                    Text.literal("Search")
            );
            searchField.setDrawsBackground(false);
            searchField.setText(searchQuery);
            searchField.setPlaceholder(Text.literal(compact ? "Search..." : "Search " + totalMods() + " mods..."));
            searchField.setChangedListener(s -> {
                searchQuery = s;
                targetScroll = 0f;
                scrollOffset = 0f;
            });
            addSelectableChild(searchField);
        } else {
            searchField = null;
        }
        if (activeTab == Tab.SETTINGS) {
            discordAppIdField = new TextFieldWidget(
                    textRenderer,
                    contentX + 92,
                    py + topH + 60,
                    Math.max(80, contentW - 180),
                    12,
                    Text.literal("Discord App ID")
            );
            discordAppIdField.setDrawsBackground(false);
            discordAppIdField.setMaxLength(22);
            discordAppIdField.setText(CrowClientMod.discordAppId != null ? CrowClientMod.discordAppId : "");
            discordAppIdField.setPlaceholder(Text.literal("Paste Discord App ID..."));
            discordAppIdField.setChangedListener(s -> {
                CrowClientMod.discordAppId = DiscordRpc.sanitizeAppId(s);
                DiscordRpc.requestUpdate();
                CrowClientMod.saveConfig();
            });
            addSelectableChild(discordAppIdField);
        } else {
            discordAppIdField = null;
        }
    }

    private void rebuild() {
        clearChildren();
        init();
    }

    private int totalMods() {
        return CrowClientMod.MODULES != null ? CrowClientMod.MODULES.getAll().size() : 0;
    }

    private int countEnabled() {
        int n = 0;
        for (Module m : CrowClientMod.MODULES.getAll()) {
            if (m.isEnabled()) n++;
        }
        return n;
    }

    @Override
    public void renderBackground(DrawContext ctx, int mouseX, int mouseY, float delta) {
        // Rendered explicitly before the glass panel
    }

    private void renderFrostedBackdrop(DrawContext ctx, int mouseX, int mouseY, float delta) {
        if (client != null && client.world == null) {
            CrowTitleScreen.drawWallpaperCover(ctx, CrowTitleScreen.HOME_BG_BLUR, width, height, true);
            ctx.fill(0, 0, width, height, 0x42050912);
        } else {
            try {
                super.renderBackground(ctx, mouseX, mouseY, delta);
            } catch (Throwable ignored) {
                ctx.fillGradient(0, 0, width, height, 0x80060911, 0x90040508);
            }
            ctx.fill(0, 0, width, height, 0x36050912);
        }
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        computeLayout();
        scrollOffset += (targetScroll - scrollOffset) * 0.28f;
        cfgScroll += (targetCfgScroll - cfgScroll) * 0.28f;
        settingsScroll += (targetSettingsScroll - settingsScroll) * 0.28f;

        renderFrostedBackdrop(ctx, mouseX, mouseY, delta);

        // Main frosted glass shell
        int panelR = compact ? Math.min(11, CrowClientMod.cornerRadius) : CrowClientMod.cornerRadius;
        DrawHelper.drawGlassCard(ctx, px, py, panelW, panelH, panelR, CrowClientMod.panelBg(0x070B14), 0x52FFFFFF);

        // Header strip
        DrawHelper.fillRounded(ctx, px + 1, py + 1, panelW - 2, topH - 1, Math.max(3, panelR - 1), 0x7A050811);
        ctx.fill(px + 1, py + topH, px + panelW - 1, py + topH + 1, 0x24FFFFFF);

        // Brand lockup: CROW DECK
        int logoSz = compact ? 16 : 20;
        DrawHelper.drawCrowEmblem(ctx, px + 10 + logoSz * 0.5f, py + topH * 0.5f, logoSz, CrowClientMod.accentColor);
        int brandY = py + (topH - 8) / 2 + 1;
        int bx = px + (compact ? 30 : 35);
        ctx.drawText(textRenderer, "CROW ", bx, brandY, 0xFFFFFFFF, true);
        if (!compact) {
            ctx.drawText(textRenderer, "DECK", bx + textRenderer.getWidth("CROW "), brandY, CrowClientMod.getAccentLight(), true);
        }

        // Top tabs + Close X
        int closeSz = compact ? 17 : 21;
        int closeX = px + panelW - closeSz - 8;
        int closeY = py + (topH - closeSz) / 2;
        int[] tb = getTabBounds(closeX);
        int tabH = compact ? 17 : 21;
        int tabY = py + (topH - tabH) / 2;
        drawTabButton(ctx, tb[0], tabY, tb[1], tabH, compact ? "MODS" : "MODS (" + totalMods() + ")", activeTab == Tab.MODS, mouseX, mouseY);
        drawTabButton(ctx, tb[2], tabY, tb[3], tabH, compact ? "PINS" : "WAYPOINTS", activeTab == Tab.WAYPOINTS, mouseX, mouseY);
        drawTabButton(ctx, tb[4], tabY, tb[5], tabH, "SETTINGS", activeTab == Tab.SETTINGS, mouseX, mouseY);

        if (!compact) {
            String badge = countEnabled() + "/" + totalMods() + " ON";
            int bdgX = tb[4] + tb[5] + 10;
            if (bdgX + textRenderer.getWidth(badge) < closeX - 6) {
                ctx.drawText(textRenderer, badge, bdgX, brandY, 0xFF8FA3BF, true);
            }
        }

        boolean closeHov = inRect(mouseX, mouseY, closeX, closeY, closeSz, closeSz);
        DrawHelper.drawGlassCard(ctx, closeX, closeY, closeSz, closeSz, 6,
                closeHov ? 0xC4BE3450 : 0x24FFFFFF, closeHov ? 0xFFFF6B81 : 0x36FFFFFF);
        DrawHelper.drawIconClose(ctx, closeX + closeSz / 2, closeY + closeSz / 2, 0xFFFFFFFF);

        // Sidebar
        ctx.fill(px + sideW, py + topH + 1, px + sideW + 1, py + panelH - 1, 0x1AFFFFFF);
        renderSidebar(ctx, mouseX, mouseY);

        // Body
        if (activeTab == Tab.MODS && optionsTarget == null) {
            renderModsGrid(ctx, mouseX, mouseY);
        } else if (activeTab == Tab.MODS && optionsTarget != null) {
            renderOptionsPanel(ctx, optionsTarget, mouseX, mouseY);
        } else if (activeTab == Tab.WAYPOINTS) {
            renderWaypointsTab(ctx, mouseX, mouseY);
        } else {
            renderSettingsTab(ctx, mouseX, mouseY);
        }

        if (searchField != null) {
            searchField.render(ctx, mouseX, mouseY, delta);
        }
        if (discordAppIdField != null) {
            discordAppIdField.render(ctx, mouseX, mouseY, delta);
        }

        if (client != null && client.world == null) {
            HudRenderer.renderToasts(ctx, client);
        }
    }

    private void renderSidebar(DrawContext ctx, int mouseX, int mouseY) {
        int sbPad = compact ? 5 : 9;
        int sbBtnW = sideW - sbPad * 2;
        ctx.drawText(textRenderer, "PROFILES", px + sbPad + 2, py + topH + (compact ? 6 : 9), 0xFF64748B, true);

        int profY = py + topH + (compact ? 17 : 22);
        int profH = compact ? 17 : 21;
        int profStep = compact ? 20 : 25;
        int sbFooterTop = py + panelH - (compact ? 68 : 84);
        for (ModuleProfile p : CrowClientMod.MODULES.getProfiles()) {
            if (profY + profH > sbFooterTop) break;
            boolean active = p.name.equals(CrowClientMod.MODULES.getActiveProfileName());
            boolean hov = inRect(mouseX, mouseY, px + sbPad, profY, sbBtnW, profH);
            DrawHelper.drawGlassCard(ctx, px + sbPad, profY, sbBtnW, profH, 6,
                    active ? CrowClientMod.accentWithAlpha(120) : (hov ? 0x24FFFFFF : 0x0CFFFFFF),
                    active ? CrowClientMod.getAccentLight() : 0x1EFFFFFF);
            ctx.drawText(textRenderer, trimToWidth(p.name, sbBtnW - 12), px + sbPad + 7, profY + (profH - 8) / 2 + 1,
                    active ? 0xFFFFFFFF : 0xFF9EB0CC, true);
            profY += profStep;
        }

        // Bottom sidebar: Account + Save Profile + Edit HUD
        int hudH = compact ? 18 : 22;
        int hudY = py + panelH - hudH - (compact ? 6 : 8);
        int saveH = compact ? 17 : 20;
        int saveY = hudY - saveH - 4;
        int accH = compact ? 19 : 23;
        int accY = saveY - accH - 4;

        String activeUser = AccountManager.getActiveUsername(client);
        boolean accHov = inRect(mouseX, mouseY, px + sbPad, accY, sbBtnW, accH);
        DrawHelper.drawGlassCard(ctx, px + sbPad, accY, sbBtnW, accH, 6,
                accHov ? 0x34FFFFFF : 0x16FFFFFF, accHov ? CrowClientMod.getAccentLight() : 0x2EFFFFFF);
        int avSz = compact ? 11 : 13;
        DrawHelper.drawPlayerAvatar(ctx, activeUser, px + sbPad + 4, accY + (accH - avSz) / 2, avSz);
        ctx.drawText(textRenderer, trimToWidth(activeUser, sbBtnW - avSz - 16),
                px + sbPad + avSz + 7, accY + (accH - 8) / 2 + 1, 0xFFF1F5F9, true);

        boolean saveHov = inRect(mouseX, mouseY, px + sbPad, saveY, sbBtnW, saveH);
        DrawHelper.drawGlassCard(ctx, px + sbPad, saveY, sbBtnW, saveH, 6, saveHov ? 0x32FFFFFF : 0x14FFFFFF, 0x2AFFFFFF);
        ctx.drawCenteredTextWithShadow(textRenderer, compact ? "+ Save" : "+ Save Profile", px + sideW / 2, saveY + (saveH - 8) / 2 + 1, 0xFFDDE5F2);

        boolean hudHov = inRect(mouseX, mouseY, px + sbPad, hudY, sbBtnW, hudH);
        DrawHelper.drawGlassCard(ctx, px + sbPad, hudY, sbBtnW, hudH, 6,
                hudHov ? CrowClientMod.accentWithAlpha(248) : CrowClientMod.accentWithAlpha(218), CrowClientMod.getAccentLight());
        ctx.drawCenteredTextWithShadow(textRenderer, compact ? "HUD Editor" : "Edit HUD Layout", px + sideW / 2, hudY + (hudH - 8) / 2 + 1, 0xFFFFFFFF);
    }

    private int[] getTabBounds(int closeX) {
        int tabStart = px + sideW + (compact ? 6 : 12);
        int gap = compact ? 3 : 5;
        int w0 = compact ? 38 : 66;
        int w1 = compact ? 38 : 74;
        int w2 = compact ? 50 : 66;
        int avail = closeX - 6 - tabStart;
        if (w0 + w1 + w2 + gap * 2 > avail) {
            int each = Math.max(30, (avail - gap * 2) / 3);
            w0 = each; w1 = each; w2 = each;
        }
        return new int[]{ tabStart, w0, tabStart + w0 + gap, w1, tabStart + w0 + w1 + gap * 2, w2 };
    }

    private void drawTabButton(DrawContext ctx, int x, int y, int w, int h, String label, boolean active, int mx, int my) {
        boolean hov = inRect(mx, my, x, y, w, h);
        DrawHelper.drawGlassCard(ctx, x, y, w, h, 6,
                active ? CrowClientMod.accentWithAlpha(230) : (hov ? 0x26FFFFFF : 0x10FFFFFF),
                active ? CrowClientMod.getAccentLight() : 0x22FFFFFF);
        ctx.drawCenteredTextWithShadow(textRenderer, trimToWidth(label, w - 6), x + w / 2, y + (h - 8) / 2 + 1,
                active ? 0xFFFFFFFF : 0xFFA6B5CC);
    }

    private List<Module> getFilteredModules() {
        List<Module> raw = CrowClientMod.MODULES.getByCategoryAndSearch(activeCategory, searchQuery);
        if (filterMode == FilterMode.ALL) return raw;
        List<Module> out = new ArrayList<>();
        for (Module m : raw) {
            if (filterMode == FilterMode.ON && m.isEnabled()) out.add(m);
            else if (filterMode == FilterMode.FAV && m.isFavorite()) out.add(m);
        }
        return out;
    }

    private int[] getFilterChipBounds() {
        int chipH = compact ? 18 : 20;
        int right = compact ? (contentX + contentW) : (searchX - 6);
        int wAll = compact ? 24 : 26;
        int wOn = compact ? 22 : 24;
        int wFav = compact ? 18 : 20;
        int gap = 2;
        int xFav = right - wFav;
        int xOn = xFav - gap - wOn;
        int xAll = xOn - gap - wAll;
        return new int[]{ xAll, chipsY, wAll, chipH, xOn, wOn, xFav, wFav };
    }

    private void renderModsGrid(DrawContext ctx, int mouseX, int mouseY) {
        int[] fc = getFilterChipBounds();
        int chipH = fc[3];
        int cx = contentX;
        int maxChipX = fc[0] - 4;

        for (ModuleCategory cat : ModuleCategory.values()) {
            int cw = Math.max(compact ? 24 : 28, textRenderer.getWidth(cat.getLabel()) + (compact ? 7 : 10));
            if (cx + cw > maxChipX) break;
            boolean active = activeCategory == cat;
            boolean hov = inRect(mouseX, mouseY, cx, chipsY, cw, chipH);
            DrawHelper.drawGlassCard(ctx, cx, chipsY, cw, chipH, 5,
                    active ? CrowClientMod.accentWithAlpha(228) : (hov ? 0x28FFFFFF : 0x12FFFFFF),
                    active ? CrowClientMod.getAccentLight() : 0x20FFFFFF);
            ctx.drawCenteredTextWithShadow(textRenderer, cat.getLabel(), cx + cw / 2, chipsY + (chipH - 8) / 2 + 1,
                    active ? 0xFFFFFFFF : 0xFF9EB0CC);
            cx += cw + (compact ? 2 : 3);
        }

        // ALL / ON / ★ filter pills
        drawFilterPill(ctx, fc[0], fc[1], fc[2], chipH, "ALL", filterMode == FilterMode.ALL, mouseX, mouseY, false);
        drawFilterPill(ctx, fc[4], fc[1], fc[5], chipH, "ON", filterMode == FilterMode.ON, mouseX, mouseY, false);
        drawFilterPill(ctx, fc[6], fc[1], fc[7], chipH, "★", filterMode == FilterMode.FAV, mouseX, mouseY, true);

        // Rounded search bar frame
        boolean searchFocused = searchField != null && searchField.isFocused();
        DrawHelper.drawGlassCard(ctx, searchX, searchY, searchW, searchH, 6,
                0xC804070D, searchFocused ? CrowClientMod.getAccentLight() : 0x36FFFFFF);

        List<Module> list = getFilteredModules();
        int gridH = Math.max(20, gridBottom - gridTop);
        int totalRows = Math.max(1, (int) Math.ceil(list.size() / (double) cols));
        int totalH = totalRows * (cardH + cardGap) - cardGap;
        int maxScroll = Math.max(0, totalH - gridH);
        targetScroll = Math.max(0f, Math.min(maxScroll, targetScroll));

        ctx.enableScissor(contentX - 2, gridTop, contentX + contentW + 2, gridBottom);

        if (list.isEmpty()) {
            String msg = filterMode == FilterMode.FAV ? "No favorite mods yet — click ★ on a card"
                    : filterMode == FilterMode.ON ? "No enabled mods match filter"
                    : "No mods match \"" + searchQuery + "\"";
            ctx.drawCenteredTextWithShadow(textRenderer, msg, contentX + contentW / 2, gridTop + 26, 0xFF8FA3BF);
        }

        for (int i = 0; i < list.size(); i++) {
            Module m = list.get(i);
            int r = i / cols;
            int c = i % cols;
            int x = contentX + c * (cardW + cardGap);
            int y = gridTop + r * (cardH + cardGap) - Math.round(scrollOffset);
            if (y + cardH < gridTop - 4 || y > gridBottom + 4) continue;

            boolean cardHov = inRect(mouseX, mouseY, x, y, cardW, cardH);
            int catCol = categoryAccent(m);
            int cardBg = m.isEnabled()
                    ? DrawHelper.lerpColor(0xD80A101D, CrowClientMod.accentWithAlpha(48), 0.35f)
                    : (cardHov ? 0xD80E1626 : 0xCA0A101D);
            int cardBd = m.isEnabled() ? CrowClientMod.accentWithAlpha(165) : (cardHov ? 0x50FFFFFF : 0x22FFFFFF);
            DrawHelper.drawGlassCard(ctx, x, y, cardW, cardH, compact ? 8 : 10, cardBg, cardBd);

            // Top row: Small rounded icon socket LEFT + Name & Category + Favorite Star RIGHT
            int sockSz = compact ? 22 : 26;
            int sockX = x + 7;
            int sockY = y + 7;
            int sockBg = m.isEnabled() ? ((0x34 << 24) | (catCol & 0x00FFFFFF)) : 0x10FFFFFF;
            int sockBd = m.isEnabled() ? ((0x88 << 24) | (catCol & 0x00FFFFFF)) : 0x1EFFFFFF;
            DrawHelper.drawGlassCard(ctx, sockX, sockY, sockSz, sockSz, 7, sockBg, sockBd);
            DrawHelper.drawModuleIcon(ctx, m.getId(), m.getCategory().getLabel(),
                    sockX + sockSz / 2, sockY + sockSz / 2, m.isEnabled() ? catCol : 0xFF7D8FA8);

            int starX = x + cardW - 13;
            int starY = y + 13;
            boolean starHov = inRect(mouseX, mouseY, starX - 7, starY - 7, 14, 14);
            if (m.isFavorite()) {
                DrawHelper.drawIconStar(ctx, starX, starY, 0xFFFBBF24);
            } else {
                DrawHelper.drawIconStarOutline(ctx, starX, starY, starHov ? 0xFFFFFFFF : 0xFF475569);
            }

            int tx = sockX + sockSz + 7;
            int maxTitleW = Math.max(30, (starX - 9) - tx);
            ctx.drawText(textRenderer, trimToWidth(m.getName(), maxTitleW), tx, y + (compact ? 7 : 8), 0xFFFFFFFF, true);
            ctx.drawText(textRenderer, m.getCategory().getLabel().toUpperCase(Locale.ROOT), tx, y + (compact ? 17 : 19), catCol, false);

            // 1-line description
            if (!compact) {
                ctx.drawText(textRenderer, trimToWidth(m.getDescription(), cardW - 14), x + 7, y + 37, 0xFF8FA3BF, false);
            }

            // Hairline divider + Footer: Config (+ BG pill for HUD) LEFT, toggle switch RIGHT
            int divY = y + cardH - (compact ? 21 : 23);
            ctx.fill(x + 7, divY, x + cardW - 7, divY + 1, 0x14FFFFFF);

            int footY = divY + 4;
            int footH = compact ? 13 : 15;
            int cfgW = compact ? 34 : 42;
            boolean cfgHov = inRect(mouseX, mouseY, x + 7, footY - 1, cfgW, footH + 2);
            DrawHelper.fillRounded(ctx, x + 7, footY, cfgW, footH, 4, cfgHov ? 0x36FFFFFF : 0x18FFFFFF);
            ctx.drawCenteredTextWithShadow(textRenderer, "Config", x + 7 + cfgW / 2, footY + (footH - 7) / 2,
                    cfgHov ? 0xFFFFFFFF : 0xFFCBD5E1);

            if (m.isHud()) {
                int bgX = x + 7 + cfgW + 4;
                int bgW = compact ? 22 : 28;
                boolean bgOn = m.isShowBackground();
                boolean bgHov = inRect(mouseX, mouseY, bgX, footY - 1, bgW, footH + 2);
                DrawHelper.fillRounded(ctx, bgX, footY, bgW, footH, 4,
                        bgOn ? (bgHov ? 0xFF22C98A : 0xBB10B981) : (bgHov ? 0x38FFFFFF : 0x1CFFFFFF));
                ctx.drawCenteredTextWithShadow(textRenderer, "BG", bgX + bgW / 2, footY + (footH - 7) / 2, 0xFFFFFFFF);
            }

            int swW = compact ? 24 : 28;
            int swH = compact ? 12 : 14;
            int swX = x + cardW - swW - 7;
            int swY = footY + (footH - swH) / 2;
            UiComponents.drawToggleSwitch(ctx, swX, swY, swW, swH, m.isEnabled());
        }

        ctx.disableScissor();

        if (maxScroll > 0) {
            int barX = contentX + contentW - 4;
            DrawHelper.fillRounded(ctx, barX, gridTop, 3, gridH, 2, 0x1EFFFFFF);
            int thumbH = Math.max(20, (int) ((gridH / (float) totalH) * gridH));
            int thumbY = gridTop + (int) ((scrollOffset / maxScroll) * (gridH - thumbH));
            DrawHelper.fillRounded(ctx, barX, thumbY, 3, thumbH, 2, CrowClientMod.accentWithAlpha(210));
        }
    }

    private void drawFilterPill(DrawContext ctx, int x, int y, int w, int h, String lbl, boolean active, int mx, int my, boolean gold) {
        boolean hov = inRect(mx, my, x, y, w, h);
        int bg = active ? (gold ? 0x44FBBF24 : 0x4010B981) : (hov ? 0x26FFFFFF : 0x12FFFFFF);
        int bd = active ? (gold ? 0xFFFBBF24 : 0xFF34D399) : 0x1EFFFFFF;
        int fg = active ? (gold ? 0xFFFDE68A : 0xFF6EE7B7) : 0xFF8FA3BF;
        DrawHelper.drawGlassCard(ctx, x, y, w, h, 5, bg, bd);
        ctx.drawCenteredTextWithShadow(textRenderer, lbl, x + w / 2, y + (h - 8) / 2 + 1, fg);
    }

    // ==================== PROPER PER-MOD CONFIG PANEL ====================

    private void renderOptionsPanel(DrawContext ctx, Module m, int mouseX, int mouseY) {
        int oy = py + topH + (compact ? 6 : 10);
        // Top action row: Back + Reset Defaults
        boolean backHov = inRect(mouseX, mouseY, contentX, oy, 96, 19);
        DrawHelper.drawGlassCard(ctx, contentX, oy, 96, 19, 6, backHov ? 0x32FFFFFF : 0x18FFFFFF, 0x2EFFFFFF);
        ctx.drawCenteredTextWithShadow(textRenderer, "< Back to mods", contentX + 48, oy + 6, 0xFFE2E8F0);

        int rstW = 92;
        boolean rstHov = inRect(mouseX, mouseY, contentX + contentW - rstW, oy, rstW, 19);
        DrawHelper.drawGlassCard(ctx, contentX + contentW - rstW, oy, rstW, 19, 6, rstHov ? 0x32FFFFFF : 0x14FFFFFF, 0x2AFFFFFF);
        ctx.drawCenteredTextWithShadow(textRenderer, "Reset Defaults", contentX + contentW - rstW / 2, oy + 6, 0xFFCBD5E1);

        int scrollTop = oy + 24;
        int scrollBot = py + panelH - 8;
        int viewH = Math.max(40, scrollBot - scrollTop);

        int totalContentH = computeOptionsHeight(m);
        int maxScroll = Math.max(0, totalContentH - viewH);
        targetCfgScroll = Math.max(0f, Math.min(maxScroll, targetCfgScroll));

        ctx.enableScissor(contentX - 2, scrollTop, contentX + contentW + 2, scrollBot);
        int y = scrollTop - Math.round(cfgScroll);
        int rw = contentW - (maxScroll > 0 ? 8 : 0);
        int catCol = categoryAccent(m);

        // Header card
        int headH = compact ? 40 : 48;
        DrawHelper.drawGlassCard(ctx, contentX, y, rw, headH, 10, 0xD40A101D, 0x2EFFFFFF);
        int sockSz = compact ? 26 : 32;
        int sockX = contentX + 9;
        int sockY = y + (headH - sockSz) / 2;
        DrawHelper.drawGlassCard(ctx, sockX, sockY, sockSz, sockSz, 8, (0x36 << 24) | (catCol & 0x00FFFFFF), (0x99 << 24) | (catCol & 0x00FFFFFF));
        DrawHelper.drawModuleIcon(ctx, m.getId(), m.getCategory().getLabel(), sockX + sockSz / 2, sockY + sockSz / 2, catCol);

        int togW = 54;
        int togX = contentX + rw - togW - 9;
        int textLeft = sockX + sockSz + 9;
        ctx.drawText(textRenderer, trimToWidth(m.getName(), togX - textLeft - 8), textLeft, y + (compact ? 7 : 10), 0xFFFFFFFF, true);
        ctx.drawText(textRenderer, m.getCategory().getLabel().toUpperCase(Locale.ROOT),
                textLeft + textRenderer.getWidth(trimToWidth(m.getName(), togX - textLeft - 60)) + 6,
                y + (compact ? 8 : 11), catCol, false);
        ctx.drawText(textRenderer, trimToWidth(m.getDescription(), togX - textLeft - 8), textLeft, y + (compact ? 21 : 25), 0xFF9EB0CC, false);

        DrawHelper.fillRounded(ctx, togX, y + (headH - 20) / 2, togW, 20, 6, m.isEnabled() ? 0xFF10B981 : 0xFFBE3450);
        ctx.drawCenteredTextWithShadow(textRenderer, m.isEnabled() ? "ON" : "OFF", togX + togW / 2, y + (headH - 7) / 2, 0xFFFFFFFF);
        y += headH + 7;

        // Live Preview Strip
        int prevH = m.isHud() ? 42 : 28;
        DrawHelper.drawGlassCard(ctx, contentX, y, rw, prevH, 9, 0xB8050811, 0x22FFFFFF);
        ctx.drawText(textRenderer, "LIVE PREVIEW", contentX + 10, y + (prevH - 7) / 2, 0xFF7C8EA8, false);
        if (m.isHud()) {
            int pTop = Math.max(scrollTop, y + 2);
            int pBot = Math.min(scrollBot, y + prevH - 2);
            if (pBot > pTop) {
                ctx.enableScissor(contentX + 86, pTop, contentX + rw - 6, pBot);
                HudRenderer.renderModulePreview(ctx, client, m, contentX + rw - 92, y + prevH / 2);
                ctx.disableScissor();
            }
        } else {
            String badge = m.getName() + (m.isEnabled() ? " · ACTIVE" : " · OFF");
            int bw = textRenderer.getWidth(badge) + 16;
            int bx = contentX + rw - bw - 8;
            DrawHelper.drawGlassCard(ctx, bx, y + 6, bw, 16, 5,
                    m.isShowBackground() ? 0xD80A101D : 0x00000000,
                    m.isShowBackground() ? ((0x88 << 24) | (m.getTextColor() & 0x00FFFFFF)) : 0x00000000);
            ctx.drawCenteredTextWithShadow(textRenderer, badge, bx + bw / 2, y + 10, m.getTextColor());
        }
        y += prevH + 9;

        // Module-Specific Settings Section (from m.getSettings()!)
        if (!m.getSettings().isEmpty()) {
            ctx.drawText(textRenderer, "MODULE SETTINGS", contentX + 2, y, 0xFF7C8EA8, true);
            y += 12;
            int rowH = 26;
            int gap = 6;
            for (ModuleSetting s : m.getSettings()) {
                DrawHelper.drawGlassCard(ctx, contentX, y, rw, rowH, 8, 0xCC0A101D, 0x24FFFFFF);
                ctx.drawText(textRenderer, trimToWidth(s.getLabel(), rw / 2 - 12), contentX + 10, y + (rowH - 8) / 2 + 1, 0xFFFFFFFF, true);

                if (s.getType() == ModuleSetting.Type.BOOLEAN) {
                    boolean on = s.getBool();
                    int pillW = 40;
                    DrawHelper.fillRounded(ctx, contentX + rw - pillW - 8, y + (rowH - 16) / 2, pillW, 16, 5,
                            on ? 0x3A10B981 : 0x1EFFFFFF);
                    ctx.drawCenteredTextWithShadow(textRenderer, on ? "ON" : "OFF",
                            contentX + rw - pillW / 2 - 8, y + (rowH - 7) / 2, on ? 0xFF6EE7B7 : 0xFF9EB0CC);
                } else if (s.getType() == ModuleSetting.Type.NUMBER) {
                    int plusX = contentX + rw - 24;
                    int minusX = plusX - 102;
                    int trackX = minusX + 20;
                    int trackW = 76;
                    double frac = (s.getMax() > s.getMin()) ? (s.getNumber() - s.getMin()) / (s.getMax() - s.getMin()) : 0.0;
                    String valTxt = s.getStep() >= 1.0 ? String.format(Locale.US, "%.0f", s.getNumber()) : String.format(Locale.US, "%.2f", s.getNumber());
                    ctx.drawText(textRenderer, valTxt, minusX - textRenderer.getWidth(valTxt) - 7, y + (rowH - 8) / 2 + 1, CrowClientMod.getAccentLight(), true);

                    DrawHelper.fillRounded(ctx, minusX, y + (rowH - 15) / 2, 16, 15, 4, 0xFF1E293B);
                    ctx.drawCenteredTextWithShadow(textRenderer, "-", minusX + 8, y + (rowH - 7) / 2, 0xFFFFFFFF);
                    DrawHelper.fillRounded(ctx, trackX, y + rowH / 2 - 2, trackW, 4, 2, 0x26FFFFFF);
                    DrawHelper.fillRounded(ctx, trackX, y + rowH / 2 - 2, Math.max(4, (int) Math.round(trackW * frac)), 4, 2, CrowClientMod.accentColor);
                    DrawHelper.fillRounded(ctx, plusX, y + (rowH - 15) / 2, 16, 15, 4, CrowClientMod.accentColor);
                    ctx.drawCenteredTextWithShadow(textRenderer, "+", plusX + 8, y + (rowH - 7) / 2, 0xFFFFFFFF);
                } else if (s.getType() == ModuleSetting.Type.COLOR) {
                    int swSz = 12, swStep = 16;
                    int swStart = contentX + rw - (COLOR_SWATCHES.length * swStep) - 8;
                    for (int i = 0; i < COLOR_SWATCHES.length; i++) {
                        int sx = swStart + i * swStep;
                        int sy = y + (rowH - swSz) / 2;
                        DrawHelper.fillRounded(ctx, sx, sy, swSz, swSz, 3, COLOR_SWATCHES[i]);
                        if ((s.getColor() & 0x00FFFFFF) == (COLOR_SWATCHES[i] & 0x00FFFFFF)) {
                            DrawHelper.drawRoundedBorder(ctx, sx - 2, sy - 2, swSz + 4, swSz + 4, 4, 0xFFFFFFFF);
                        }
                    }
                }
                y += rowH + gap;
            }
            y += 4;
        }

        // Appearance & Style Section
        ctx.drawText(textRenderer, "APPEARANCE & STYLE", contentX + 2, y, 0xFF7C8EA8, true);
        y += 12;
        int optH = 26;
        int optGap = 6;
        boolean twoCol = rw >= 340;
        int colW = twoCol ? (rw - optGap) / 2 : rw;

        UiComponents.drawOptionToggle(ctx, textRenderer, contentX, y, colW, optH, "Widget Background", m.isShowBackground(), mouseX, mouseY);
        int s2x = twoCol ? contentX + colW + optGap : contentX;
        int s2y = twoCol ? y : y + optH + optGap;
        UiComponents.drawOptionToggle(ctx, textRenderer, s2x, s2y, colW, optH, "Text Shadow", m.isTextShadow(), mouseX, mouseY);

        int r2y = s2y + optH + optGap;
        DrawHelper.drawGlassCard(ctx, contentX, r2y, colW, optH, 7, 0xCC0A101D, 0x24FFFFFF);
        ctx.drawText(textRenderer, String.format(Locale.US, "Scale %.2fx", m.getScale()), contentX + 9, r2y + (optH - 8) / 2 + 1, 0xFFFFFFFF, true);
        DrawHelper.fillRounded(ctx, contentX + colW - 80, r2y + (optH - 15) / 2, 24, 15, 4, 0xFF232B3D);
        ctx.drawCenteredTextWithShadow(textRenderer, "1x", contentX + colW - 68, r2y + (optH - 7) / 2, 0xFFDDE5F2);
        DrawHelper.fillRounded(ctx, contentX + colW - 51, r2y + (optH - 15) / 2, 20, 15, 4, 0xFF1D2434);
        ctx.drawCenteredTextWithShadow(textRenderer, "-", contentX + colW - 41, r2y + (optH - 7) / 2, 0xFFFFFFFF);
        DrawHelper.fillRounded(ctx, contentX + colW - 26, r2y + (optH - 15) / 2, 20, 15, 4, CrowClientMod.accentColor);
        ctx.drawCenteredTextWithShadow(textRenderer, "+", contentX + colW - 16, r2y + (optH - 7) / 2, 0xFFFFFFFF);

        int c2x = twoCol ? contentX + colW + optGap : contentX;
        int c2y = twoCol ? r2y : r2y + optH + optGap;
        DrawHelper.drawGlassCard(ctx, c2x, c2y, colW, optH, 7, 0xCC0A101D, 0x24FFFFFF);
        ctx.drawText(textRenderer, "Color", c2x + 9, c2y + (optH - 8) / 2 + 1, 0xFFFFFFFF, true);
        int swSz = 11, swStep = 14;
        int swStart = c2x + colW - (COLOR_SWATCHES.length * swStep) - 6;
        for (int i = 0; i < COLOR_SWATCHES.length; i++) {
            int sx = swStart + i * swStep;
            int sy = c2y + (optH - swSz) / 2;
            DrawHelper.fillRounded(ctx, sx, sy, swSz, swSz, 3, COLOR_SWATCHES[i]);
            if (m.getTextColor() == COLOR_SWATCHES[i]) {
                DrawHelper.drawRoundedBorder(ctx, sx - 2, sy - 2, swSz + 4, swSz + 4, 4, 0xFFFFFFFF);
            }
        }

        ctx.disableScissor();

        if (maxScroll > 0) {
            int barX = contentX + contentW - 4;
            DrawHelper.fillRounded(ctx, barX, scrollTop, 3, viewH, 2, 0x1EFFFFFF);
            int thumbH = Math.max(20, (int) ((viewH / (float) totalContentH) * viewH));
            int thumbY = scrollTop + (int) ((cfgScroll / maxScroll) * (viewH - thumbH));
            DrawHelper.fillRounded(ctx, barX, thumbY, 3, thumbH, 2, CrowClientMod.accentWithAlpha(210));
        }
    }

    private int computeOptionsHeight(Module m) {
        int headH = compact ? 40 : 48;
        int prevH = m.isHud() ? 42 : 28;
        int h = headH + 7 + prevH + 9;
        if (!m.getSettings().isEmpty()) {
            h += 12 + m.getSettings().size() * 32 + 4;
        }
        boolean twoCol = contentW >= 340;
        h += 12 + (twoCol ? 2 : 4) * 32 + 12;
        return h;
    }

    // ==================== WAYPOINTS TAB ====================

    private void renderWaypointsTab(DrawContext ctx, int mouseX, int mouseY) {
        int sy = py + topH + (compact ? 8 : 12);
        ctx.drawText(textRenderer, "Waypoints", contentX, sy + 4, 0xFFFFFFFF, true);
        int addW = compact ? 74 : 112;
        boolean addHov = inRect(mouseX, mouseY, contentX + contentW - addW - 2, sy, addW, 20);
        DrawHelper.drawGlassCard(ctx, contentX + contentW - addW - 2, sy, addW, 20, 6,
                addHov ? CrowClientMod.accentWithAlpha(248) : CrowClientMod.accentWithAlpha(218), CrowClientMod.getAccentLight());
        ctx.drawCenteredTextWithShadow(textRenderer, compact ? "+ Pin" : "+ Pin Here", contentX + contentW - addW / 2 - 2, sy + 6, 0xFFFFFFFF);

        int wy = sy + 28;
        int rowH = compact ? 24 : 28;
        for (int i = 0; i < CrowClientMod.WAYPOINTS.getAll().size(); i++) {
            if (wy + rowH > py + panelH - 8) break;
            Waypoint wp = CrowClientMod.WAYPOINTS.getAll().get(i);
            DrawHelper.drawGlassCard(ctx, contentX, wy, contentW - 4, rowH, 8, 0xCC0A101D, 0x24FFFFFF);
            DrawHelper.fillCircle(ctx, contentX + 12, wy + rowH * 0.5f, 3.0f, wp.enabled ? CrowClientMod.getAccentLight() : 0xFF64748B);
            String txt = wp.name + "  " + wp.x + ", " + wp.y + ", " + wp.z;
            ctx.drawText(textRenderer, trimToWidth(txt, contentW - 106), contentX + 22, wy + (rowH - 8) / 2 + 1, 0xFFFFFFFF, true);
            DrawHelper.fillRounded(ctx, contentX + contentW - 76, wy + (rowH - 16) / 2, 44, 16, 4, wp.enabled ? 0x3A10B981 : 0x1EFFFFFF);
            ctx.drawCenteredTextWithShadow(textRenderer, wp.enabled ? "VISIBLE" : "HIDDEN", contentX + contentW - 54, wy + (rowH - 7) / 2,
                    wp.enabled ? 0xFF6EE7B7 : 0xFF9EB0CC);
            DrawHelper.fillRounded(ctx, contentX + contentW - 26, wy + (rowH - 16) / 2, 16, 16, 4, 0xFF8C2D40);
            ctx.drawCenteredTextWithShadow(textRenderer, "x", contentX + contentW - 18, wy + (rowH - 7) / 2, 0xFFFFFFFF);
            wy += rowH + 6;
        }
        if (CrowClientMod.WAYPOINTS.getAll().isEmpty()) {
            ctx.drawText(textRenderer, "No waypoints yet. Click '+ Pin Here' above.", contentX, wy + 8, 0xFF8FA3BF, true);
        }
    }

    // ==================== SETTINGS TAB ====================

    private int computeSettingsHeight() {
        int rowH = compact ? 18 : 22;
        int gap = compact ? 3 : 5;
        int rw = contentW - 4;
        boolean twoCol = rw >= 350;
        int rows = twoCol ? 9 : 13;
        return rows * (rowH + gap) + 8;
    }

    private void renderSettingsTab(DrawContext ctx, int mouseX, int mouseY) {
        int sy = py + topH + (compact ? 7 : 10);
        ctx.drawText(textRenderer, "Deck Appearance, Audio & Discord", contentX, sy, 0xFFFFFFFF, true);
        int scrollTop = sy + (compact ? 12 : 16);
        int scrollBot = py + panelH - 8;
        int viewH = Math.max(40, scrollBot - scrollTop);
        int totalH = computeSettingsHeight();
        int maxScroll = Math.max(0, totalH - viewH);
        targetSettingsScroll = Math.max(0f, Math.min(maxScroll, targetSettingsScroll));

        int rowY = scrollTop - Math.round(settingsScroll);
        int rowH = compact ? 18 : 22;
        int gap = compact ? 3 : 5;
        int rw = contentW - (maxScroll > 0 ? 10 : 4);
        boolean twoCol = rw >= 350;
        int halfW = twoCol ? (rw - gap) / 2 : rw;

        ctx.enableScissor(contentX - 2, scrollTop, contentX + contentW + 2, scrollBot);

        // 1. Theme swatches
        DrawHelper.drawGlassCard(ctx, contentX, rowY, rw, rowH, 7, 0xCC0A101D, 0x24FFFFFF);
        int activeIdx = 0;
        for (int i = 0; i < CrowClientMod.ACCENT_PRESETS.length; i++) {
            if (CrowClientMod.ACCENT_PRESETS[i] == CrowClientMod.accentColor) { activeIdx = i; break; }
        }
        ctx.drawText(textRenderer, compact ? "Theme" : "Accent Theme · " + CrowClientMod.ACCENT_NAMES[activeIdx],
                contentX + 10, rowY + (rowH - 8) / 2 + 1, 0xFFFFFFFF, true);
        int swSz = compact ? 11 : 13, swStep = swSz + 6;
        int swStart = contentX + rw - (CrowClientMod.ACCENT_PRESETS.length * swStep) - 6;
        for (int i = 0; i < CrowClientMod.ACCENT_PRESETS.length; i++) {
            int sx = swStart + i * swStep;
            int syt = rowY + (rowH - swSz) / 2;
            DrawHelper.fillRounded(ctx, sx, syt, swSz, swSz, 4, CrowClientMod.ACCENT_PRESETS[i]);
            if (CrowClientMod.accentColor == CrowClientMod.ACCENT_PRESETS[i]) {
                DrawHelper.drawRoundedBorder(ctx, sx - 2, syt - 2, swSz + 4, swSz + 4, 5, 0xFFFFFFFF);
            }
        }
        rowY += rowH + gap;

        // 2. Glass Opacity & Roundness
        UiComponents.drawStepperRow(ctx, textRenderer, contentX, rowY, halfW, rowH, "Glass Opacity", Math.round(CrowClientMod.glassOpacity * 100) + "%");
        if (twoCol) UiComponents.drawStepperRow(ctx, textRenderer, contentX + halfW + gap, rowY, halfW, rowH, "Roundness", CrowClientMod.cornerRadius + "px");
        else { rowY += rowH + gap; UiComponents.drawStepperRow(ctx, textRenderer, contentX, rowY, rw, rowH, "Roundness", CrowClientMod.cornerRadius + "px"); }
        rowY += rowH + gap;

        // 3. Voice Announcer & UI Click Sounds
        UiComponents.drawOptionToggle(ctx, textRenderer, contentX, rowY, halfW, rowH, "Voice Announcer (TTS)", CrowClientMod.voiceEnabled, mouseX, mouseY);
        if (twoCol) UiComponents.drawOptionToggle(ctx, textRenderer, contentX + halfW + gap, rowY, halfW, rowH, "UI Click Sounds", CrowClientMod.uiSounds, mouseX, mouseY);
        else { rowY += rowH + gap; UiComponents.drawOptionToggle(ctx, textRenderer, contentX, rowY, rw, rowH, "UI Click Sounds", CrowClientMod.uiSounds, mouseX, mouseY); }
        rowY += rowH + gap;

        // 4. Smart HUD & Discord Playing
        UiComponents.drawOptionToggle(ctx, textRenderer, contentX, rowY, halfW, rowH, "Dynamic Smart HUD", CrowClientMod.smartHud, mouseX, mouseY);
        if (twoCol) UiComponents.drawOptionToggle(ctx, textRenderer, contentX + halfW + gap, rowY, halfW, rowH, "Discord Playing", CrowClientMod.discordRpc, mouseX, mouseY);
        else { rowY += rowH + gap; UiComponents.drawOptionToggle(ctx, textRenderer, contentX, rowY, rw, rowH, "Discord Playing", CrowClientMod.discordRpc, mouseX, mouseY); }
        rowY += rowH + gap;

        // 5. Discord App ID input + live IPC status badge
        DrawHelper.drawGlassCard(ctx, contentX, rowY, rw, rowH, 7, 0xCC0A101D, DiscordRpc.isConnected() ? 0x663BA55D : 0x2E5865F2);
        ctx.drawText(textRenderer, "Discord App ID", contentX + 10, rowY + (rowH - 8) / 2 + 1, 0xFF8EA1FF, true);
        String dStat = DiscordRpc.getStatus();
        int statW = textRenderer.getWidth(dStat) + 12;
        int statCol = DiscordRpc.isConnected() ? 0x3A10B981 : (CrowClientMod.discordRpc ? 0x34FBBF24 : 0x20FFFFFF);
        int statFg = DiscordRpc.isConnected() ? 0xFF6EE7B7 : (CrowClientMod.discordRpc ? 0xFFFDE68A : 0xFF9EB0CC);
        DrawHelper.fillRounded(ctx, contentX + rw - statW - 6, rowY + (rowH - 14) / 2, statW, 14, 4, statCol);
        ctx.drawCenteredTextWithShadow(textRenderer, dStat, contentX + rw - statW / 2 - 6, rowY + (rowH - 7) / 2, statFg);
        if (discordAppIdField != null) {
            int fx = contentX + 94;
            int fw = Math.max(60, rw - 106 - statW);
            discordAppIdField.setX(fx);
            discordAppIdField.setY(rowY + (rowH - 8) / 2 + 1);
            discordAppIdField.setWidth(fw);
            discordAppIdField.visible = (rowY >= scrollTop - 2 && rowY + rowH <= scrollBot + 2);
        }
        rowY += rowH + gap;

        // 6. Test Voice & Chime button
        boolean tHov = inRect(mouseX, mouseY, contentX, rowY, rw, rowH);
        DrawHelper.drawGlassCard(ctx, contentX, rowY, rw, rowH, 7,
                tHov ? CrowClientMod.accentWithAlpha(110) : CrowClientMod.accentWithAlpha(52),
                CrowClientMod.getAccentLight());
        ctx.drawCenteredTextWithShadow(textRenderer, "Test Futuristic Voice & Chime", contentX + rw / 2, rowY + (rowH - 7) / 2, 0xFFFFFFFF);
        rowY += rowH + gap;

        // 7. Ambient Feathers & Auto Reconnect + Delay
        UiComponents.drawOptionToggle(ctx, textRenderer, contentX, rowY, halfW, rowH, "Ambient Feathers", CrowClientMod.ambientFeathers, mouseX, mouseY);
        if (twoCol) UiComponents.drawOptionToggle(ctx, textRenderer, contentX + halfW + gap, rowY, halfW, rowH, "Auto Reconnect", CrowClientMod.autoReconnect, mouseX, mouseY);
        else { rowY += rowH + gap; UiComponents.drawOptionToggle(ctx, textRenderer, contentX, rowY, rw, rowH, "Auto Reconnect", CrowClientMod.autoReconnect, mouseX, mouseY); }
        rowY += rowH + gap;

        UiComponents.drawStepperRow(ctx, textRenderer, contentX, rowY, halfW, rowH, "Reconnect Delay", CrowClientMod.reconnectDelaySec + "s");
        if (twoCol) UiComponents.drawOptionToggle(ctx, textRenderer, contentX + halfW + gap, rowY, halfW, rowH, "All HUD BG", BackgroundManager.allHudHaveBg(), mouseX, mouseY);
        else { rowY += rowH + gap; UiComponents.drawOptionToggle(ctx, textRenderer, contentX, rowY, rw, rowH, "All HUD BG", BackgroundManager.allHudHaveBg(), mouseX, mouseY); }
        rowY += rowH + gap;

        // 8. Custom Live Title Screen & GUI Scale
        UiComponents.drawOptionToggle(ctx, textRenderer, contentX, rowY, halfW, rowH, "Custom Title Screen", CrowClientMod.useCustomTitleScreen, mouseX, mouseY);
        int gsX = twoCol ? contentX + halfW + gap : contentX;
        int gsY = twoCol ? rowY : rowY + rowH + gap;
        DrawHelper.drawGlassCard(ctx, gsX, gsY, halfW, rowH, 7, 0xCC0A101D, 0x24FFFFFF);
        ctx.drawText(textRenderer, "GUI Scale", gsX + 9, gsY + (rowH - 8) / 2 + 1, 0xFFFFFFFF, true);
        int curScale = (client != null && client.options != null) ? client.options.getGuiScale().getValue() : 2;
        int[] vals = { 0, 1, 2, 3 };
        String[] labels = { "A", "1", "2", "3" };
        int bW = compact ? 18 : 22, bGap = 3;
        int bx = gsX + halfW - (vals.length * bW + (vals.length - 1) * bGap) - 6;
        for (int i = 0; i < vals.length; i++) {
            DrawHelper.fillRounded(ctx, bx, gsY + (rowH - 14) / 2, bW, 14, 4, curScale == vals[i] ? CrowClientMod.accentColor : 0xFF1E2534);
            ctx.drawCenteredTextWithShadow(textRenderer, labels[i], bx + bW / 2, gsY + (rowH - 7) / 2, 0xFFFFFFFF);
            bx += bW + bGap;
        }

        ctx.disableScissor();

        if (maxScroll > 0) {
            int barX = contentX + contentW - 4;
            DrawHelper.fillRounded(ctx, barX, scrollTop, 3, viewH, 2, 0x1EFFFFFF);
            int thumbH = Math.max(20, (int) ((viewH / (float) totalH) * viewH));
            int thumbY = scrollTop + (int) ((settingsScroll / maxScroll) * (viewH - thumbH));
            DrawHelper.fillRounded(ctx, barX, thumbY, 3, thumbH, 2, CrowClientMod.accentWithAlpha(210));
        }
    }

    // ==================== CLICK & INPUT HANDLING ====================

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        computeLayout();

        // Right-click opens Config panel directly
        if (button == 1 && activeTab == Tab.MODS && optionsTarget == null && mouseY >= gridTop && mouseY <= gridBottom) {
            List<Module> list = getFilteredModules();
            for (int i = 0; i < list.size(); i++) {
                Module m = list.get(i);
                int r = i / cols, c = i % cols;
                int x = contentX + c * (cardW + cardGap);
                int y = gridTop + r * (cardH + cardGap) - Math.round(scrollOffset);
                if (y + cardH < gridTop || y > gridBottom) continue;
                if (inRect(mouseX, mouseY, x, y, cardW, cardH)) {
                    optionsTarget = m;
                    cfgScroll = 0f; targetCfgScroll = 0f;
                    rebuild();
                    return true;
                }
            }
            return true;
        }

        if (button != 0) return super.mouseClicked(mouseX, mouseY, button);

        if (searchField != null) {
            if (inRect(mouseX, mouseY, searchX, searchY, searchW, searchH)) {
                searchField.setFocused(true);
                setFocused(searchField);
                searchField.mouseClicked(mouseX, mouseY, button);
                return true;
            } else {
                searchField.setFocused(false);
            }
        }

        int closeSz = compact ? 17 : 21;
        int closeX = px + panelW - closeSz - 8;
        int closeY = py + (topH - closeSz) / 2;
        if (inRect(mouseX, mouseY, closeX, closeY, closeSz, closeSz)) {
            close();
            return true;
        }

        int[] tb = getTabBounds(closeX);
        int tabH = compact ? 17 : 21;
        int tabY = py + (topH - tabH) / 2;
        if (inRect(mouseX, mouseY, tb[0], tabY, tb[1], tabH)) { activeTab = Tab.MODS; optionsTarget = null; rebuild(); return true; }
        if (inRect(mouseX, mouseY, tb[2], tabY, tb[3], tabH)) { activeTab = Tab.WAYPOINTS; optionsTarget = null; rebuild(); return true; }
        if (inRect(mouseX, mouseY, tb[4], tabY, tb[5], tabH)) { activeTab = Tab.SETTINGS; optionsTarget = null; rebuild(); return true; }

        // Sidebar clicks
        int sbPad = compact ? 5 : 9;
        int sbBtnW = sideW - sbPad * 2;
        int profY = py + topH + (compact ? 17 : 22);
        int profH = compact ? 17 : 21;
        int profStep = compact ? 20 : 25;
        int sbFooterTop = py + panelH - (compact ? 68 : 84);
        for (ModuleProfile p : CrowClientMod.MODULES.getProfiles()) {
            if (profY + profH > sbFooterTop) break;
            if (inRect(mouseX, mouseY, px + sbPad, profY, sbBtnW, profH)) {
                CrowClientMod.MODULES.switchProfile(p.name);
                CrowClientMod.saveConfig();
                CrowClientMod.playUiClick(1.06f);
                CrowClientMod.pushToast("HUD Profile", p.name, CrowClientMod.getAccentLight());
                return true;
            }
            profY += profStep;
        }

        int hudH = compact ? 18 : 22;
        int hudY = py + panelH - hudH - (compact ? 6 : 8);
        int saveH = compact ? 17 : 20;
        int saveY = hudY - saveH - 4;
        int accH = compact ? 19 : 23;
        int accY = saveY - accH - 4;
        if (inRect(mouseX, mouseY, px + sbPad, accY, sbBtnW, accH)) {
            CrowClientMod.playUiClick(1.06f);
            if (client != null) client.setScreen(new CrowAccountScreen(this));
            return true;
        }
        if (inRect(mouseX, mouseY, px + sbPad, saveY, sbBtnW, saveH)) {
            String newName = "Custom " + (CrowClientMod.MODULES.getProfiles().size() + 1);
            CrowClientMod.MODULES.saveAsNewProfile(newName);
            PresetManager.exportPreset(newName, CrowClientMod.MODULES);
            CrowClientMod.saveConfig();
            CrowClientMod.pushToast("Profile Saved", newName, CrowClientMod.getAccentLight());
            return true;
        }
        if (inRect(mouseX, mouseY, px + sbPad, hudY, sbBtnW, hudH)) {
            if (client != null) client.setScreen(new HudEditorScreen());
            return true;
        }

        if (activeTab == Tab.MODS && optionsTarget == null) {
            return clickModsGrid(mouseX, mouseY);
        } else if (activeTab == Tab.MODS && optionsTarget != null) {
            return clickOptionsPanel(mouseX, mouseY, optionsTarget);
        } else if (activeTab == Tab.WAYPOINTS) {
            return clickWaypointsTab(mouseX, mouseY);
        } else {
            return clickSettingsTab(mouseX, mouseY);
        }
    }

    private boolean clickModsGrid(double mouseX, double mouseY) {
        int[] fc = getFilterChipBounds();
        if (inRect(mouseX, mouseY, fc[0], fc[1], fc[2], fc[3])) { filterMode = FilterMode.ALL; targetScroll = 0; scrollOffset = 0; CrowClientMod.playUiClick(1.04f); return true; }
        if (inRect(mouseX, mouseY, fc[4], fc[1], fc[5], fc[3])) { filterMode = FilterMode.ON; targetScroll = 0; scrollOffset = 0; CrowClientMod.playUiClick(1.04f); return true; }
        if (inRect(mouseX, mouseY, fc[6], fc[1], fc[7], fc[3])) { filterMode = FilterMode.FAV; targetScroll = 0; scrollOffset = 0; CrowClientMod.playUiClick(1.08f); return true; }

        int cx = contentX;
        int maxChipX = fc[0] - 4;
        for (ModuleCategory cat : ModuleCategory.values()) {
            int cw = Math.max(compact ? 24 : 28, textRenderer.getWidth(cat.getLabel()) + (compact ? 7 : 10));
            if (cx + cw > maxChipX) break;
            if (inRect(mouseX, mouseY, cx, chipsY, cw, fc[3])) {
                activeCategory = cat; targetScroll = 0; scrollOffset = 0;
                CrowClientMod.playUiClick(1.04f);
                return true;
            }
            cx += cw + (compact ? 2 : 3);
        }

        if (mouseY >= gridTop && mouseY <= gridBottom) {
            List<Module> list = getFilteredModules();
            int swW = compact ? 24 : 28;
            int footH = compact ? 13 : 15;
            int cfgW = compact ? 34 : 42;
            int bgW = compact ? 22 : 28;
            for (int i = 0; i < list.size(); i++) {
                Module m = list.get(i);
                int r = i / cols, c = i % cols;
                int x = contentX + c * (cardW + cardGap);
                int y = gridTop + r * (cardH + cardGap) - Math.round(scrollOffset);
                if (y + cardH < gridTop || y > gridBottom) continue;

                int starX = x + cardW - 13, starY = y + 13;
                if (inRect(mouseX, mouseY, starX - 8, starY - 8, 16, 16)) {
                    m.toggleFavorite();
                    CrowClientMod.saveConfig();
                    CrowClientMod.playUiClick(m.isFavorite() ? 1.18f : 0.9f);
                    return true;
                }

                int divY = y + cardH - (compact ? 21 : 23);
                int footY = divY + 4;
                int swX = x + cardW - swW - 7;
                if (inRect(mouseX, mouseY, swX - 4, footY - 2, swW + 8, footH + 4)) {
                    m.toggle();
                    DiscordRpc.requestUpdate();
                    CrowClientMod.saveConfig();
                    CrowClientMod.playUiClick(m.isEnabled() ? 1.15f : 0.88f);
                    CrowVoice.speak(m.getName() + (m.isEnabled() ? " enabled" : " disabled"));
                    CrowClientMod.pushToast(m.getName(), m.isEnabled() ? "Enabled" : "Disabled", m.isEnabled() ? 0xFF34D399 : 0xFFFF6B81);
                    return true;
                }
                if (m.isHud() && inRect(mouseX, mouseY, x + 7 + cfgW + 4, footY - 1, bgW, footH + 2)) {
                    m.setShowBackground(!m.isShowBackground());
                    CrowClientMod.saveConfig();
                    CrowClientMod.playUiClick(1.06f);
                    CrowClientMod.pushToast(m.getName(), m.isShowBackground() ? "BG ON" : "No BG", CrowClientMod.getAccentLight());
                    return true;
                }
                if (inRect(mouseX, mouseY, x + 7, footY - 1, cfgW, footH + 2) || inRect(mouseX, mouseY, x, y, cardW, divY - y)) {
                    optionsTarget = m;
                    cfgScroll = 0f; targetCfgScroll = 0f;
                    CrowClientMod.playUiClick(1.05f);
                    rebuild();
                    return true;
                }
            }
        }
        return false;
    }

    private boolean clickOptionsPanel(double mouseX, double mouseY, Module m) {
        int oy = py + topH + (compact ? 6 : 10);
        if (inRect(mouseX, mouseY, contentX, oy, 96, 19)) {
            optionsTarget = null;
            CrowClientMod.playUiClick(0.95f);
            rebuild();
            return true;
        }
        int rstW = 92;
        if (inRect(mouseX, mouseY, contentX + contentW - rstW, oy, rstW, 19)) {
            m.setShowBackground(true);
            m.setTextShadow(true);
            m.setScale(1.0f);
            m.setTextColor(0xFFFFFFFF);
            for (ModuleSetting s : m.getSettings()) s.reset();
            CrowClientMod.saveConfig();
            CrowClientMod.playUiClick(1.08f);
            CrowClientMod.pushToast(m.getName(), "Defaults restored", CrowClientMod.getAccentLight());
            return true;
        }

        int scrollTop = oy + 24;
        int scrollBot = py + panelH - 8;
        if (mouseY < scrollTop || mouseY > scrollBot) return false;

        int viewH = Math.max(40, scrollBot - scrollTop);
        int maxScroll = Math.max(0, computeOptionsHeight(m) - viewH);
        int rw = contentW - (maxScroll > 0 ? 8 : 0);
        int y = scrollTop - Math.round(cfgScroll);

        int headH = compact ? 40 : 48;
        int togW = 54, togX = contentX + rw - togW - 9;
        if (inRect(mouseX, mouseY, togX, y + (headH - 20) / 2, togW, 20)) {
            m.toggle();
            DiscordRpc.requestUpdate();
            CrowClientMod.saveConfig();
            CrowClientMod.playUiClick(m.isEnabled() ? 1.15f : 0.88f);
            CrowVoice.speak(m.getName() + (m.isEnabled() ? " enabled" : " disabled"));
            CrowClientMod.pushToast(m.getName(), m.isEnabled() ? "Enabled" : "Disabled", m.isEnabled() ? 0xFF34D399 : 0xFFFF6B81);
            return true;
        }
        y += headH + 7 + (m.isHud() ? 42 : 28) + 9;

        if (!m.getSettings().isEmpty()) {
            y += 12;
            int rowH = 26, gap = 6;
            for (ModuleSetting s : m.getSettings()) {
                if (s.getType() == ModuleSetting.Type.BOOLEAN) {
                    if (inRect(mouseX, mouseY, contentX, y, rw, rowH)) {
                        s.setBool(!s.getBool());
                        CrowClientMod.saveConfig();
                        CrowClientMod.playUiClick(s.getBool() ? 1.1f : 0.9f);
                        return true;
                    }
                } else if (s.getType() == ModuleSetting.Type.NUMBER) {
                    int plusX = contentX + rw - 24;
                    int minusX = plusX - 102;
                    int trackX = minusX + 20, trackW = 76;
                    if (inRect(mouseX, mouseY, minusX, y + (rowH - 15) / 2, 16, 15)) {
                        s.setNumber(s.getNumber() - s.getStep());
                        CrowClientMod.saveConfig();
                        CrowClientMod.playUiClick(0.92f);
                        return true;
                    }
                    if (inRect(mouseX, mouseY, plusX, y + (rowH - 15) / 2, 16, 15)) {
                        s.setNumber(s.getNumber() + s.getStep());
                        CrowClientMod.saveConfig();
                        CrowClientMod.playUiClick(1.1f);
                        return true;
                    }
                    if (inRect(mouseX, mouseY, trackX, y + 4, trackW, rowH - 8)) {
                        double frac = Math.max(0.0, Math.min(1.0, (mouseX - trackX) / (double) trackW));
                        double val = s.getMin() + frac * (s.getMax() - s.getMin());
                        double snapped = Math.round(val / s.getStep()) * s.getStep();
                        s.setNumber(snapped);
                        CrowClientMod.saveConfig();
                        CrowClientMod.playUiClick(1.04f);
                        return true;
                    }
                } else if (s.getType() == ModuleSetting.Type.COLOR) {
                    int swSz = 12, swStep = 16;
                    int swStart = contentX + rw - (COLOR_SWATCHES.length * swStep) - 8;
                    for (int i = 0; i < COLOR_SWATCHES.length; i++) {
                        if (inRect(mouseX, mouseY, swStart + i * swStep - 2, y + (rowH - swSz) / 2 - 2, swSz + 4, swSz + 4)) {
                            s.setColor(COLOR_SWATCHES[i]);
                            CrowClientMod.saveConfig();
                            CrowClientMod.playUiClick(1.08f);
                            return true;
                        }
                    }
                }
                y += rowH + gap;
            }
            y += 4;
        }

        // Appearance & Style
        y += 12;
        int optH = 26, optGap = 6;
        boolean twoCol = rw >= 340;
        int colW = twoCol ? (rw - optGap) / 2 : rw;
        if (inRect(mouseX, mouseY, contentX, y, colW, optH)) {
            m.setShowBackground(!m.isShowBackground()); CrowClientMod.saveConfig(); CrowClientMod.playUiClick(1.06f); return true;
        }
        int s2x = twoCol ? contentX + colW + optGap : contentX;
        int s2y = twoCol ? y : y + optH + optGap;
        if (inRect(mouseX, mouseY, s2x, s2y, colW, optH)) {
            m.setTextShadow(!m.isTextShadow()); CrowClientMod.saveConfig(); CrowClientMod.playUiClick(1.04f); return true;
        }
        int r2y = s2y + optH + optGap;
        if (inRect(mouseX, mouseY, contentX + colW - 80, r2y + (optH - 15) / 2, 24, 15)) { m.setScale(1.0f); CrowClientMod.saveConfig(); CrowClientMod.playUiClick(1.0f); return true; }
        if (inRect(mouseX, mouseY, contentX + colW - 51, r2y + (optH - 15) / 2, 20, 15)) { m.setScale(m.getScale() - 0.1f); CrowClientMod.saveConfig(); CrowClientMod.playUiClick(0.92f); return true; }
        if (inRect(mouseX, mouseY, contentX + colW - 26, r2y + (optH - 15) / 2, 20, 15)) { m.setScale(m.getScale() + 0.1f); CrowClientMod.saveConfig(); CrowClientMod.playUiClick(1.1f); return true; }

        int c2x = twoCol ? contentX + colW + optGap : contentX;
        int c2y = twoCol ? r2y : r2y + optH + optGap;
        int swSz = 11, swStep = 14;
        int swStart = c2x + colW - (COLOR_SWATCHES.length * swStep) - 6;
        for (int i = 0; i < COLOR_SWATCHES.length; i++) {
            if (inRect(mouseX, mouseY, swStart + i * swStep - 2, c2y + (optH - swSz) / 2 - 2, swSz + 4, swSz + 4)) {
                m.setTextColor(COLOR_SWATCHES[i]); CrowClientMod.saveConfig(); CrowClientMod.playUiClick(1.08f); return true;
            }
        }
        return false;
    }

    private boolean clickWaypointsTab(double mouseX, double mouseY) {
        int sy = py + topH + (compact ? 8 : 12);
        int addW = compact ? 74 : 112;
        if (inRect(mouseX, mouseY, contentX + contentW - addW - 2, sy, addW, 20)) {
            if (client != null && client.player != null && client.world != null) {
                String wpName = "Pin " + (CrowClientMod.WAYPOINTS.getAll().size() + 1);
                CrowClientMod.WAYPOINTS.add(new Waypoint(wpName,
                        client.player.getBlockX(), client.player.getBlockY(), client.player.getBlockZ(),
                        client.world.getRegistryKey().getValue().getPath(), CrowClientMod.accentColor));
                CrowClientMod.saveConfig();
                CrowClientMod.playUiClick(1.1f);
                CrowVoice.speak("Waypoint saved");
                CrowClientMod.pushToast("Waypoint Saved", wpName, CrowClientMod.getAccentLight());
            } else {
                CrowClientMod.pushToast("Waypoints", "Join a world to pin position", 0xFFFBBF24);
            }
            return true;
        }
        int wy = sy + 28, rowH = compact ? 24 : 28;
        for (int i = 0; i < CrowClientMod.WAYPOINTS.getAll().size(); i++) {
            if (wy + rowH > py + panelH - 8) break;
            Waypoint wp = CrowClientMod.WAYPOINTS.getAll().get(i);
            if (inRect(mouseX, mouseY, contentX + contentW - 76, wy + (rowH - 16) / 2, 44, 16)) { wp.enabled = !wp.enabled; CrowClientMod.saveConfig(); return true; }
            if (inRect(mouseX, mouseY, contentX + contentW - 26, wy + (rowH - 16) / 2, 16, 16)) { CrowClientMod.WAYPOINTS.remove(i); CrowClientMod.saveConfig(); return true; }
            wy += rowH + 6;
        }
        return false;
    }

    private boolean clickSettingsTab(double mouseX, double mouseY) {
        int sy = py + topH + (compact ? 7 : 10);
        int scrollTop = sy + (compact ? 12 : 16);
        int scrollBot = py + panelH - 8;
        if (mouseY < scrollTop || mouseY > scrollBot) return false;

        int viewH = Math.max(40, scrollBot - scrollTop);
        int maxScroll = Math.max(0, computeSettingsHeight() - viewH);
        int rowY = scrollTop - Math.round(settingsScroll);
        int rowH = compact ? 18 : 22;
        int gap = compact ? 3 : 5;
        int rw = contentW - (maxScroll > 0 ? 10 : 4);
        boolean twoCol = rw >= 350;
        int halfW = twoCol ? (rw - gap) / 2 : rw;

        // 1. Theme swatches
        int swSz = compact ? 11 : 13, swStep = swSz + 6;
        int swStart = contentX + rw - (CrowClientMod.ACCENT_PRESETS.length * swStep) - 6;
        for (int i = 0; i < CrowClientMod.ACCENT_PRESETS.length; i++) {
            if (inRect(mouseX, mouseY, swStart + i * swStep - 2, rowY + (rowH - swSz) / 2 - 2, swSz + 4, swSz + 4)) {
                CrowClientMod.accentColor = CrowClientMod.ACCENT_PRESETS[i];
                CrowClientMod.saveConfig();
                CrowClientMod.playUiClick(1.1f);
                CrowClientMod.pushToast("Theme Updated", CrowClientMod.ACCENT_NAMES[i], CrowClientMod.getAccentLight());
                return true;
            }
        }
        rowY += rowH + gap;

        // 2. Glass Opacity & Roundness
        if (inRect(mouseX, mouseY, contentX + halfW - 48, rowY + (rowH - 15) / 2, 20, 15)) { CrowClientMod.glassOpacity = Math.max(0.25f, CrowClientMod.glassOpacity - 0.05f); CrowClientMod.saveConfig(); CrowClientMod.playUiClick(0.9f); return true; }
        if (inRect(mouseX, mouseY, contentX + halfW - 24, rowY + (rowH - 15) / 2, 20, 15)) { CrowClientMod.glassOpacity = Math.min(0.90f, CrowClientMod.glassOpacity + 0.05f); CrowClientMod.saveConfig(); CrowClientMod.playUiClick(1.1f); return true; }
        int rx2 = twoCol ? contentX + halfW + gap : contentX;
        int ry2 = twoCol ? rowY : rowY + rowH + gap;
        if (inRect(mouseX, mouseY, rx2 + halfW - 48, ry2 + (rowH - 15) / 2, 20, 15)) { CrowClientMod.cornerRadius = Math.max(4, CrowClientMod.cornerRadius - 2); CrowClientMod.saveConfig(); CrowClientMod.playUiClick(0.9f); return true; }
        if (inRect(mouseX, mouseY, rx2 + halfW - 24, ry2 + (rowH - 15) / 2, 20, 15)) { CrowClientMod.cornerRadius = Math.min(18, CrowClientMod.cornerRadius + 2); CrowClientMod.saveConfig(); CrowClientMod.playUiClick(1.1f); return true; }
        rowY = ry2 + rowH + gap;

        // 3. Voice Announcer & UI Click Sounds
        if (inRect(mouseX, mouseY, contentX, rowY, halfW, rowH)) {
            CrowClientMod.voiceEnabled = !CrowClientMod.voiceEnabled;
            CrowClientMod.saveConfig();
            if (CrowClientMod.voiceEnabled) CrowVoice.speak("Voice announcer active", true);
            return true;
        }
        int ux = twoCol ? contentX + halfW + gap : contentX;
        int uy = twoCol ? rowY : rowY + rowH + gap;
        if (inRect(mouseX, mouseY, ux, uy, halfW, rowH)) { CrowClientMod.uiSounds = !CrowClientMod.uiSounds; CrowClientMod.saveConfig(); return true; }
        rowY = uy + rowH + gap;

        // 4. Smart HUD & Discord Playing
        if (inRect(mouseX, mouseY, contentX, rowY, halfW, rowH)) { CrowClientMod.smartHud = !CrowClientMod.smartHud; CrowClientMod.saveConfig(); CrowClientMod.playUiClick(1.05f); return true; }
        int dx = twoCol ? contentX + halfW + gap : contentX;
        int dy = twoCol ? rowY : rowY + rowH + gap;
        if (inRect(mouseX, mouseY, dx, dy, halfW, rowH)) {
            CrowClientMod.discordRpc = !CrowClientMod.discordRpc;
            DiscordRpc.requestUpdate();
            CrowClientMod.saveConfig();
            CrowClientMod.playUiClick(1.05f);
            CrowClientMod.pushToast("Discord Playing", CrowClientMod.discordRpc ? DiscordRpc.getStatus() : "Hidden", 0xFF5865F2);
            return true;
        }
        rowY = dy + rowH + gap;

        // 5. Discord App ID field click-to-focus
        if (inRect(mouseX, mouseY, contentX, rowY, rw, rowH)) {
            if (discordAppIdField != null) {
                setFocused(discordAppIdField);
                discordAppIdField.setFocused(true);
            }
            return true;
        }
        rowY += rowH + gap;

        // 6. Test Futuristic Voice & Chime
        if (inRect(mouseX, mouseY, contentX, rowY, rw, rowH)) {
            CrowClientMod.playChime();
            CrowVoice.speak("Welcome to Crow Client. All systems online.", true);
            CrowClientMod.pushToast("Audio Test", "Playing chime & voice", CrowClientMod.getAccentLight());
            return true;
        }
        rowY += rowH + gap;

        // 7. Ambient Feathers & Auto Reconnect
        if (inRect(mouseX, mouseY, contentX, rowY, halfW, rowH)) { CrowClientMod.ambientFeathers = !CrowClientMod.ambientFeathers; CrowClientMod.saveConfig(); CrowClientMod.playUiClick(1.05f); return true; }
        int arx = twoCol ? contentX + halfW + gap : contentX;
        int ary = twoCol ? rowY : rowY + rowH + gap;
        if (inRect(mouseX, mouseY, arx, ary, halfW, rowH)) {
            CrowClientMod.autoReconnect = !CrowClientMod.autoReconnect;
            var ar = CrowClientMod.MODULES.get("auto_reconnect");
            if (ar != null) ar.setEnabled(CrowClientMod.autoReconnect);
            CrowClientMod.saveConfig(); CrowClientMod.playUiClick(1.05f); return true;
        }
        rowY = ary + rowH + gap;

        // Delay & All HUD BG
        if (inRect(mouseX, mouseY, contentX + halfW - 48, rowY + (rowH - 15) / 2, 20, 15)) { CrowClientMod.reconnectDelaySec = Math.max(1, CrowClientMod.reconnectDelaySec - 2); CrowClientMod.saveConfig(); return true; }
        if (inRect(mouseX, mouseY, contentX + halfW - 24, rowY + (rowH - 15) / 2, 20, 15)) { CrowClientMod.reconnectDelaySec = Math.min(30, CrowClientMod.reconnectDelaySec + 2); CrowClientMod.saveConfig(); return true; }
        int bgx = twoCol ? contentX + halfW + gap : contentX;
        int bgy = twoCol ? rowY : rowY + rowH + gap;
        if (inRect(mouseX, mouseY, bgx, bgy, halfW, rowH)) {
            BackgroundManager.setAllHudBackgrounds(!BackgroundManager.allHudHaveBg());
            CrowClientMod.playUiClick(1.08f);
            return true;
        }
        rowY = bgy + rowH + gap;

        // 8. Custom Title Screen & GUI Scale
        if (inRect(mouseX, mouseY, contentX, rowY, halfW, rowH)) {
            CrowClientMod.useCustomTitleScreen = !CrowClientMod.useCustomTitleScreen;
            CrowClientMod.saveConfig();
            CrowClientMod.playUiClick(1.05f);
            return true;
        }
        int gsX = twoCol ? contentX + halfW + gap : contentX;
        int gsY = twoCol ? rowY : rowY + rowH + gap;
        int[] vals = { 0, 1, 2, 3 };
        int bW = compact ? 18 : 22, bGap = 3;
        int bx = gsX + halfW - (vals.length * bW + (vals.length - 1) * bGap) - 6;
        for (int val : vals) {
            if (inRect(mouseX, mouseY, bx, gsY + (rowH - 14) / 2, bW, 14)) {
                if (client != null && client.options != null) {
                    client.options.getGuiScale().setValue(val);
                    client.options.write();
                    client.onResolutionChanged();
                    CrowClientMod.playUiClick(1.0f);
                }
                return true;
            }
            bx += bW + bGap;
        }
        return false;
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (discordAppIdField != null && discordAppIdField.isFocused()) {
            if (keyCode == 256 || keyCode == 257) {
                discordAppIdField.setFocused(false);
                DiscordRpc.requestUpdate();
                CrowClientMod.saveConfig();
                return true;
            }
            return discordAppIdField.keyPressed(keyCode, scanCode, modifiers);
        }
        if (searchField != null && searchField.isFocused()) {
            if (keyCode == 256) { searchField.setFocused(false); return true; }
            return searchField.keyPressed(keyCode, scanCode, modifiers);
        }
        if (keyCode == 256 && optionsTarget != null) {
            optionsTarget = null;
            rebuild();
            return true;
        }
        if (CrowClientMod.MENU_KEY != null && CrowClientMod.MENU_KEY.matchesKey(keyCode, scanCode)) {
            close();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean charTyped(char chr, int modifiers) {
        if (discordAppIdField != null && discordAppIdField.isFocused()) {
            if (chr >= '0' && chr <= '9') return discordAppIdField.charTyped(chr, modifiers);
            return true;
        }
        if (searchField != null && searchField.isFocused()) return searchField.charTyped(chr, modifiers);
        return super.charTyped(chr, modifiers);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
        if (activeTab == Tab.MODS && optionsTarget == null) {
            targetScroll = Math.max(0f, targetScroll - (float) (verticalAmount * 36.0));
            return true;
        }
        if (activeTab == Tab.MODS && optionsTarget != null) {
            targetCfgScroll = Math.max(0f, targetCfgScroll - (float) (verticalAmount * 28.0));
            return true;
        }
        if (activeTab == Tab.SETTINGS) {
            targetSettingsScroll = Math.max(0f, targetSettingsScroll - (float) (verticalAmount * 28.0));
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount);
    }

    private String trimToWidth(String text, int maxW) {
        if (text == null) return "";
        if (maxW <= 10 || textRenderer.getWidth(text) <= maxW) return text;
        String s = text;
        while (s.length() > 1 && textRenderer.getWidth(s + "..") > maxW) s = s.substring(0, s.length() - 1);
        return s + "..";
    }

    private static boolean inRect(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx <= x + w && my >= y && my <= y + h;
    }

    @Override
    public void close() {
        CrowClientMod.saveConfig();
        if (client != null) client.setScreen(parent);
        else super.close();
    }
}
