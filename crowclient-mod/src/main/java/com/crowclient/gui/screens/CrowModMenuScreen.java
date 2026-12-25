package com.crowclient.gui.screens;

import com.crowclient.CrowClientMod;
import com.crowclient.account.AccountManager;
import com.crowclient.account.CrowAccountScreen;
import com.crowclient.background.BackgroundManager;
import com.crowclient.gui.components.UiComponents;
import com.crowclient.hud.HudRenderer;
import com.crowclient.preset.PresetManager;
import com.crowclient.render.DrawHelper;
import com.crowclient.module.Module;
import com.crowclient.module.ModuleCategory;
import com.crowclient.module.ModuleProfile;
import com.crowclient.waypoint.Waypoint;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.text.Text;

import java.util.ArrayList;
import java.util.List;

/**
 * Crow Client Mod v4.0 — See-through frosted-glass Right Shift Mod Menu.
 * - Real studio-rendered 3D artwork thumbnails for every mod card (no flat symbol boxes!).
 * - Clean horizontal card footer with Edit button + sliding toggle switch.
 * - Blurs ONLY the background behind the menu so NPCs/world stay softly visible.
 * - Dynamic Accent Theme engine, ON filter, live enabled counter, and right-click Options.
 */
public class CrowModMenuScreen extends Screen {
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
            0xFFFFFFFF, 0xFF4C9BFF, 0xFF3DD68C, 0xFFA86BFF, 0xFFFFC145, 0xFFFF5E7E, 0xFF2AD4E8, 0xFFFF8838
    };

    private enum Tab { MODS, SETTINGS, WAYPOINTS }

    private final Screen parent;
    private Tab activeTab = Tab.MODS;
    private ModuleCategory activeCategory = ModuleCategory.ALL;
    private boolean onOnly = false;
    private TextFieldWidget searchField;
    private String searchQuery = "";
    private float scrollOffset = 0f;
    private float targetScroll = 0f;
    private Module optionsTarget = null;

    // Shared responsive layout coordinates
    private boolean compact;
    private int px, py, panelW, panelH, topH, sideW, contentX, contentW;
    private int searchX, searchY, searchW, searchH, chipsY, gridTop, gridBottom;
    private int cols, cardW, cardH, cardGap;

    public CrowModMenuScreen() {
        this(null);
    }

    public CrowModMenuScreen(Screen parent) {
        super(Text.literal("Crow Client Mod Menu"));
        this.parent = parent;
    }

    private void computeLayout() {
        compact = width < 560 || height < 310;
        panelW = Math.max(300, Math.min(width - (compact ? 14 : 36), 780));
        panelH = Math.max(190, Math.min(height - (compact ? 12 : 36), 440));
        px = (width - panelW) / 2;
        py = (height - panelH) / 2;

        topH = compact ? 32 : 42;
        sideW = compact ? 88 : 136;
        int pad = compact ? 7 : 12;
        contentX = px + sideW + pad;
        contentW = (px + panelW) - contentX - pad;

        if (compact) {
            searchX = contentX;
            searchY = py + topH + 6;
            searchW = contentW;
            searchH = 18;
            chipsY = searchY + 23;
            gridTop = chipsY + 23;
        } else {
            searchW = Math.min(148, Math.max(106, contentW / 3));
            searchH = 20;
            searchX = contentX + contentW - searchW;
            searchY = py + topH + 8;
            chipsY = searchY;
            gridTop = py + topH + 36;
        }
        gridBottom = py + panelH - (compact ? 8 : 12);

        cardGap = compact ? 6 : 10;
        int areaW = contentW - 8;
        if (areaW < 220) cols = 1;
        else if (areaW < 420) cols = 2;
        else cols = 3;
        cardW = Math.max(96, (areaW - cardGap * (cols - 1)) / cols);
        cardH = compact ? 100 : 138;

        if (searchField != null) {
            searchField.setX(searchX + 7);
            searchField.setY(searchY + (searchH - 8) / 2 + 1);
            searchField.setWidth(Math.max(40, searchW - 14));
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
                    Math.max(40, searchW - 14),
                    12,
                    Text.literal("Search")
            );
            searchField.setDrawsBackground(false);
            searchField.setText(searchQuery);
            searchField.setPlaceholder(Text.literal(compact ? "Search mods..." : "Search " + CrowClientMod.MODULES.getAll().size() + " mods..."));
            searchField.setChangedListener(s -> {
                searchQuery = s;
                targetScroll = 0f;
                scrollOffset = 0f;
            });
            addSelectableChild(searchField);
        } else {
            searchField = null;
        }
    }

    private void rebuild() {
        clearChildren();
        init();
    }

    @Override
    public void renderBackground(DrawContext ctx, int mouseX, int mouseY, float delta) {
        // Handled explicitly at the very top of render() so ONLY the background blurs,
        // never the Crow Mod Menu itself!
    }

    private void renderFrostedBackdrop(DrawContext ctx, int mouseX, int mouseY, float delta) {
        if (client != null && client.world == null) {
            // Opened from Home: softly blurred cabin wallpaper staying clearly recognizable
            CrowTitleScreen.drawWallpaperCover(ctx, CrowTitleScreen.HOME_BG_BLUR, width, height, true);
            ctx.fill(0, 0, width, height, 0x30060A12);
        } else {
            // Opened in-game with Right Shift: real MC blur so NPCs & world show through in soft blur
            try {
                super.renderBackground(ctx, mouseX, mouseY, delta);
            } catch (Throwable ignored) {
                ctx.fillGradient(0, 0, width, height, 0x80060911, 0x90040508);
            }
            ctx.fill(0, 0, width, height, 0x26060A12);
        }
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        computeLayout();

        // Smooth scroll interpolation
        scrollOffset += (targetScroll - scrollOffset) * 0.28f;

        // 1. Blurred backdrop FIRST (before any menu pixels are drawn!)
        renderFrostedBackdrop(ctx, mouseX, mouseY, delta);

        // 1b. Subtle ambient drifting crow feathers behind edges
        if (CrowClientMod.ambientFeathers) {
            double now = System.currentTimeMillis() / 1000.0;
            for (int i = 0; i < 4; i++) {
                float baseX = (i == 0 ? 0.08f : i == 1 ? 0.92f : i == 2 ? 0.16f : 0.85f) * width;
                float fy = (float) (((0.18 * i + now * (0.032 + i * 0.006)) % 1.15) - 0.08) * height;
                float fx = baseX + (float) Math.sin(now * 0.7 + i * 1.9) * 14f;
                DrawHelper.drawCrowFeather(ctx, fx, fy, 0.9f, 0.5f + (float) Math.sin(now * 0.8 + i) * 0.35f, 0x3C0B101B);
            }
        }

        // 2. See-through frosted glass panel using Live Glass Opacity & Corner Roundness!
        int panelR = compact ? Math.min(12, CrowClientMod.cornerRadius) : CrowClientMod.cornerRadius;
        DrawHelper.drawGlassCard(ctx, px, py, panelW, panelH, panelR, CrowClientMod.panelBg(0x090D16), 0x5CFFFFFF);

        // Translucent top bar strip & hairline divider
        DrawHelper.fillRounded(ctx, px + 1, py + 1, panelW - 2, topH - 1, Math.max(3, panelR - 1), 0x5E06080E);
        ctx.fill(px + 1, py + topH, px + panelW - 1, py + topH + 1, 0x28FFFFFF);

        // Logo + Brand (pure vector Crow emblem, zero images!)
        int logoSz = compact ? 18 : 22;
        int logoCY = py + topH / 2;
        DrawHelper.drawCrowEmblem(ctx, px + 10 + logoSz / 2f, logoCY, logoSz, CrowClientMod.accentColor);
        int brandTextY = py + (topH - 8) / 2 + 1;
        if (!compact) {
            ctx.drawText(textRenderer, "CROW", px + 38, brandTextY, 0xFFFFFFFF, true);
            ctx.drawText(textRenderer, "CLIENT", px + 38 + textRenderer.getWidth("CROW "), brandTextY, CrowClientMod.getAccentLight(), true);
        } else {
            ctx.drawText(textRenderer, "CROW", px + 33, brandTextY, 0xFFFFFFFF, true);
        }

        // Top nav tabs — positioned strictly inside [tabStartX, closeX - 6]
        int closeSz = compact ? 18 : 22;
        int closeX = px + panelW - closeSz - 8;
        int closeY = py + (topH - closeSz) / 2;
        int[] tabBounds = getTabBounds(closeX);
        int tabH = compact ? 18 : 22;
        int tabY = py + (topH - tabH) / 2;
        drawTabButton(ctx, tabBounds[0], tabY, tabBounds[1], tabH, "MODS", activeTab == Tab.MODS, mouseX, mouseY);
        drawTabButton(ctx, tabBounds[2], tabY, tabBounds[3], tabH, compact ? "CONFIG" : "SETTINGS", activeTab == Tab.SETTINGS, mouseX, mouseY);
        drawTabButton(ctx, tabBounds[4], tabY, tabBounds[5], tabH, compact ? "POINTS" : "WAYPOINTS", activeTab == Tab.WAYPOINTS, mouseX, mouseY);

        // Close X button
        boolean closeHov = inRect(mouseX, mouseY, closeX, closeY, closeSz, closeSz);
        DrawHelper.drawGlassCard(ctx, closeX, closeY, closeSz, closeSz, 6, closeHov ? 0xA8BE3450 : 0x2EFFFFFF, closeHov ? 0xFFFF6B81 : 0x36FFFFFF);
        DrawHelper.drawIconClose(ctx, closeX + closeSz / 2, closeY + closeSz / 2, 0xFFFFFFFF);

        // Sidebar divider
        ctx.fill(px + sideW, py + topH + 1, px + sideW + 1, py + panelH - 1, 0x1AFFFFFF);

        // Sidebar profiles
        int sbPad = compact ? 6 : 10;
        int sbBtnW = sideW - sbPad * 2;
        int profY = py + topH + (compact ? 18 : 24);
        ctx.drawText(textRenderer, "HUD PROFILES", px + sbPad + 2, py + topH + (compact ? 7 : 10), 0xFF7B8599, true);
        int profH = compact ? 18 : 22;
        int profStep = compact ? 22 : 27;
        int sbFooterTop = py + panelH - (compact ? 72 : 90);
        ModuleProfile hoveredProfile = null;
        int hovProfY = profY;
        for (ModuleProfile p : CrowClientMod.MODULES.getProfiles()) {
            if (profY + profH > sbFooterTop) break;
            boolean active = p.name.equals(CrowClientMod.MODULES.getActiveProfileName());
            boolean hov = inRect(mouseX, mouseY, px + sbPad, profY, sbBtnW, profH);
            if (hov && !compact) {
                hoveredProfile = p;
                hovProfY = profY;
            }
            int bg = active ? CrowClientMod.accentWithAlpha(185) : (hov ? 0x28FFFFFF : 0x12FFFFFF);
            int bd = active ? CrowClientMod.getAccentLight() : 0x20FFFFFF;
            DrawHelper.drawGlassCard(ctx, px + sbPad, profY, sbBtnW, profH, 6, bg, bd);
            if (active) ctx.fill(px + sbPad + 4, profY + 5, px + sbPad + 6, profY + profH - 5, 0xFFFFFFFF);
            String label = trimToWidth(p.name, sbBtnW - 14);
            ctx.drawText(textRenderer, label, px + sbPad + (active ? 10 : 7), profY + (profH - 8) / 2 + 1, active ? 0xFFFFFFFF : 0xFFCBD5E1, true);
            profY += profStep;
        }

        // Bottom sidebar actions: Account Switcher + Save Profile + Edit HUD
        int saveH = compact ? 18 : 22;
        int hudH = compact ? 20 : 23;
        int hudY = py + panelH - hudH - (compact ? 6 : 8);
        int saveY = hudY - saveH - (compact ? 4 : 5);
        int accBtnH = compact ? 20 : 24;
        int accBtnY = saveY - accBtnH - (compact ? 4 : 5);
        String activeUser = AccountManager.getActiveUsername(client);
        boolean accHov = inRect(mouseX, mouseY, px + sbPad, accBtnY, sbBtnW, accBtnH);
        DrawHelper.drawGlassCard(ctx, px + sbPad, accBtnY, sbBtnW, accBtnH, 6,
                accHov ? 0x36FFFFFF : 0x1AFFFFFF,
                accHov ? CrowClientMod.getAccentLight() : 0x32FFFFFF);
        int avSz = compact ? 12 : 14;
        DrawHelper.drawPlayerAvatar(ctx, activeUser, px + sbPad + 4, accBtnY + (accBtnH - avSz) / 2, avSz);
        String accTxt = trimToWidth(activeUser, sbBtnW - avSz - 20);
        ctx.drawText(textRenderer, accTxt, px + sbPad + avSz + 8, accBtnY + (accBtnH - 8) / 2 + 1, 0xFFF1F5F9, true);
        ctx.drawText(textRenderer, "⇄", px + sbPad + sbBtnW - 11, accBtnY + (accBtnH - 8) / 2 + 1, CrowClientMod.getAccentLight(), false);

        boolean saveHov = inRect(mouseX, mouseY, px + sbPad, saveY, sbBtnW, saveH);
        DrawHelper.drawGlassCard(ctx, px + sbPad, saveY, sbBtnW, saveH, 6, saveHov ? 0x36FFFFFF : 0x18FFFFFF, 0x30FFFFFF);
        ctx.drawCenteredTextWithShadow(textRenderer, compact ? "+ SAVE" : "+ SAVE PROFILE", px + sideW / 2, saveY + (saveH - 8) / 2 + 1, 0xFFDDE5F2);

        boolean hudHov = inRect(mouseX, mouseY, px + sbPad, hudY, sbBtnW, hudH);
        DrawHelper.drawGlassCard(ctx, px + sbPad, hudY, sbBtnW, hudH, 6, hudHov ? CrowClientMod.accentWithAlpha(245) : CrowClientMod.accentWithAlpha(210), CrowClientMod.getAccentLight());
        ctx.drawCenteredTextWithShadow(textRenderer, compact ? "EDIT HUD" : "EDIT HUD LAYOUT", px + sideW / 2, hudY + (hudH - 8) / 2 + 1, 0xFFFFFFFF);

        // Main content area
        if (activeTab == Tab.MODS && optionsTarget == null) {
            renderModsGrid(ctx, mouseX, mouseY);
        } else if (activeTab == Tab.MODS && optionsTarget != null) {
            renderOptionsPanel(ctx, optionsTarget, mouseX, mouseY);
        } else if (activeTab == Tab.SETTINGS) {
            renderSettingsTab(ctx, mouseX, mouseY);
        } else if (activeTab == Tab.WAYPOINTS) {
            renderWaypointsTab(ctx, mouseX, mouseY);
        }

        // Render searchField cleanly ON TOP of its rounded pill (NO super.render blur!)
        if (searchField != null) {
            searchField.render(ctx, mouseX, mouseY, delta);
        }

        // Live Profile Preview Hover Card (floating cleanly next to hovered sidebar profile)
        if (hoveredProfile != null) {
            renderProfileHoverCard(ctx, hoveredProfile, px + sideW + 6, hovProfY);
        }

        // Render toasts on top when opened from Title Screen (in-game renders them via HudRenderCallback)
        if (client != null && client.world == null) {
            HudRenderer.renderToasts(ctx, client);
        }
    }

    private void renderProfileHoverCard(DrawContext ctx, ModuleProfile p, int x, int y) {
        int enabledCount = 0;
        List<String> highlights = new ArrayList<>();
        for (Module m : CrowClientMod.MODULES.getAll()) {
            Boolean on = p.enabledStates.get(m.getId());
            if (on != null && on) {
                enabledCount++;
                if (highlights.size() < 4 && (m.isHud() || m.getCategory() == ModuleCategory.PVP)) {
                    highlights.add(m.getName());
                }
            }
        }
        int cw = 148;
        int ch = 34 + highlights.size() * 12;
        int cy = Math.min(y, py + panelH - ch - 8);
        DrawHelper.drawGlassCard(ctx, x, cy, cw, ch, 9, 0xEC090D16, CrowClientMod.getAccentLight());
        DrawHelper.drawCrowWingMark(ctx, x + cw - 12, cy + 10, CrowClientMod.getAccentLight());
        ctx.drawText(textRenderer, trimToWidth(p.name, cw - 28), x + 9, cy + 7, 0xFFFFFFFF, true);
        ctx.drawText(textRenderer, enabledCount + " mods enabled", x + 9, cy + 19, CrowClientMod.getAccentLight(), true);
        int ly = cy + 31;
        for (String hName : highlights) {
            ctx.drawText(textRenderer, "• " + trimToWidth(hName, cw - 20), x + 9, ly, 0xFFD8E4F5, true);
            ly += 12;
        }
    }

    private int[] getTabBounds(int closeX) {
        int tabStart = px + sideW + (compact ? 6 : 12);
        int gap = compact ? 4 : 6;
        int w0 = compact ? 42 : 60;
        int w1 = compact ? 48 : 74;
        int w2 = compact ? 48 : 80;
        int avail = closeX - 6 - tabStart;
        if (w0 + w1 + w2 + gap * 2 > avail) {
            int each = Math.max(32, (avail - gap * 2) / 3);
            w0 = each;
            w1 = each;
            w2 = each;
        }
        return new int[]{ tabStart, w0, tabStart + w0 + gap, w1, tabStart + w0 + w1 + gap * 2, w2 };
    }

    private void drawTabButton(DrawContext ctx, int x, int y, int w, int h, String label, boolean active, int mx, int my) {
        boolean hov = inRect(mx, my, x, y, w, h);
        int bg = active ? CrowClientMod.accentWithAlpha(225) : (hov ? 0x2AFFFFFF : 0x12FFFFFF);
        int bd = active ? CrowClientMod.getAccentLight() : 0x24FFFFFF;
        DrawHelper.drawGlassCard(ctx, x, y, w, h, 6, bg, bd);
        ctx.drawCenteredTextWithShadow(textRenderer, trimToWidth(label, w - 6), x + w / 2, y + (h - 8) / 2 + 1, active ? 0xFFFFFFFF : 0xFFB8C2D4);
    }

    private List<Module> getFilteredModules() {
        List<Module> raw = CrowClientMod.MODULES.getByCategoryAndSearch(activeCategory, searchQuery);
        if (!onOnly) return raw;
        List<Module> out = new ArrayList<>();
        for (Module m : raw) {
            if (m.isEnabled()) out.add(m);
        }
        return out;
    }

    private int[] getOnOnlyChipBounds() {
        int chipH = compact ? 18 : 20;
        int ow = compact ? 40 : 48;
        int maxRight = compact ? (contentX + contentW) : (searchX - 6);
        int ox = maxRight - ow;
        return new int[]{ ox, chipsY, ow, chipH };
    }

    private int countEnabled() {
        int n = 0;
        for (Module m : CrowClientMod.MODULES.getAll()) {
            if (m.isEnabled()) n++;
        }
        return n;
    }

    private boolean allHudHaveBg() {
        return BackgroundManager.allHudHaveBg();
    }

    private void setAllHudBg(boolean show) {
        BackgroundManager.setAllHudBackgrounds(show);
    }

    private void renderModsGrid(DrawContext ctx, int mouseX, int mouseY) {
        int[] onChip = getOnOnlyChipBounds();
        int chipH = compact ? 18 : 20;
        int cx = contentX;
        int maxChipX = onChip[0] - 4;
        for (ModuleCategory cat : ModuleCategory.values()) {
            int cw = Math.max(compact ? 24 : 30, textRenderer.getWidth(cat.getLabel()) + (compact ? 8 : 10));
            if (cx + cw > maxChipX) break;
            boolean active = activeCategory == cat;
            boolean hov = inRect(mouseX, mouseY, cx, chipsY, cw, chipH);
            int bg = active ? CrowClientMod.accentWithAlpha(225) : (hov ? 0x28FFFFFF : 0x14FFFFFF);
            int bd = active ? CrowClientMod.getAccentLight() : 0x22FFFFFF;
            DrawHelper.drawGlassCard(ctx, cx, chipsY, cw, chipH, 5, bg, bd);
            ctx.drawCenteredTextWithShadow(textRenderer, cat.getLabel(), cx + cw / 2, chipsY + (chipH - 8) / 2 + 1, active ? 0xFFFFFFFF : 0xFFB8C2D4);
            cx += cw + (compact ? 2 : 3);
        }

        // Active filter toggle chip
        boolean onHov = inRect(mouseX, mouseY, onChip[0], onChip[1], onChip[2], onChip[3]);
        int onBg = onOnly ? 0xDD1B9E63 : (onHov ? 0x2AFFFFFF : 0x14FFFFFF);
        int onBd = onOnly ? 0xFF5CE6A0 : 0x28FFFFFF;
        DrawHelper.drawGlassCard(ctx, onChip[0], onChip[1], onChip[2], onChip[3], 5, onBg, onBd);
        ctx.drawCenteredTextWithShadow(textRenderer, onOnly ? "Active*" : "Active", onChip[0] + onChip[2] / 2, onChip[1] + (onChip[3] - 8) / 2 + 1, onOnly ? 0xFFFFFFFF : 0xFFB8C2D4);

        // Smooth rounded search bar frame
        boolean searchFocused = searchField != null && searchField.isFocused();
        DrawHelper.drawGlassCard(ctx, searchX, searchY, searchW, searchH, 6, 0xB806080D, searchFocused ? CrowClientMod.getAccentLight() : 0x38FFFFFF);

        // Subtle enabled count badge inside top-left header when roomy
        if (!compact) {
            int total = CrowClientMod.MODULES.getAll().size();
            String badge = countEnabled() + "/" + total + " ON";
            int[] tb = getTabBounds(px + panelW - 30);
            int bx = tb[4] + tb[5] + 10;
            int closeLeft = px + panelW - 36;
            if (bx + textRenderer.getWidth(badge) < closeLeft) {
                ctx.drawText(textRenderer, badge, bx, py + (topH - 8) / 2 + 1, 0xFF8FA3BF, true);
            }
        }

        List<Module> list = getFilteredModules();
        int gridH = Math.max(20, gridBottom - gridTop);
        int totalRows = Math.max(1, (int) Math.ceil(list.size() / (double) cols));
        int totalH = totalRows * (cardH + cardGap) - cardGap;
        int maxScroll = Math.max(0, totalH - gridH);
        targetScroll = Math.max(0f, Math.min(maxScroll, targetScroll));

        ctx.enableScissor(contentX - 2, gridTop, contentX + contentW + 2, gridBottom);

        if (list.isEmpty()) {
            String emptyMsg = onOnly ? "No enabled mods match filter" : "No mods match \"" + searchQuery + "\"";
            ctx.drawCenteredTextWithShadow(textRenderer, emptyMsg, contentX + contentW / 2, gridTop + 24, 0xFF8F98A8);
        }

        for (int i = 0; i < list.size(); i++) {
            Module m = list.get(i);
            int r = i / cols;
            int c = i % cols;
            int x = contentX + c * (cardW + cardGap);
            int y = gridTop + r * (cardH + cardGap) - Math.round(scrollOffset);
            if (y + cardH < gridTop - 4 || y > gridBottom + 4) continue;

            boolean cardHov = inRect(mouseX, mouseY, x, y, cardW, cardH);
            int cardBg = cardHov ? 0xD20E1524 : 0xBA0A101B;
            int cardBd = m.isEnabled() ? CrowClientMod.accentWithAlpha(185) : (cardHov ? 0x62FFFFFF : 0x2EFFFFFF);
            int cr = compact ? 7 : 10;
            DrawHelper.drawGlassCard(ctx, x, y, cardW, cardH, cr, cardBg, cardBd);

            // Sleek smooth vector symbol stage (zero raster images, razor sharp at any GUI scale!)
            int symPad = compact ? 4 : 5;
            int symX = x + symPad;
            int symY = y + symPad;
            int symW = cardW - symPad * 2;
            int symH = compact ? 46 : 70;
            int symR = compact ? 6 : 8;
            int catCol = categoryAccent(m);
            int stageCol = m.isEnabled() ? CrowClientMod.accentColor : catCol;
            int stageTop = (0x2A << 24) | (stageCol & 0x00FFFFFF);
            int stageBot = 0xAA070B14;
            DrawHelper.fillRoundedGradient(ctx, symX, symY, symW, symH, symR, stageTop, stageBot);
            DrawHelper.drawRoundedBorderF(ctx, symX, symY, symW, symH, symR, 0.9f,
                    m.isEnabled() ? CrowClientMod.accentWithAlpha(165) : 0x22FFFFFF);

            float icx = symX + symW * 0.5f;
            float icy = symY + symH * 0.5f;
            float badgeR = compact ? 15f : 21f;
            if (m.isEnabled() || cardHov) {
                DrawHelper.fillRadialGlow(ctx, icx, icy, badgeR * 1.75f,
                        ((m.isEnabled() ? 0x48 : 0x28) << 24) | (stageCol & 0x00FFFFFF));
            }
            DrawHelper.fillCircle(ctx, icx, icy, badgeR, m.isEnabled() ? CrowClientMod.accentWithAlpha(215) : 0x9E0D1422);
            DrawHelper.drawCircleRing(ctx, icx, icy, badgeR, 1.15f,
                    m.isEnabled() ? CrowClientMod.getAccentLight() : ((0x88 << 24) | (catCol & 0x00FFFFFF)));

            float iconScale = compact ? 1.45f : 1.95f;
            ctx.getMatrices().push();
            ctx.getMatrices().translate(icx, icy, 0);
            ctx.getMatrices().scale(iconScale, iconScale, 1f);
            DrawHelper.drawModuleIcon(ctx, m.getId(), m.getCategory().getLabel(), 0, 0,
                    m.isEnabled() ? 0xFFFFFFFF : 0xFFE2E8F0);
            ctx.getMatrices().pop();

            int imgY = symY;
            int imgH = symH;

            // Full-width crisp mod title on line 1, quiet category + active dot on line 2
            int titleY = imgY + imgH + (compact ? 4 : 6);
            ctx.drawText(textRenderer, trimToWidth(m.getName(), cardW - 14), x + 7, titleY, 0xFFFFFFFF, true);
            if (!compact) {
                String catTxt = m.getCategory().getLabel();
                if (m.isEnabled()) {
                    DrawHelper.fillRounded(ctx, x + 7, titleY + 12, 4, 4, 2, 0xFF3DD68C);
                    ctx.drawText(textRenderer, catTxt + " · Active", x + 14, titleY + 10, 0xFF96E3BC, false);
                } else {
                    ctx.drawText(textRenderer, catTxt, x + 7, titleY + 10, 0xFF8B9BB4, false);
                }
            }

            // Hairline divider + sleek horizontal footer: [Edit] + [BG/No] pills left, toggle switch right
            int divY = y + cardH - (compact ? 22 : 25);
            ctx.fill(x + 7, divY, x + cardW - 7, divY + 1, 0x16FFFFFF);

            int footH = compact ? 14 : 16;
            int footY = divY + 4;
            int editW = compact ? 24 : 34;
            boolean optHov = inRect(mouseX, mouseY, x + 7, footY, editW, footH);
            DrawHelper.fillRounded(ctx, x + 7, footY, editW, footH, 4, optHov ? 0x3AFFFFFF : 0x1EFFFFFF);
            ctx.drawCenteredTextWithShadow(textRenderer, "Edit", x + 7 + editW / 2, footY + (footH - 7) / 2, 0xFFE2E8F0);

            // Direct 1-click BG / No BG pill on every HUD module card (FastClient style!)
            if (m.isHud()) {
                int bgBtnX = x + 7 + editW + 3;
                int bgBtnW = compact ? 22 : 34;
                boolean bgOn = m.isShowBackground();
                boolean bgHov = inRect(mouseX, mouseY, bgBtnX, footY, bgBtnW, footH);
                int bgFill = bgOn ? (bgHov ? 0xFF23B876 : 0xCC1B9E63) : (bgHov ? 0x40FFFFFF : 0x22FFFFFF);
                DrawHelper.fillRounded(ctx, bgBtnX, footY, bgBtnW, footH, 4, bgFill);
                String bgLbl = compact ? (bgOn ? "BG" : "No") : (bgOn ? "BG" : "NoBG");
                ctx.drawCenteredTextWithShadow(textRenderer, bgLbl, bgBtnX + bgBtnW / 2, footY + (footH - 7) / 2, 0xFFFFFFFF);
            }

            // Sliding rounded toggle switch
            int swW = compact ? 22 : 28;
            int swH = compact ? 13 : 15;
            int swX = x + cardW - swW - 7;
            int swY = footY + (footH - swH) / 2;
            UiComponents.drawToggleSwitch(ctx, swX, swY, swW, swH, m.isEnabled());
        }

        ctx.disableScissor();

        // Sleek scrollbar indicator
        if (maxScroll > 0) {
            int barX = contentX + contentW - 4;
            DrawHelper.fillRounded(ctx, barX, gridTop, 3, gridH, 2, 0x22FFFFFF);
            int thumbH = Math.max(20, (int) ((gridH / (float) totalH) * gridH));
            int thumbY = gridTop + (int) ((scrollOffset / maxScroll) * (gridH - thumbH));
            DrawHelper.fillRounded(ctx, barX, thumbY, 3, thumbH, 2, CrowClientMod.accentWithAlpha(200));
        }
    }

    private void renderOptionsPanel(DrawContext ctx, Module m, int mouseX, int mouseY) {
        int oy = py + topH + (compact ? 7 : 12);
        boolean backHov = inRect(mouseX, mouseY, contentX, oy, 64, 19);
        DrawHelper.drawGlassCard(ctx, contentX, oy, 64, 19, 6, backHov ? 0x33FFFFFF : 0x18FFFFFF, 0x33FFFFFF);
        ctx.drawCenteredTextWithShadow(textRenderer, "< Back", contentX + 32, oy + 6, 0xFFDDE5F2);

        int headY = oy + 26;
        int headH = compact ? 42 : 52;
        DrawHelper.drawGlassCard(ctx, contentX, headY, contentW, headH, 9, 0xC810141E, 0x2EFFFFFF);
        int textLeft = contentX + (compact ? 10 : 76);
        if (!compact) {
            int thSz = 38;
            float thCX = contentX + 12 + thSz * 0.5f;
            float thCY = headY + headH * 0.5f;
            int catCol = categoryAccent(m);
            int badgeCol = m.isEnabled() ? CrowClientMod.accentColor : catCol;
            DrawHelper.fillRadialGlow(ctx, thCX, thCY, thSz * 0.85f, (0x36 << 24) | (badgeCol & 0x00FFFFFF));
            DrawHelper.fillCircle(ctx, thCX, thCY, thSz * 0.5f, m.isEnabled() ? CrowClientMod.accentWithAlpha(220) : 0xA80D1422);
            DrawHelper.drawCircleRing(ctx, thCX, thCY, thSz * 0.5f, 1.15f, m.isEnabled() ? CrowClientMod.getAccentLight() : ((0x88 << 24) | (catCol & 0x00FFFFFF)));
            ctx.getMatrices().push();
            ctx.getMatrices().translate(thCX, thCY, 0);
            ctx.getMatrices().scale(1.8f, 1.8f, 1f);
            DrawHelper.drawModuleIcon(ctx, m.getId(), m.getCategory().getLabel(), 0, 0, 0xFFFFFFFF);
            ctx.getMatrices().pop();
        }
        int togW = compact ? 64 : 82;
        int tx = contentX + contentW - togW - 10;
        ctx.drawText(textRenderer, trimToWidth(m.getName(), tx - textLeft - 6), textLeft, headY + (compact ? 8 : 13), 0xFFFFFFFF, true);
        ctx.drawText(textRenderer, trimToWidth(m.getDescription(), tx - textLeft - 6), textLeft, headY + (compact ? 22 : 29), 0xFF9AA3B2, true);
        DrawHelper.fillRounded(ctx, tx, headY + (headH - 22) / 2, togW, 22, 6, m.isEnabled() ? 0xFF1B9E63 : 0xFFB02E49);
        ctx.drawCenteredTextWithShadow(textRenderer, m.isEnabled() ? "ON" : "OFF", tx + togW / 2, headY + (headH - 7) / 2, 0xFFFFFFFF);

        // Responsive 1-col or 2-col options grid
        int optY = headY + headH + (compact ? 7 : 11);
        int optH = compact ? 23 : 28;
        int optGap = compact ? 5 : 8;
        boolean twoCol = contentW >= 350;
        int colW = twoCol ? (contentW - optGap) / 2 : contentW;

        drawOptionToggle(ctx, contentX, optY, colW, optH, "Background (BG / No BG)", m.isShowBackground(), mouseX, mouseY);
        int s2x = twoCol ? contentX + colW + optGap : contentX;
        int s2y = twoCol ? optY : optY + optH + optGap;
        drawOptionToggle(ctx, s2x, s2y, colW, optH, "Text Shadow", m.isTextShadow(), mouseX, mouseY);

        int r2y = s2y + optH + optGap;
        DrawHelper.drawGlassCard(ctx, contentX, r2y, colW, optH, 7, 0xC010141E, 0x24FFFFFF);
        ctx.drawText(textRenderer, String.format("Size: %.2fx", m.getScale()), contentX + 10, r2y + (optH - 8) / 2 + 1, 0xFFFFFFFF, true);
        DrawHelper.fillRounded(ctx, contentX + colW - 88, r2y + (optH - 17) / 2, 28, 17, 5, 0xFF232B3D);
        ctx.drawCenteredTextWithShadow(textRenderer, "1x", contentX + colW - 74, r2y + (optH - 7) / 2, 0xFFDDE5F2);
        DrawHelper.fillRounded(ctx, contentX + colW - 56, r2y + (optH - 17) / 2, 22, 17, 5, 0xFF1D2434);
        ctx.drawCenteredTextWithShadow(textRenderer, "-", contentX + colW - 45, r2y + (optH - 7) / 2, 0xFFFFFFFF);
        DrawHelper.fillRounded(ctx, contentX + colW - 28, r2y + (optH - 17) / 2, 22, 17, 5, CrowClientMod.accentColor);
        ctx.drawCenteredTextWithShadow(textRenderer, "+", contentX + colW - 17, r2y + (optH - 7) / 2, 0xFFFFFFFF);

        int c2x = twoCol ? contentX + colW + optGap : contentX;
        int c2y = twoCol ? r2y : r2y + optH + optGap;
        if (c2y + optH <= py + panelH - 4) {
            DrawHelper.drawGlassCard(ctx, c2x, c2y, colW, optH, 7, 0xC010141E, 0x24FFFFFF);
            ctx.drawText(textRenderer, "Color", c2x + 10, c2y + (optH - 8) / 2 + 1, 0xFFFFFFFF, true);
            int swSz = compact ? 11 : 13;
            int swStep = swSz + 4;
            int swStart = c2x + colW - (COLOR_SWATCHES.length * swStep) - 6;
            for (int i = 0; i < COLOR_SWATCHES.length; i++) {
                int sx = swStart + i * swStep;
                int sy = c2y + (optH - swSz) / 2;
                DrawHelper.fillRounded(ctx, sx, sy, swSz, swSz, 3, COLOR_SWATCHES[i]);
                if (m.getTextColor() == COLOR_SWATCHES[i]) {
                    DrawHelper.drawRoundedBorder(ctx, sx - 2, sy - 2, swSz + 4, swSz + 4, 4, 0xFFFFFFFF);
                }
            }
        }

        // Live HUD Preview Box inside Options Panel
        if (m.isHud() && !compact) {
            int prevY = c2y + optH + 10;
            int prevH = (py + panelH - 12) - prevY;
            if (prevH >= 64) {
                DrawHelper.drawGlassCard(ctx, contentX, prevY, contentW, prevH, 9, 0x62080C15, 0x36FFFFFF);
                ctx.drawText(textRenderer, "LIVE PREVIEW", contentX + 10, prevY + 7, CrowClientMod.getAccentLight(), true);
                String modeTag = (m.isShowBackground() ? "BG ON" : "NO BG") + String.format(" · %.2fx", m.getScale());
                ctx.drawText(textRenderer, modeTag, contentX + contentW - textRenderer.getWidth(modeTag) - 10, prevY + 7, 0xFF9EB0CC, true);
                ctx.enableScissor(contentX + 4, prevY + 18, contentX + contentW - 4, prevY + prevH - 4);
                HudRenderer.renderModulePreview(ctx, client, m, contentX + contentW / 2, prevY + 12 + prevH / 2);
                ctx.disableScissor();
            }
        }
    }

    private void drawOptionToggle(DrawContext ctx, int x, int y, int w, int h, String label, boolean on, int mx, int my) {
        UiComponents.drawOptionToggle(ctx, textRenderer, x, y, w, h, label, on, mx, my);
    }

    private void renderSettingsTab(DrawContext ctx, int mouseX, int mouseY) {
        int sy = py + topH + (compact ? 8 : 14);
        ctx.drawText(textRenderer, "Crow Client Settings", contentX, sy, 0xFFFFFFFF, true);
        if (!compact) {
            ctx.drawText(textRenderer, CrowClientMod.MODULES.getAll().size() + " modules loaded  ·  Saved to config/crowclient.json", contentX, sy + 14, 0xFF8F98A8, true);
        }

        int rowY = sy + (compact ? 14 : 30);
        int rowH = compact ? 19 : 24;
        int gap = compact ? 3 : 5;
        int rw = contentW - 4;

        // Accent Theme selector row
        DrawHelper.drawGlassCard(ctx, contentX, rowY, rw, rowH, 7, 0xC010141E, 0x24FFFFFF);
        int activeIdx = 0;
        for (int i = 0; i < CrowClientMod.ACCENT_PRESETS.length; i++) {
            if (CrowClientMod.ACCENT_PRESETS[i] == CrowClientMod.accentColor) {
                activeIdx = i;
                break;
            }
        }
        String themeLbl = compact ? "Theme" : "Accent Theme · " + CrowClientMod.ACCENT_NAMES[activeIdx];
        ctx.drawText(textRenderer, themeLbl, contentX + 10, rowY + (rowH - 8) / 2 + 1, 0xFFFFFFFF, true);
        int swSz = compact ? 11 : 13;
        int swStep = swSz + 6;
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

        // Live Glass Style: Opacity + Corner Roundness steppers side-by-side when wide
        boolean twoCol = rw >= 350;
        int halfW = twoCol ? (rw - gap) / 2 : rw;
        drawStepperRow(ctx, contentX, rowY, halfW, rowH, "Glass Opacity", Math.round(CrowClientMod.glassOpacity * 100) + "%");
        if (twoCol) {
            drawStepperRow(ctx, contentX + halfW + gap, rowY, halfW, rowH, "Roundness", CrowClientMod.cornerRadius + "px");
        } else {
            rowY += rowH + gap;
            drawStepperRow(ctx, contentX, rowY, rw, rowH, "Roundness", CrowClientMod.cornerRadius + "px");
        }
        rowY += rowH + gap;

        // Smart HUD + Ambient Feathers
        drawOptionToggle(ctx, contentX, rowY, halfW, rowH, "Dynamic Smart HUD", CrowClientMod.smartHud, mouseX, mouseY);
        if (twoCol) {
            drawOptionToggle(ctx, contentX + halfW + gap, rowY, halfW, rowH, "Ambient Crow Feathers", CrowClientMod.ambientFeathers, mouseX, mouseY);
        } else {
            rowY += rowH + gap;
            drawOptionToggle(ctx, contentX, rowY, rw, rowH, "Ambient Crow Feathers", CrowClientMod.ambientFeathers, mouseX, mouseY);
        }
        rowY += rowH + gap;

        // UI Click Sounds + Custom Live Title
        drawOptionToggle(ctx, contentX, rowY, halfW, rowH, "UI Click Sounds", CrowClientMod.uiSounds, mouseX, mouseY);
        if (twoCol) {
            drawOptionToggle(ctx, contentX + halfW + gap, rowY, halfW, rowH, "Custom Live Title", CrowClientMod.useCustomTitleScreen, mouseX, mouseY);
        } else {
            rowY += rowH + gap;
            drawOptionToggle(ctx, contentX, rowY, rw, rowH, "Custom Live Title", CrowClientMod.useCustomTitleScreen, mouseX, mouseY);
        }
        rowY += rowH + gap;

        // Auto Reconnect + Timeout Delay stepper
        if (rowY + rowH <= py + panelH - 4) {
            drawOptionToggle(ctx, contentX, rowY, halfW, rowH, "Auto Reconnect", CrowClientMod.autoReconnect, mouseX, mouseY);
            if (twoCol) {
                drawStepperRow(ctx, contentX + halfW + gap, rowY, halfW, rowH, "Delay", CrowClientMod.reconnectDelaySec + "s");
            } else {
                rowY += rowH + gap;
                drawStepperRow(ctx, contentX, rowY, rw, rowH, "Delay", CrowClientMod.reconnectDelaySec + "s");
            }
            rowY += rowH + gap;
        }

        // Global HUD Background ON / OFF (toggles BG / No BG on all HUD modules at once!)
        if (rowY + rowH <= py + panelH - 4) {
            boolean allBg = allHudHaveBg();
            drawOptionToggle(ctx, contentX, rowY, rw, rowH, "All HUD Backgrounds (BG / No BG)", allBg, mouseX, mouseY);
            rowY += rowH + gap;
        }

        // GUI Scale quick selector row
        if (rowY + rowH <= py + panelH - 4) {
            DrawHelper.drawGlassCard(ctx, contentX, rowY, rw, rowH, 7, 0xC010141E, 0x24FFFFFF);
            ctx.drawText(textRenderer, "GUI Scale", contentX + 10, rowY + (rowH - 8) / 2 + 1, 0xFFFFFFFF, true);
            int curScale = (client != null && client.options != null) ? client.options.getGuiScale().getValue() : 2;
            int[] vals = { 0, 1, 2, 3 };
            String[] labels = { "Auto", "1", "2", "3" };
            int bW = compact ? 28 : 34;
            int bGap = 4;
            int bx = contentX + rw - (vals.length * bW + (vals.length - 1) * bGap) - 8;
            for (int i = 0; i < vals.length; i++) {
                boolean active = curScale == vals[i];
                int bg = active ? CrowClientMod.accentColor : 0xFF1E2534;
                DrawHelper.fillRounded(ctx, bx, rowY + (rowH - 15) / 2, bW, 15, 4, bg);
                ctx.drawCenteredTextWithShadow(textRenderer, labels[i], bx + bW / 2, rowY + (rowH - 7) / 2, 0xFFFFFFFF);
                bx += bW + bGap;
            }
            rowY += rowH + gap;
        }

        if (rowY + 34 <= py + panelH - 4) {
            int kbH = Math.min(54, py + panelH - rowY - 8);
            DrawHelper.drawGlassCard(ctx, contentX, rowY, rw, kbH, 8, 0xB810141E, 0x22FFFFFF);
            ctx.drawText(textRenderer, "Keybindings", contentX + 12, rowY + 6, CrowClientMod.getAccentLight(), true);
            ctx.drawText(textRenderer, "Right Shift — Menu  ·  H — HUD Editor  ·  C/V — Zoom/FreeLook", contentX + 12, rowY + 20, 0xFFDDE5F2, true);
            if (kbH >= 46) {
                ctx.drawText(textRenderer, "Right-click any mod card — Live Options & Preview", contentX + 12, rowY + 34, 0xFF9EB0CC, true);
            }
        }
    }

    private void drawStepperRow(DrawContext ctx, int x, int y, int w, int h, String label, String value) {
        UiComponents.drawStepperRow(ctx, textRenderer, x, y, w, h, label, value);
    }

    private void renderWaypointsTab(DrawContext ctx, int mouseX, int mouseY) {
        int sy = py + topH + (compact ? 8 : 14);
        ctx.drawText(textRenderer, "Saved Waypoints", contentX, sy + 4, 0xFFFFFFFF, true);
        int addW = compact ? 74 : 124;
        boolean addHov = inRect(mouseX, mouseY, contentX + contentW - addW - 2, sy, addW, 20);
        DrawHelper.drawGlassCard(ctx, contentX + contentW - addW - 2, sy, addW, 20, 6, addHov ? CrowClientMod.accentWithAlpha(245) : CrowClientMod.accentWithAlpha(210), CrowClientMod.getAccentLight());
        ctx.drawCenteredTextWithShadow(textRenderer, compact ? "+ Add WP" : "+ Add Current Pos", contentX + contentW - addW / 2 - 2, sy + 6, 0xFFFFFFFF);

        int wy = sy + 28;
        int rowH = compact ? 24 : 28;
        for (int i = 0; i < CrowClientMod.WAYPOINTS.getAll().size(); i++) {
            if (wy + rowH > py + panelH - 6) break;
            Waypoint wp = CrowClientMod.WAYPOINTS.getAll().get(i);
            DrawHelper.drawGlassCard(ctx, contentX, wy, contentW - 4, rowH, 7, 0xC010141E, 0x24FFFFFF);
            DrawHelper.drawIconPin(ctx, contentX + 14, wy + rowH / 2, wp.enabled ? CrowClientMod.getAccentLight() : 0xFF6E7787);
            String txt = wp.name + " (" + wp.x + ", " + wp.y + ", " + wp.z + ")";
            ctx.drawText(textRenderer, trimToWidth(txt, contentW - 106), contentX + 26, wy + (rowH - 8) / 2 + 1, 0xFFFFFFFF, true);
            DrawHelper.fillRounded(ctx, contentX + contentW - 70, wy + (rowH - 16) / 2, 36, 16, 4, wp.enabled ? 0xFF1B9E63 : 0xFF333C4F);
            ctx.drawCenteredTextWithShadow(textRenderer, wp.enabled ? "ON" : "OFF", contentX + contentW - 52, wy + (rowH - 7) / 2, 0xFFFFFFFF);
            DrawHelper.fillRounded(ctx, contentX + contentW - 28, wy + (rowH - 16) / 2, 18, 16, 4, 0xFF8C2D40);
            ctx.drawCenteredTextWithShadow(textRenderer, "x", contentX + contentW - 19, wy + (rowH - 7) / 2, 0xFFFFFFFF);
            wy += rowH + 6;
        }
        if (CrowClientMod.WAYPOINTS.getAll().isEmpty()) {
            ctx.drawText(textRenderer, "No waypoints yet. Click '+ Add' above.", contentX, wy + 6, 0xFF8F98A8, true);
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        computeLayout();

        // Right-click any mod card directly to open its Options panel
        if (button == 1 && activeTab == Tab.MODS && optionsTarget == null && mouseY >= gridTop && mouseY <= gridBottom) {
            List<Module> list = getFilteredModules();
            for (int i = 0; i < list.size(); i++) {
                Module m = list.get(i);
                int r = i / cols;
                int c = i % cols;
                int x = contentX + c * (cardW + cardGap);
                int y = gridTop + r * (cardH + cardGap) - Math.round(scrollOffset);
                if (y + cardH < gridTop || y > gridBottom) continue;
                if (inRect(mouseX, mouseY, x, y, cardW, cardH)) {
                    optionsTarget = m;
                    rebuild();
                    return true;
                }
            }
            return true;
        }

        if (button != 0) return super.mouseClicked(mouseX, mouseY, button);

        // Forward focus if user clicked anywhere inside the search pill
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

        int closeSz = compact ? 18 : 22;
        int closeX = px + panelW - closeSz - 8;
        int closeY = py + (topH - closeSz) / 2;
        if (inRect(mouseX, mouseY, closeX, closeY, closeSz, closeSz)) {
            close();
            return true;
        }

        int[] tb = getTabBounds(closeX);
        int tabH = compact ? 18 : 22;
        int tabY = py + (topH - tabH) / 2;
        if (inRect(mouseX, mouseY, tb[0], tabY, tb[1], tabH)) { activeTab = Tab.MODS; optionsTarget = null; rebuild(); return true; }
        if (inRect(mouseX, mouseY, tb[2], tabY, tb[3], tabH)) { activeTab = Tab.SETTINGS; optionsTarget = null; rebuild(); return true; }
        if (inRect(mouseX, mouseY, tb[4], tabY, tb[5], tabH)) { activeTab = Tab.WAYPOINTS; optionsTarget = null; rebuild(); return true; }

        // Sidebar profiles & footer buttons
        int sbPad = compact ? 6 : 10;
        int sbBtnW = sideW - sbPad * 2;
        int profY = py + topH + (compact ? 18 : 24);
        int profH = compact ? 18 : 22;
        int profStep = compact ? 22 : 27;
        int sbFooterTop = py + panelH - (compact ? 72 : 90);
        for (ModuleProfile p : CrowClientMod.MODULES.getProfiles()) {
            if (profY + profH > sbFooterTop) break;
            if (inRect(mouseX, mouseY, px + sbPad, profY, sbBtnW, profH)) {
                CrowClientMod.MODULES.switchProfile(p.name);
                CrowClientMod.saveConfig();
                CrowClientMod.pushToast("HUD Profile", p.name, CrowClientMod.getAccentLight());
                return true;
            }
            profY += profStep;
        }
        int saveH = compact ? 18 : 22;
        int hudH = compact ? 20 : 23;
        int hudY = py + panelH - hudH - (compact ? 6 : 8);
        int saveY = hudY - saveH - (compact ? 4 : 5);
        int accBtnH = compact ? 20 : 24;
        int accBtnY = saveY - accBtnH - (compact ? 4 : 5);
        if (inRect(mouseX, mouseY, px + sbPad, accBtnY, sbBtnW, accBtnH)) {
            CrowClientMod.playUiClick(1.06f);
            if (client != null) client.setScreen(new CrowAccountScreen(this));
            return true;
        }
        if (inRect(mouseX, mouseY, px + sbPad, saveY, sbBtnW, saveH)) {
            String newName = "Custom " + (CrowClientMod.MODULES.getProfiles().size() + 1);
            CrowClientMod.MODULES.saveAsNewProfile(newName);
            PresetManager.exportPreset(newName, CrowClientMod.MODULES);
            CrowClientMod.saveConfig();
            return true;
        }
        if (inRect(mouseX, mouseY, px + sbPad, hudY, sbBtnW, hudH)) {
            if (client != null) client.setScreen(new HudEditorScreen());
            return true;
        }

        if (activeTab == Tab.MODS && optionsTarget == null) {
            int[] onChip = getOnOnlyChipBounds();
            if (inRect(mouseX, mouseY, onChip[0], onChip[1], onChip[2], onChip[3])) {
                onOnly = !onOnly;
                targetScroll = 0f;
                scrollOffset = 0f;
                return true;
            }

            int cx = contentX;
            int maxChipX = onChip[0] - 4;
            int chipH = compact ? 18 : 20;
            for (ModuleCategory cat : ModuleCategory.values()) {
                int cw = Math.max(compact ? 24 : 30, textRenderer.getWidth(cat.getLabel()) + (compact ? 8 : 10));
                if (cx + cw > maxChipX) break;
                if (inRect(mouseX, mouseY, cx, chipsY, cw, chipH)) {
                    activeCategory = cat;
                    targetScroll = 0f;
                    scrollOffset = 0f;
                    CrowClientMod.playUiClick(1.04f);
                    return true;
                }
                cx += cw + (compact ? 2 : 3);
            }

            List<Module> list = getFilteredModules();
            if (mouseY >= gridTop && mouseY <= gridBottom) {
                int swW = compact ? 22 : 28;
                int footH = compact ? 14 : 16;
                int editW = compact ? 24 : 34;
                int bgBtnW = compact ? 22 : 34;
                for (int i = 0; i < list.size(); i++) {
                    Module m = list.get(i);
                    int r = i / cols;
                    int c = i % cols;
                    int x = contentX + c * (cardW + cardGap);
                    int y = gridTop + r * (cardH + cardGap) - Math.round(scrollOffset);
                    if (y + cardH < gridTop || y > gridBottom) continue;
                    int divY = y + cardH - (compact ? 22 : 25);
                    int footY = divY + 4;
                    int swX = x + cardW - swW - 7;
                    // Click toggle switch capsule
                    if (inRect(mouseX, mouseY, swX - 4, footY - 2, swW + 8, footH + 4)) {
                        m.toggle();
                        CrowClientMod.saveConfig();
                        CrowClientMod.playUiClick(m.isEnabled() ? 1.15f : 0.88f);
                        CrowClientMod.pushToast(m.getName(), m.isEnabled() ? "Enabled" : "Disabled", m.isEnabled() ? 0xFF3DD68C : 0xFFFF6B81);
                        return true;
                    }
                    // Click direct 1-click BG / No BG pill on HUD cards
                    if (m.isHud() && inRect(mouseX, mouseY, x + 7 + editW + 3, footY - 1, bgBtnW, footH + 2)) {
                        m.setShowBackground(!m.isShowBackground());
                        CrowClientMod.saveConfig();
                        CrowClientMod.playUiClick(1.06f);
                        CrowClientMod.pushToast(m.getName(), m.isShowBackground() ? "BG ON" : "No BG", CrowClientMod.getAccentLight());
                        return true;
                    }
                    // Click Edit button OR click artwork/card body to open live Options
                    if (inRect(mouseX, mouseY, x + 7, footY, editW, footH) || inRect(mouseX, mouseY, x, y, cardW, divY - y)) {
                        optionsTarget = m;
                        CrowClientMod.playUiClick(1.05f);
                        rebuild();
                        return true;
                    }
                }
            }
        } else if (activeTab == Tab.MODS && optionsTarget != null) {
            int oy = py + topH + (compact ? 7 : 12);
            if (inRect(mouseX, mouseY, contentX, oy, 64, 19)) { optionsTarget = null; rebuild(); return true; }
            int headY = oy + 26;
            int headH = compact ? 42 : 52;
            int togW = compact ? 64 : 82;
            int tx = contentX + contentW - togW - 10;
            if (inRect(mouseX, mouseY, tx, headY + (headH - 22) / 2, togW, 22)) {
                optionsTarget.toggle();
                CrowClientMod.saveConfig();
                CrowClientMod.pushToast(optionsTarget.getName(), optionsTarget.isEnabled() ? "Enabled" : "Disabled", optionsTarget.isEnabled() ? 0xFF3DD68C : 0xFFFF6B81);
                return true;
            }

            int optY = headY + headH + (compact ? 7 : 11);
            int optH = compact ? 23 : 28;
            int optGap = compact ? 5 : 8;
            boolean twoCol = contentW >= 350;
            int colW = twoCol ? (contentW - optGap) / 2 : contentW;

            if (inRect(mouseX, mouseY, contentX, optY, colW, optH)) {
                optionsTarget.setShowBackground(!optionsTarget.isShowBackground());
                CrowClientMod.saveConfig();
                CrowClientMod.pushToast(optionsTarget.getName(), optionsTarget.isShowBackground() ? "Background ON" : "No Background", CrowClientMod.getAccentLight());
                return true;
            }
            int s2x = twoCol ? contentX + colW + optGap : contentX;
            int s2y = twoCol ? optY : optY + optH + optGap;
            if (inRect(mouseX, mouseY, s2x, s2y, colW, optH)) {
                optionsTarget.setTextShadow(!optionsTarget.isTextShadow());
                CrowClientMod.saveConfig();
                return true;
            }

            int r2y = s2y + optH + optGap;
            if (inRect(mouseX, mouseY, contentX + colW - 88, r2y + (optH - 17) / 2, 28, 17)) {
                optionsTarget.setScale(1.0f);
                CrowClientMod.saveConfig();
                return true;
            }
            if (inRect(mouseX, mouseY, contentX + colW - 56, r2y + (optH - 17) / 2, 22, 17)) {
                optionsTarget.setScale(optionsTarget.getScale() - 0.1f);
                CrowClientMod.saveConfig();
                return true;
            }
            if (inRect(mouseX, mouseY, contentX + colW - 28, r2y + (optH - 17) / 2, 22, 17)) {
                optionsTarget.setScale(optionsTarget.getScale() + 0.1f);
                CrowClientMod.saveConfig();
                return true;
            }

            int c2x = twoCol ? contentX + colW + optGap : contentX;
            int c2y = twoCol ? r2y : r2y + optH + optGap;
            int swSz = compact ? 11 : 13;
            int swStep = swSz + 4;
            int swStart = c2x + colW - (COLOR_SWATCHES.length * swStep) - 6;
            for (int i = 0; i < COLOR_SWATCHES.length; i++) {
                if (inRect(mouseX, mouseY, swStart + i * swStep - 1, c2y + (optH - swSz) / 2 - 1, swSz + 2, swSz + 2)) {
                    optionsTarget.setTextColor(COLOR_SWATCHES[i]);
                    CrowClientMod.saveConfig();
                    CrowClientMod.pushToast(optionsTarget.getName(), "Color updated", COLOR_SWATCHES[i]);
                    return true;
                }
            }
        } else if (activeTab == Tab.SETTINGS) {
            int sy = py + topH + (compact ? 8 : 14);
            int rowY = sy + (compact ? 14 : 30);
            int rowH = compact ? 19 : 24;
            int gap = compact ? 3 : 5;
            int rw = contentW - 4;
            boolean twoCol = rw >= 350;
            int halfW = twoCol ? (rw - gap) / 2 : rw;

            // Theme accent swatches
            int swSz = compact ? 11 : 13;
            int swStep = swSz + 6;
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

            // Glass Opacity stepper
            if (inRect(mouseX, mouseY, contentX + halfW - 48, rowY + (rowH - 15) / 2, 20, 15)) {
                CrowClientMod.glassOpacity = Math.max(0.25f, CrowClientMod.glassOpacity - 0.05f);
                CrowClientMod.saveConfig();
                CrowClientMod.playUiClick(0.9f);
                return true;
            }
            if (inRect(mouseX, mouseY, contentX + halfW - 24, rowY + (rowH - 15) / 2, 20, 15)) {
                CrowClientMod.glassOpacity = Math.min(0.90f, CrowClientMod.glassOpacity + 0.05f);
                CrowClientMod.saveConfig();
                CrowClientMod.playUiClick(1.1f);
                return true;
            }
            int rx2 = twoCol ? contentX + halfW + gap : contentX;
            int ry2 = twoCol ? rowY : rowY + rowH + gap;
            // Corner Roundness stepper
            if (inRect(mouseX, mouseY, rx2 + halfW - 48, ry2 + (rowH - 15) / 2, 20, 15)) {
                CrowClientMod.cornerRadius = Math.max(4, CrowClientMod.cornerRadius - 2);
                CrowClientMod.saveConfig();
                CrowClientMod.playUiClick(0.9f);
                return true;
            }
            if (inRect(mouseX, mouseY, rx2 + halfW - 24, ry2 + (rowH - 15) / 2, 20, 15)) {
                CrowClientMod.cornerRadius = Math.min(18, CrowClientMod.cornerRadius + 2);
                CrowClientMod.saveConfig();
                CrowClientMod.playUiClick(1.1f);
                return true;
            }
            rowY = ry2 + rowH + gap;

            // Smart HUD + Ambient Crow Feathers
            if (inRect(mouseX, mouseY, contentX, rowY, halfW, rowH)) {
                CrowClientMod.smartHud = !CrowClientMod.smartHud;
                CrowClientMod.saveConfig();
                CrowClientMod.playUiClick(1.05f);
                CrowClientMod.pushToast("Smart HUD", CrowClientMod.smartHud ? "Enabled" : "Disabled", CrowClientMod.getAccentLight());
                return true;
            }
            int fx2 = twoCol ? contentX + halfW + gap : contentX;
            int fy2 = twoCol ? rowY : rowY + rowH + gap;
            if (inRect(mouseX, mouseY, fx2, fy2, halfW, rowH)) {
                CrowClientMod.ambientFeathers = !CrowClientMod.ambientFeathers;
                CrowClientMod.saveConfig();
                CrowClientMod.playUiClick(1.05f);
                CrowClientMod.pushToast("Crow Feathers", CrowClientMod.ambientFeathers ? "On" : "Off", CrowClientMod.getAccentLight());
                return true;
            }
            rowY = fy2 + rowH + gap;

            // UI Click Sounds + Custom Live Title
            if (inRect(mouseX, mouseY, contentX, rowY, halfW, rowH)) {
                CrowClientMod.uiSounds = !CrowClientMod.uiSounds;
                CrowClientMod.saveConfig();
                if (CrowClientMod.uiSounds) CrowClientMod.playUiClick(1.15f);
                CrowClientMod.pushToast("UI Click Sounds", CrowClientMod.uiSounds ? "On" : "Muted", CrowClientMod.getAccentLight());
                return true;
            }
            int tx2 = twoCol ? contentX + halfW + gap : contentX;
            int ty2 = twoCol ? rowY : rowY + rowH + gap;
            if (inRect(mouseX, mouseY, tx2, ty2, halfW, rowH)) {
                CrowClientMod.useCustomTitleScreen = !CrowClientMod.useCustomTitleScreen;
                CrowClientMod.saveConfig();
                CrowClientMod.playUiClick(1.05f);
                CrowClientMod.pushToast("Custom Title", CrowClientMod.useCustomTitleScreen ? "Enabled" : "Disabled", CrowClientMod.getAccentLight());
                return true;
            }
            rowY = ty2 + rowH + gap;

            // Auto Reconnect toggle + Delay stepper
            if (rowY + rowH <= py + panelH - 4) {
                if (inRect(mouseX, mouseY, contentX, rowY, halfW, rowH)) {
                    CrowClientMod.autoReconnect = !CrowClientMod.autoReconnect;
                    var ar = CrowClientMod.MODULES.get("auto_reconnect");
                    if (ar != null) ar.setEnabled(CrowClientMod.autoReconnect);
                    CrowClientMod.saveConfig();
                    CrowClientMod.playUiClick(1.05f);
                    CrowClientMod.pushToast("Auto Reconnect", CrowClientMod.autoReconnect ? "ON" : "OFF", CrowClientMod.getAccentLight());
                    return true;
                }
                int drx = twoCol ? contentX + halfW + gap : contentX;
                int dry = twoCol ? rowY : rowY + rowH + gap;
                if (inRect(mouseX, mouseY, drx + halfW - 48, dry + (rowH - 15) / 2, 20, 15)) {
                    CrowClientMod.reconnectDelaySec = Math.max(1, CrowClientMod.reconnectDelaySec - 2);
                    CrowClientMod.saveConfig();
                    CrowClientMod.playUiClick(0.92f);
                    return true;
                }
                if (inRect(mouseX, mouseY, drx + halfW - 24, dry + (rowH - 15) / 2, 20, 15)) {
                    CrowClientMod.reconnectDelaySec = Math.min(30, CrowClientMod.reconnectDelaySec + 2);
                    CrowClientMod.saveConfig();
                    CrowClientMod.playUiClick(1.1f);
                    return true;
                }
                rowY = dry + rowH + gap;
            }

            // Global All HUD Backgrounds (BG / No BG) toggle click
            if (rowY + rowH <= py + panelH - 4) {
                if (inRect(mouseX, mouseY, contentX, rowY, rw, rowH)) {
                    boolean next = !allHudHaveBg();
                    setAllHudBg(next);
                    CrowClientMod.playUiClick(1.08f);
                    CrowClientMod.pushToast("All HUD Backgrounds", next ? "BG ON" : "No BG", CrowClientMod.getAccentLight());
                    return true;
                }
                rowY += rowH + gap;
            }

            if (rowY + rowH <= py + panelH - 4) {
                int[] vals = { 0, 1, 2, 3 };
                int bW = compact ? 28 : 34;
                int bGap = 4;
                int bx = contentX + rw - (vals.length * bW + (vals.length - 1) * bGap) - 8;
                for (int i = 0; i < vals.length; i++) {
                    if (inRect(mouseX, mouseY, bx, rowY + (rowH - 15) / 2, bW, 15)) {
                        if (client != null && client.options != null) {
                            client.options.getGuiScale().setValue(vals[i]);
                            client.options.write();
                            client.onResolutionChanged();
                            CrowClientMod.playUiClick(1.0f);
                            CrowClientMod.pushToast("GUI Scale", vals[i] == 0 ? "Auto" : "Scale " + vals[i], CrowClientMod.getAccentLight());
                        }
                        return true;
                    }
                    bx += bW + bGap;
                }
            }
        } else if (activeTab == Tab.WAYPOINTS) {
            int sy = py + topH + (compact ? 8 : 14);
            int addW = compact ? 74 : 124;
            if (inRect(mouseX, mouseY, contentX + contentW - addW - 2, sy, addW, 20)) {
                if (client != null && client.player != null && client.world != null) {
                    String wpName = "WP " + (CrowClientMod.WAYPOINTS.getAll().size() + 1);
                    CrowClientMod.WAYPOINTS.add(new Waypoint(
                            wpName,
                            client.player.getBlockX(), client.player.getBlockY(), client.player.getBlockZ(),
                            client.world.getRegistryKey().getValue().getPath(), CrowClientMod.accentColor));
                    CrowClientMod.saveConfig();
                    CrowClientMod.pushToast("Waypoint Added", wpName, CrowClientMod.getAccentLight());
                }
                return true;
            }
            int wy = sy + 28;
            int rowH = compact ? 24 : 28;
            for (int i = 0; i < CrowClientMod.WAYPOINTS.getAll().size(); i++) {
                if (wy + rowH > py + panelH - 6) break;
                Waypoint wp = CrowClientMod.WAYPOINTS.getAll().get(i);
                if (inRect(mouseX, mouseY, contentX + contentW - 70, wy + (rowH - 16) / 2, 36, 16)) { wp.enabled = !wp.enabled; CrowClientMod.saveConfig(); return true; }
                if (inRect(mouseX, mouseY, contentX + contentW - 28, wy + (rowH - 16) / 2, 18, 16)) { CrowClientMod.WAYPOINTS.remove(i); CrowClientMod.saveConfig(); return true; }
                wy += rowH + 6;
            }
        }

        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (searchField != null && searchField.isFocused()) {
            if (keyCode == 256) { // Esc clears focus first
                searchField.setFocused(false);
                return true;
            }
            return searchField.keyPressed(keyCode, scanCode, modifiers);
        }
        if (CrowClientMod.MENU_KEY != null && CrowClientMod.MENU_KEY.matchesKey(keyCode, scanCode)) {
            close();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean charTyped(char chr, int modifiers) {
        if (searchField != null && searchField.isFocused()) {
            return searchField.charTyped(chr, modifiers);
        }
        return super.charTyped(chr, modifiers);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
        if (activeTab == Tab.MODS && optionsTarget == null) {
            targetScroll = Math.max(0f, targetScroll - (float) (verticalAmount * 36.0));
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount);
    }

    private String trimToWidth(String text, int maxW) {
        if (text == null) return "";
        if (maxW <= 12 || textRenderer.getWidth(text) <= maxW) return text;
        String s = text;
        while (s.length() > 1 && textRenderer.getWidth(s + "..") > maxW) {
            s = s.substring(0, s.length() - 1);
        }
        return s + "..";
    }

    private static boolean inRect(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx <= x + w && my >= y && my <= y + h;
    }

    @Override
    public void close() {
        CrowClientMod.saveConfig();
        if (client != null) {
            client.setScreen(parent);
        } else {
            super.close();
        }
    }
}
