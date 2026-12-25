package com.crowclient.gui.screens;

import com.crowclient.CrowClientMod;
import com.crowclient.hud.HudRenderer;
import com.crowclient.render.DrawHelper;
import com.crowclient.module.Module;
import com.crowclient.module.ModuleManager;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;

public class HudEditorScreen extends Screen {
    private Module dragging;
    private int dragOffsetX;
    private int dragOffsetY;
    private boolean snapX, snapY;

    public HudEditorScreen() {
        super(Text.literal("Crow Client HUD Editor"));
    }

    @Override
    public void renderBackground(DrawContext ctx, int mouseX, int mouseY, float delta) {
        // Keep the live game crisp behind the HUD Layout Editor
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        if (client != null && client.world == null) {
            CrowTitleScreen.drawWallpaperCover(ctx, CrowTitleScreen.HOME_BG, width, height, true);
        }
        ctx.fill(0, 0, width, height, 0x3A020408);

        // Magnetic alignment centerlines while dragging
        if (dragging != null) {
            ctx.fill(width / 2, 0, width / 2 + 1, height, snapX ? CrowClientMod.getAccentLight() : 0x38FFFFFF);
            ctx.fill(0, height / 2, width, height / 2 + 1, snapY ? CrowClientMod.getAccentLight() : 0x38FFFFFF);
        }

        if (client != null) {
            HudRenderer.renderAll(ctx, client, true);
        }

        // Top floating hint pill
        String hint = width < 440 ? "Drag HUD widgets" : "Drag HUD widgets  ·  Snap guides highlight center";
        int hw = textRenderer.getWidth(hint) + 22;
        DrawHelper.drawGlassCard(ctx, (width - hw) / 2, 10, hw, 22, 8, 0xC8090C12, 0x42FFFFFF);
        ctx.drawCenteredTextWithShadow(textRenderer, hint, width / 2, 17, 0xFFDCE8FA);

        // Bottom Reset + Done pills
        int gap = 8;
        int resetW = 86;
        int doneW = 86;
        int totalW = resetW + gap + doneW;
        int bx = (width - totalW) / 2;
        int by = height - 32;

        boolean resetHov = mouseX >= bx && mouseX <= bx + resetW && mouseY >= by && mouseY <= by + 23;
        DrawHelper.drawGlassCard(ctx, bx, by, resetW, 23, 7, resetHov ? 0xB82A3346 : 0xA00D121D, 0x44FFFFFF);
        ctx.drawCenteredTextWithShadow(textRenderer, "RESET", bx + resetW / 2, by + 8, 0xFFE6EDF7);

        int dx = bx + resetW + gap;
        boolean doneHov = mouseX >= dx && mouseX <= dx + doneW && mouseY >= by && mouseY <= by + 23;
        DrawHelper.drawGlassCard(ctx, dx, by, doneW, 23, 7, doneHov ? CrowClientMod.getAccentLight() : CrowClientMod.accentWithAlpha(225), 0xBBFFFFFF);
        ctx.drawCenteredTextWithShadow(textRenderer, "DONE", dx + doneW / 2, by + 8, 0xFFFFFFFF);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0) {
            int gap = 8, resetW = 86, doneW = 86;
            int totalW = resetW + gap + doneW;
            int bx = (width - totalW) / 2;
            int by = height - 32;
            int dx = bx + resetW + gap;

            if (mouseX >= bx && mouseX <= bx + resetW && mouseY >= by && mouseY <= by + 23) {
                ModuleManager defaults = new ModuleManager();
                for (Module m : CrowClientMod.MODULES.getAll()) {
                    Module def = defaults.get(m.getId());
                    if (def != null && m.isHud()) {
                        m.setHudPosition(def.getHudX(), def.getHudY());
                        m.setScale(1.0f);
                    }
                }
                CrowClientMod.saveConfig();
                CrowClientMod.pushToast("HUD Reset", "Default positions restored", CrowClientMod.accentColor);
                return true;
            }
            if (mouseX >= dx && mouseX <= dx + doneW && mouseY >= by && mouseY <= by + 23) {
                CrowClientMod.saveConfig();
                if (client != null) client.setScreen(new CrowModMenuScreen());
                return true;
            }
            if (client != null) {
                for (Module m : CrowClientMod.MODULES.getAll()) {
                    if (!m.isHud() || !m.isEnabled()) continue;
                    int[] sz = HudRenderer.getBoxSize(client, m);
                    int w = Math.round(sz[0] * m.getScale());
                    int h = Math.round(sz[1] * m.getScale());
                    if (mouseX >= m.getHudX() && mouseX <= m.getHudX() + w && mouseY >= m.getHudY() && mouseY <= m.getHudY() + h) {
                        dragging = m;
                        dragOffsetX = (int) mouseX - m.getHudX();
                        dragOffsetY = (int) mouseY - m.getHudY();
                        return true;
                    }
                }
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double deltaX, double deltaY) {
        if (dragging != null && client != null) {
            int[] sz = HudRenderer.getBoxSize(client, dragging);
            int w = Math.round(sz[0] * dragging.getScale());
            int h = Math.round(sz[1] * dragging.getScale());
            int nx = (int) mouseX - dragOffsetX;
            int ny = (int) mouseY - dragOffsetY;

            // Magnetic center snap
            snapX = false;
            snapY = false;
            if (Math.abs((nx + w / 2) - width / 2) <= 6) {
                nx = (width - w) / 2;
                snapX = true;
            }
            if (Math.abs((ny + h / 2) - height / 2) <= 6) {
                ny = (height - h) / 2;
                snapY = true;
            }

            if (!snapX && CrowClientMod.MODULES.isEnabled("hud_snap")) nx = Math.round(nx / 4f) * 4;
            if (!snapY && CrowClientMod.MODULES.isEnabled("hud_snap")) ny = Math.round(ny / 4f) * 4;

            nx = Math.max(0, Math.min(Math.max(0, width - w), nx));
            ny = Math.max(0, Math.min(Math.max(0, height - h), ny));
            dragging.setHudPosition(nx, ny);
            return true;
        }
        return super.mouseDragged(mouseX, mouseY, button, deltaX, deltaY);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        dragging = null;
        snapX = false;
        snapY = false;
        return super.mouseReleased(mouseX, mouseY, button);
    }

    @Override
    public void close() {
        CrowClientMod.saveConfig();
        super.close();
    }
}
