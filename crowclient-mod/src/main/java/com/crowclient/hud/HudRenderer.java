package com.crowclient.hud;

import com.crowclient.CrowClientMod;
import com.crowclient.media.MediaTracker;
import com.crowclient.module.Module;
import com.crowclient.render.DrawHelper;
import com.crowclient.performance.HudCache;
import com.crowclient.waypoint.Waypoint;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.item.BlockItem;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.resource.ResourcePackProfile;
import net.minecraft.util.math.BlockPos;

import java.util.Collection;
import java.util.Locale;

public class HudRenderer {

    public static void renderAll(DrawContext ctx, MinecraftClient client, boolean editorMode) {
        TextRenderer tr = client.textRenderer;
        if (!editorMode && CrowClientMod.MODULES.isEnabled("waypoints") && client.player != null) {
            renderWaypointsHud(ctx, tr, client);
        }
        for (Module m : CrowClientMod.MODULES.getAll()) {
            if (!m.isHud() || !m.isEnabled()) continue;
            if (!editorMode && CrowClientMod.smartHud && !shouldShowSmart(client, m)) continue;
            renderModule(ctx, tr, client, m, editorMode);
        }
    }

    /** Renders crisp 2D horizon direction markers for enabled waypoints (visual-only HUD compass). */
    private static void renderWaypointsHud(DrawContext ctx, TextRenderer tr, MinecraftClient client) {
        if (client.player == null || CrowClientMod.WAYPOINTS == null) return;
        int screenW = client.getWindow().getScaledWidth();
        float playerYaw = client.player.getYaw();
        double px = client.player.getX();
        double py = client.player.getY();
        double pz = client.player.getZ();
        int row = 0;
        for (Waypoint wp : CrowClientMod.WAYPOINTS.getAll()) {
            if (!wp.enabled) continue;
            double dx = wp.x + 0.5 - px;
            double dy = wp.y - py;
            double dz = wp.z + 0.5 - pz;
            double dist = Math.sqrt(dx * dx + dy * dy + dz * dz);
            double targetYaw = Math.toDegrees(Math.atan2(-dx, dz));
            double diff = targetYaw - playerYaw;
            while (diff > 180.0) diff -= 360.0;
            while (diff < -180.0) diff += 360.0;
            if (Math.abs(diff) <= 68.0) {
                int x = screenW / 2 + (int) Math.round((diff / 68.0) * (screenW * 0.42));
                int y = 26 + (row % 3) * 16;
                String label = wp.name + " · " + Math.round(dist) + "m";
                int w = tr.getWidth(label) + 14;
                int bx = Math.max(4, Math.min(screenW - w - 4, x - w / 2));
                DrawHelper.drawGlassCard(ctx, bx, y, w, 14, 4, 0x90090D16, CrowClientMod.accentWithAlpha(185));
                ctx.drawText(tr, label, bx + 7, y + 3, 0xFFFFFFFF, true);
                row++;
            }
        }
    }

    /** Dynamic Smart HUD: fade in context-aware widgets only when relevant. */
    private static boolean shouldShowSmart(MinecraftClient client, Module m) {
        if (client.player == null) return true;
        long now = System.currentTimeMillis();
        String id = m.getId();
        ItemStack main = client.player.getMainHandStack();
        ItemStack off = client.player.getOffHandStack();
        if ("arrow_counter".equals(id) || "bow_charge".equals(id)) {
            return main.isOf(Items.BOW) || main.isOf(Items.CROSSBOW) || off.isOf(Items.BOW) || off.isOf(Items.CROSSBOW);
        }
        if ("totem_counter".equals(id)) {
            return main.isOf(Items.TOTEM_OF_UNDYING) || off.isOf(Items.TOTEM_OF_UNDYING) || client.player.getHealth() <= 12f;
        }
        if ("elytra_durability".equals(id)) {
            return client.player.getInventory().getArmorStack(2).isOf(Items.ELYTRA);
        }
        if ("combo_counter".equals(id) || "reach_display".equals(id)) {
            return now - CrowClientMod.lastHitTimeMs < 8000L;
        }
        return true;
    }

    public static void renderToasts(DrawContext ctx, MinecraftClient client) {
        if (client == null || client.getWindow() == null) return;
        TextRenderer tr = client.textRenderer;
        int screenW = client.getWindow().getScaledWidth();
        int screenH = client.getWindow().getScaledHeight();
        long now = System.currentTimeMillis();
        int y = screenH - 42;

        for (CrowClientMod.Toast t : CrowClientMod.getToasts()) {
            long age = now - t.createdMs;
            float in = Math.min(1f, age / 180f);
            float out = age > 2000L ? Math.max(0f, 1f - (age - 2000L) / 400f) : 1f;
            float alpha = in * out;
            if (alpha <= 0.02f) continue;

            int tw = Math.max(118, Math.max(tr.getWidth(t.title), tr.getWidth(t.subtitle)) + 26);
            int slide = Math.round((1f - in) * 28f);
            int x = screenW - tw - 12 + slide;
            int bgA = Math.round(alpha * 205f);
            int bdA = Math.round(alpha * 92f);
            int barA = Math.round(alpha * 255f);
            int txtA = Math.round(alpha * 255f);

            int bg = (bgA << 24) | 0x0A0E17;
            int bd = (bdA << 24) | 0xFFFFFF;
            int bar = (barA << 24) | (t.color & 0x00FFFFFF);

            DrawHelper.drawGlassCard(ctx, x, y, tw, 30, 8, bg, bd);
            DrawHelper.fillRounded(ctx, x + 4, y + 6, 3, 18, 1, bar);
            ctx.drawText(tr, t.title, x + 12, y + 6, (txtA << 24) | 0xFFFFFF, true);
            ctx.drawText(tr, t.subtitle, x + 12, y + 17, (Math.round(alpha * 195f) << 24) | 0xB8C5D8, true);
            y -= 36;
        }
    }

    public static int[] getBoxSize(MinecraftClient client, Module m) {
        if ("armor_status".equals(m.getId())) return new int[]{88, 72};
        if ("keystrokes".equals(m.getId())) return new int[]{84, 86};
        if ("potion_status".equals(m.getId())) return new int[]{116, 44};
        if ("target_info".equals(m.getId())) return new int[]{132, 34};
        if ("ping".equals(m.getId())) return new int[]{Math.max(66, client.textRenderer.getWidth(getTextFor(client, m)) + 26), 18};
        if ("memory_usage".equals(m.getId())) return new int[]{112, 22};
        if ("coordinates".equals(m.getId())) return new int[]{118, 18};
        if ("now_playing".equals(m.getId())) return new int[]{162, 34};
        String text = getTextFor(client, m);
        return new int[]{Math.max(54, client.textRenderer.getWidth(text) + 18), 18};
    }

    private static void renderModule(DrawContext ctx, TextRenderer tr, MinecraftClient client, Module m, boolean editorMode) {
        ctx.getMatrices().push();
        ctx.getMatrices().translate(m.getHudX(), m.getHudY(), 0);
        ctx.getMatrices().scale(m.getScale(), m.getScale(), 1.0f);
        drawModuleBody(ctx, tr, client, m, editorMode, false);
        ctx.getMatrices().pop();
    }

    /** Renders a live centered preview of a single HUD module inside the Right Shift Options panel. */
    public static void renderModulePreview(DrawContext ctx, MinecraftClient client, Module m, int centerX, int centerY) {
        if (client == null || m == null) return;
        TextRenderer tr = client.textRenderer;
        int[] sz = getBoxSize(client, m);
        float previewScale = Math.max(0.65f, Math.min(1.55f, m.getScale()));
        ctx.getMatrices().push();
        ctx.getMatrices().translate(centerX - (sz[0] * previewScale) / 2f, centerY - (sz[1] * previewScale) / 2f, 0);
        ctx.getMatrices().scale(previewScale, previewScale, 1.0f);
        drawModuleBody(ctx, tr, client, m, false, true);
        ctx.getMatrices().pop();
    }

    private static void drawModuleBody(DrawContext ctx, TextRenderer tr, MinecraftClient client, Module m, boolean editorMode, boolean previewMode) {
        String id = m.getId();
        if ("armor_status".equals(id)) {
            renderArmor(ctx, tr, client, m, editorMode, previewMode);
        } else if ("keystrokes".equals(id)) {
            renderKeystrokes(ctx, tr, client, m, editorMode, previewMode);
        } else if ("potion_status".equals(id)) {
            renderPotions(ctx, tr, client, m, editorMode, previewMode);
        } else if ("target_info".equals(id)) {
            renderTargetInfo(ctx, tr, m, editorMode, previewMode);
        } else if ("ping".equals(id)) {
            renderPing(ctx, tr, client, m, editorMode);
        } else if ("memory_usage".equals(id)) {
            renderMemory(ctx, tr, m, editorMode);
        } else if ("coordinates".equals(id)) {
            renderCoordinates(ctx, tr, client, m, editorMode);
        } else if ("now_playing".equals(id)) {
            renderNowPlaying(ctx, tr, m, editorMode, previewMode);
        } else {
            String label = getTextFor(client, m);
            int w = tr.getWidth(label) + 18;
            int barCol = m.getTextColor() == 0xFFFFFFFF ? CrowClientMod.getAccentLight() : m.getTextColor();
            if (m.isShowBackground()) {
                int bg = editorMode ? 0xA810223D : 0x8E090D16;
                int bd = editorMode ? CrowClientMod.accentWithAlpha(220) : 0x36FFFFFF;
                DrawHelper.drawGlassCard(ctx, 0, 0, w, 17, 5, bg, bd);
                DrawHelper.fillRounded(ctx, 3, 4, 2, 9, 1, barCol);
            } else if (editorMode) {
                DrawHelper.drawRoundedBorder(ctx, 0, 0, w, 17, 5, CrowClientMod.accentWithAlpha(185));
            }
            ctx.drawText(tr, label, m.isShowBackground() ? 9 : 4, 5, getDynamicColor(client, m), m.isTextShadow());
        }
    }

    private static int withAlpha(int argb, int alpha) {
        return (Math.max(0, Math.min(255, alpha)) << 24) | (argb & 0x00FFFFFF);
    }

    private static int getDynamicColor(MinecraftClient client, Module m) {
        if ("fps".equals(m.getId()) && m.getTextColor() == 0xFFFFFFFF) {
            int fps = client.getCurrentFps();
            if (fps >= 120) return 0xFF7CF0BA;
            if (fps < 55) return 0xFFFF8397;
        }
        return m.getTextColor();
    }

    private static int getPingMs(MinecraftClient client) {
        if (client.player != null && client.getNetworkHandler() != null) {
            PlayerListEntry entry = client.getNetworkHandler().getPlayerListEntry(client.player.getUuid());
            if (entry != null) return Math.max(0, entry.getLatency());
        }
        return 0;
    }

    private static void renderPing(DrawContext ctx, TextRenderer tr, MinecraftClient client, Module m, boolean editorMode) {
        int ping = getPingMs(client);
        String label = ping + " ms";
        int bars = ping < 60 ? 4 : (ping < 120 ? 3 : (ping < 200 ? 2 : 1));
        int autoCol = ping < 70 ? 0xFF5CE6A0 : (ping < 140 ? 0xFFFFCF5C : 0xFFFF6B81);
        int col = m.getTextColor() == 0xFFFFFFFF ? autoCol : m.getTextColor();
        int w = tr.getWidth(label) + 27;
        if (m.isShowBackground()) {
            int bg = editorMode ? 0xA810223D : 0x8E090D16;
            int bd = editorMode ? CrowClientMod.accentWithAlpha(220) : 0x36FFFFFF;
            DrawHelper.drawGlassCard(ctx, 0, 0, w, 17, 5, bg, bd);
        } else if (editorMode) {
            DrawHelper.drawRoundedBorder(ctx, 0, 0, w, 17, 5, CrowClientMod.accentWithAlpha(185));
        }
        // Mini 4-bar live signal meter
        for (int i = 0; i < 4; i++) {
            int bh = 3 + i * 2;
            ctx.fill(5 + i * 3, 13 - bh, 7 + i * 3, 13, i < bars ? col : 0x38FFFFFF);
        }
        ctx.drawText(tr, label, 20, 5, col, m.isTextShadow());
    }

    private static void renderMemory(DrawContext ctx, TextRenderer tr, Module m, boolean editorMode) {
        long used = HudCache.getMemUsedMb();
        float frac = HudCache.getMemFrac();
        int pct = HudCache.getMemPct();
        int autoBar = pct < 65 ? CrowClientMod.getAccentLight() : (pct < 82 ? 0xFFFFC145 : 0xFFFF5E7E);
        int barCol = m.getTextColor() == 0xFFFFFFFF ? autoBar : m.getTextColor();
        if (m.isShowBackground()) {
            int bg = editorMode ? 0xA810223D : 0x8E090D16;
            int bd = editorMode ? CrowClientMod.accentWithAlpha(220) : 0x36FFFFFF;
            DrawHelper.drawGlassCard(ctx, 0, 0, 112, 22, 6, bg, bd);
        } else if (editorMode) {
            DrawHelper.drawRoundedBorder(ctx, 0, 0, 112, 22, 6, CrowClientMod.accentWithAlpha(185));
        }
        ctx.drawText(tr, "RAM  " + pct + "%", 7, 4, m.getTextColor(), m.isTextShadow());
        String sub = used + "MB";
        ctx.drawText(tr, sub, 106 - tr.getWidth(sub), 4, 0xFFB0BDCE, m.isTextShadow());
        DrawHelper.fillRounded(ctx, 7, 15, 98, 4, 2, 0x33FFFFFF);
        DrawHelper.fillRounded(ctx, 7, 15, Math.max(4, Math.round(98 * frac)), 4, 2, barCol);
    }

    private static void renderCoordinates(DrawContext ctx, TextRenderer tr, MinecraftClient client, Module m, boolean editorMode) {
        int x = 0, y = 64, z = 0;
        if (client.player != null) {
            BlockPos pos = client.player.getBlockPos();
            x = pos.getX();
            y = pos.getY();
            z = pos.getZ();
        }
        String sx = x + "";
        String sy = y + "";
        String sz = z + "";
        int totalW = 14 + tr.getWidth("X " + sx + "  Y " + sy + "  Z " + sz);
        if (m.isShowBackground()) {
            int bg = editorMode ? 0xA810223D : 0x8E090D16;
            int bd = editorMode ? CrowClientMod.accentWithAlpha(220) : 0x36FFFFFF;
            DrawHelper.drawGlassCard(ctx, 0, 0, totalW, 17, 5, bg, bd);
        } else if (editorMode) {
            DrawHelper.drawRoundedBorder(ctx, 0, 0, totalW, 17, 5, CrowClientMod.accentWithAlpha(185));
        }
        int cx = 7;
        int accent = m.getTextColor() == 0xFFFFFFFF ? CrowClientMod.getAccentLight() : m.getTextColor();
        ctx.drawText(tr, "X ", cx, 5, accent, m.isTextShadow()); cx += tr.getWidth("X ");
        ctx.drawText(tr, sx + "  ", cx, 5, m.getTextColor(), m.isTextShadow()); cx += tr.getWidth(sx + "  ");
        ctx.drawText(tr, "Y ", cx, 5, accent, m.isTextShadow()); cx += tr.getWidth("Y ");
        ctx.drawText(tr, sy + "  ", cx, 5, m.getTextColor(), m.isTextShadow()); cx += tr.getWidth(sy + "  ");
        ctx.drawText(tr, "Z ", cx, 5, accent, m.isTextShadow()); cx += tr.getWidth("Z ");
        ctx.drawText(tr, sz, cx, 5, m.getTextColor(), m.isTextShadow());
    }

    private static void renderTargetInfo(DrawContext ctx, TextRenderer tr, Module m, boolean editorMode, boolean previewMode) {
        long age = System.currentTimeMillis() - CrowClientMod.lastTargetTimeMs;
        boolean hasLive = !CrowClientMod.lastTargetName.isEmpty() && age < 3500L;
        if (!hasLive && !editorMode && !previewMode) return;

        String name = hasLive ? CrowClientMod.lastTargetName : "Target Player";
        float hp = hasLive ? CrowClientMod.lastTargetHp : 16.5f;
        float maxHp = hasLive ? CrowClientMod.lastTargetMaxHp : 20f;
        float frac = Math.max(0f, Math.min(1f, hp / maxHp));
        int autoBar = frac > 0.55f ? 0xFF3DD68C : (frac > 0.25f ? 0xFFFFC145 : 0xFFFF5E7E);
        int accent = m.getTextColor() == 0xFFFFFFFF ? CrowClientMod.getAccentLight() : m.getTextColor();
        int barCol = m.getTextColor() == 0xFFFFFFFF ? autoBar : m.getTextColor();

        int w = 132;
        if (m.isShowBackground()) {
            DrawHelper.drawGlassCard(ctx, 0, 0, w, 34, 8, editorMode ? 0xB810223D : 0x9C090D16, editorMode ? CrowClientMod.accentWithAlpha(235) : 0x4AFFFFFF);
            DrawHelper.fillRounded(ctx, 4, 6, 3, 22, 1, accent);
        } else if (editorMode) {
            DrawHelper.drawRoundedBorder(ctx, 0, 0, w, 34, 8, CrowClientMod.accentWithAlpha(185));
        }
        ctx.drawText(tr, name, 12, 6, m.getTextColor(), m.isTextShadow());
        DrawHelper.drawCrowWingMark(ctx, w - 11, 9, accent);
        String hpText = String.format(Locale.US, "%.1f HP", hp);
        ctx.drawText(tr, hpText, 12, 17, 0xFFB8C5D8, m.isTextShadow());
        DrawHelper.fillRounded(ctx, 56, 20, 68, 5, 2, 0x33FFFFFF);
        DrawHelper.fillRounded(ctx, 56, 20, Math.max(4, Math.round(68 * frac)), 5, 2, barCol);
    }

    private static void renderNowPlaying(DrawContext ctx, TextRenderer tr, Module m, boolean editorMode, boolean previewMode) {
        MediaTracker.ensureStarted();
        boolean hasLive = MediaTracker.playing && !MediaTracker.track.isEmpty();
        if (!hasLive && !editorMode && !previewMode) return;

        String title = hasLive ? MediaTracker.track : "Blinding Lights";
        String sub = hasLive ? (MediaTracker.artist + " · " + MediaTracker.source) : "The Weeknd · Spotify";
        int srcCol = hasLive ? MediaTracker.getSourceColor() : 0xFF1DB954;
        int accent = m.getTextColor() == 0xFFFFFFFF ? srcCol : m.getTextColor();
        int w = 162;
        int h = 34;

        if (m.isShowBackground()) {
            DrawHelper.drawGlassCard(ctx, 0, 0, w, h, 8,
                    editorMode ? 0xB810223D : 0x9C090D16,
                    editorMode ? CrowClientMod.accentWithAlpha(235) : 0x42FFFFFF);
            DrawHelper.fillRounded(ctx, 5, 5, 24, 24, 5, withAlpha(accent, 58));
            DrawHelper.drawRoundedBorder(ctx, 5, 5, 24, 24, 5, withAlpha(accent, 190));
        } else if (editorMode) {
            DrawHelper.drawRoundedBorder(ctx, 0, 0, w, h, 8, CrowClientMod.accentWithAlpha(185));
        }

        // Animated 4-bar audio equalizer inside album-art socket
        double now = System.currentTimeMillis() / 160.0;
        for (int i = 0; i < 4; i++) {
            int bh = 4 + Math.round((float) (Math.abs(Math.sin(now + i * 1.15)) * 11f));
            DrawHelper.fillRounded(ctx, 9 + i * 4, 24 - bh, 3, bh, 1, accent);
        }

        int maxTxt = w - 42;
        ctx.drawText(tr, tr.trimToWidth(title, maxTxt), 34, 6, m.getTextColor(), m.isTextShadow());
        ctx.drawText(tr, tr.trimToWidth(sub, maxTxt), 34, 17, 0xFFAAB8CC, m.isTextShadow());

        // Subtle live progress bar along bottom
        float prog = (float) ((System.currentTimeMillis() % 180000L) / 180000.0);
        DrawHelper.fillRounded(ctx, 34, 27, w - 42, 2, 1, 0x2CFFFFFF);
        DrawHelper.fillRounded(ctx, 34, 27, Math.max(6, Math.round((w - 42) * prog)), 2, 1, accent);
    }

    private static String getTextFor(MinecraftClient client, Module m) {
        switch (m.getId()) {
            case "fps":
                return client.getCurrentFps() + " FPS";
            case "cps":
                return CrowClientMod.getLeftCps() + " | " + CrowClientMod.getRightCps() + " CPS";
            case "ping":
                return getPingMs(client) + " ms";
            case "clock": {
                boolean h24 = m.getSetting("format24h") != null && m.getSetting("format24h").getBool();
                return HudCache.getClock(h24);
            }
            case "direction":
                return client.player != null ? client.player.getHorizontalFacing().asString().toUpperCase(Locale.ROOT) : "NORTH";
            case "biome": {
                if (client.player == null || client.world == null) return "Plains";
                String key = client.world.getBiome(client.player.getBlockPos()).getIdAsString();
                int idx = key.indexOf(':');
                return idx >= 0 ? key.substring(idx + 1).replace('_', ' ') : key;
            }
            case "combo_counter":
                return CrowClientMod.comboCount + " Combo";
            case "reach_display":
                return String.format(Locale.US, "%.2f blocks", CrowClientMod.lastReachBlocks);
            case "server_ip": {
                if (CrowClientMod.MODULES.isEnabled("streamer_mode")) return "Hidden IP";
                return client.getCurrentServerEntry() != null ? client.getCurrentServerEntry().address : "Singleplayer";
            }
            case "speedometer": {
                if (client.player == null) return "0.0 m/s";
                double dx = client.player.getX() - client.player.prevX;
                double dz = client.player.getZ() - client.player.prevZ;
                return String.format(Locale.US, "%.1f m/s", Math.hypot(dx, dz) * 20.0);
            }
            case "day_counter":
                return client.world != null ? "Day " + (client.world.getTimeOfDay() / 24000L) : "Day 1";
            case "tool_durability": {
                if (client.player == null) return "Durability --";
                ItemStack held = client.player.getMainHandStack();
                if (held.isEmpty() || !held.isDamageable()) return "Durability --";
                return (held.getMaxDamage() - held.getDamage()) + "/" + held.getMaxDamage();
            }
            case "elytra_durability": {
                if (client.player == null) return "Elytra --";
                ItemStack chest = client.player.getInventory().getArmorStack(2);
                if (!chest.isOf(Items.ELYTRA)) return "Elytra Off";
                return "Elytra " + (chest.getMaxDamage() - chest.getDamage());
            }
            case "arrow_counter":
                return countItem(client, Items.ARROW) + " Arrows";
            case "totem_counter":
                return countItem(client, Items.TOTEM_OF_UNDYING) + " Totems";
            case "gapple_counter":
                return countItem(client, Items.GOLDEN_APPLE) + " Gapples";
            case "crystal_counter":
                return countItem(client, Items.END_CRYSTAL) + " Crystals";
            case "health_numeric":
                return client.player != null ? String.format(Locale.US, "%.1f HP", client.player.getHealth()) : "20.0 HP";
            case "saturation_bar":
                return client.player != null ? String.format(Locale.US, "Sat %.1f", client.player.getHungerManager().getSaturationLevel()) : "Sat 5.0";
            case "bow_charge": {
                if (client.player == null || !client.player.isUsingItem()) return "Bow 0%";
                ItemStack active = client.player.getActiveItem();
                if (!active.isOf(Items.BOW) && !active.isOf(Items.CROSSBOW)) return "Bow 0%";
                int used = client.player.getItemUseTime();
                float maxTicks = active.isOf(Items.CROSSBOW) ? Math.max(1f, active.getMaxUseTime(client.player)) : 20f;
                int pct = Math.min(100, Math.round((used / maxTicks) * 100f));
                return "Bow " + pct + "%";
            }
            case "pearl_cooldown": {
                if (client.player == null) return "Pearl Ready";
                float prog = client.player.getItemCooldownManager().getCooldownProgress(new ItemStack(Items.ENDER_PEARL), 0.0f);
                return prog > 0.001f ? String.format(Locale.US, "Pearl %.0f%%", prog * 100f) : "Pearl Ready";
            }
            case "block_counter": {
                if (client.player == null) return "0 Blocks";
                ItemStack main = client.player.getMainHandStack();
                if (!(main.getItem() instanceof BlockItem)) {
                    int totalBlocks = 0;
                    for (int i = 0; i < client.player.getInventory().size(); i++) {
                        ItemStack st = client.player.getInventory().getStack(i);
                        if (st.getItem() instanceof BlockItem) totalBlocks += st.getCount();
                    }
                    return totalBlocks + " Blocks";
                }
                return countItem(client, main.getItem()) + " Blocks";
            }
            case "pack_display": {
                if (client.getResourcePackManager() == null) return "Vanilla";
                Collection<ResourcePackProfile> enabled = client.getResourcePackManager().getEnabledProfiles();
                String top = "Vanilla";
                for (ResourcePackProfile p : enabled) {
                    String pid = p.getId();
                    if (!"vanilla".equals(pid) && !"fabric".equals(pid)) {
                        top = p.getDisplayName().getString();
                    }
                }
                return top.length() > 18 ? top.substring(0, 18) + "…" : top;
            }
            case "toggle_sprint":
                if (CrowClientMod.toggleSneakActive) return "Sneaking";
                return client.player != null && client.player.isSprinting() ? "Sprinting" : "Sprint Ready";
            default:
                return m.getName();
        }
    }

    private static int countItem(MinecraftClient client, net.minecraft.item.Item item) {
        if (client.player == null) return 0;
        int total = 0;
        for (int i = 0; i < client.player.getInventory().size(); i++) {
            ItemStack st = client.player.getInventory().getStack(i);
            if (st.isOf(item)) total += st.getCount();
        }
        return total;
    }

    private static void renderArmor(DrawContext ctx, TextRenderer tr, MinecraftClient client, Module m, boolean editorMode, boolean previewMode) {
        if (editorMode) {
            DrawHelper.drawRoundedBorder(ctx, -2, -2, 92, 76, 7, CrowClientMod.accentWithAlpha(200));
        }
        if (client.player == null || previewMode) {
            int[] pcts = { 98, 86, 48, 91 };
            String[] names = { "H", "C", "L", "B" };
            int rowY = 2;
            for (int i = 0; i < 4; i++) {
                float frac = pcts[i] / 100f;
                int autoCol = pcts[i] > 50 ? 0xFF3DD68C : (pcts[i] > 25 ? 0xFFFFC145 : 0xFFFF5A6E);
                int barCol = m.getTextColor() == 0xFFFFFFFF ? autoCol : m.getTextColor();
                if (m.isShowBackground()) {
                    DrawHelper.drawGlassCard(ctx, 0, rowY, 82, 16, 4, 0x84090D16, 0x2EFFFFFF);
                }
                ctx.drawText(tr, names[i], 5, rowY + 4, m.getTextColor(), m.isTextShadow());
                ctx.drawText(tr, pcts[i] + "%", 21, rowY + 4, barCol, m.isTextShadow());
                DrawHelper.fillRounded(ctx, 50, rowY + 6, 28, 4, 2, 0x33FFFFFF);
                DrawHelper.fillRounded(ctx, 50, rowY + 6, Math.max(2, Math.round(28 * frac)), 4, 2, barCol);
                rowY += 18;
            }
            return;
        }
        int rowY = 2;
        for (int i = 3; i >= 0; i--) {
            ItemStack stack = client.player.getInventory().getArmorStack(i);
            if (stack.isEmpty() && !editorMode) continue;
            if (!stack.isEmpty()) {
                if (m.isShowBackground()) {
                    DrawHelper.drawGlassCard(ctx, 0, rowY, 82, 16, 4, 0x84090D16, 0x2EFFFFFF);
                }
                ctx.drawItem(stack, 1, rowY);
                if (stack.isDamageable()) {
                    int left = stack.getMaxDamage() - stack.getDamage();
                    float frac = left / (float) stack.getMaxDamage();
                    int pct = Math.round(frac * 100f);
                    int autoCol = pct > 50 ? 0xFF3DD68C : (pct > 25 ? 0xFFFFC145 : 0xFFFF5A6E);
                    int barCol = m.getTextColor() == 0xFFFFFFFF ? autoCol : m.getTextColor();
                    ctx.drawText(tr, pct + "%", 21, rowY + 4, barCol, m.isTextShadow());
                    DrawHelper.fillRounded(ctx, 50, rowY + 6, 28, 4, 2, 0x33FFFFFF);
                    DrawHelper.fillRounded(ctx, 50, rowY + 6, Math.max(2, Math.round(28 * frac)), 4, 2, barCol);
                }
            }
            rowY += 18;
        }
    }

    private static void renderKeystrokes(DrawContext ctx, TextRenderer tr, MinecraftClient client, Module m, boolean editorMode, boolean previewMode) {
        boolean wDown = previewMode || (client.options != null && client.options.forwardKey.isPressed());
        boolean aDown = !previewMode && client.options != null && client.options.leftKey.isPressed();
        boolean sDown = !previewMode && client.options != null && client.options.backKey.isPressed();
        boolean dDown = !previewMode && client.options != null && client.options.rightKey.isPressed();
        boolean lDown = !previewMode && client.options != null && client.options.attackKey.isPressed();
        boolean rDown = !previewMode && client.options != null && client.options.useKey.isPressed();
        boolean jDown = !previewMode && client.options != null && client.options.jumpKey.isPressed();
        String lSub = previewMode ? "11 CPS" : CrowClientMod.getLeftCps() + " CPS";
        String rSub = previewMode ? "8 CPS" : CrowClientMod.getRightCps() + " CPS";

        drawKey(ctx, tr, 29, 0, 26, 22, "W", null, wDown, m);
        drawKey(ctx, tr, 0, 25, 26, 22, "A", null, aDown, m);
        drawKey(ctx, tr, 29, 25, 26, 22, "S", null, sDown, m);
        drawKey(ctx, tr, 58, 25, 26, 22, "D", null, dDown, m);
        drawKey(ctx, tr, 0, 50, 41, 22, "LMB", lSub, lDown, m);
        drawKey(ctx, tr, 43, 50, 41, 22, "RMB", rSub, rDown, m);
        drawKey(ctx, tr, 0, 74, 84, 11, "—", null, jDown, m);
        if (editorMode) {
            DrawHelper.drawRoundedBorder(ctx, -2, -2, 88, 89, 6, CrowClientMod.accentWithAlpha(220));
        }
    }

    private static void drawKey(DrawContext ctx, TextRenderer tr, int x, int y, int w, int h, String text, String sub, boolean pressed, Module m) {
        int customCol = m.getTextColor();
        boolean hasCustom = customCol != 0xFFFFFFFF;
        int pressBg = hasCustom ? withAlpha(customCol, 200) : CrowClientMod.accentWithAlpha(215);
        int pressBd = hasCustom ? customCol : CrowClientMod.getAccentLight();
        int txtCol = pressed ? 0xFFFFFFFF : customCol;
        int subCol = pressed ? 0xFFF2F7FF : (hasCustom ? withAlpha(customCol, 205) : 0xFF9FB0C8);

        if (m.isShowBackground()) {
            int bg = pressed ? pressBg : 0x8E090D16;
            int bd = pressed ? pressBd : 0x3AFFFFFF;
            DrawHelper.drawGlassCard(ctx, x, y, w, h, 4, bg, bd);
        } else {
            // No-background mode: clean floating key text with subtle pressed underline
            if (pressed) {
                DrawHelper.fillRounded(ctx, x + 4, y + h - 2, w - 8, 2, 1, pressBd);
            }
        }
        if (sub != null) {
            int tw = tr.getWidth(text);
            int sw = tr.getWidth(sub);
            ctx.drawText(tr, text, x + (w - tw) / 2, y + 3, txtCol, m.isTextShadow());
            ctx.drawText(tr, sub, x + (w - sw) / 2, y + 12, subCol, m.isTextShadow());
        } else {
            int tw = tr.getWidth(text);
            ctx.drawText(tr, text, x + (w - tw) / 2, y + (h - 7) / 2, txtCol, m.isTextShadow());
        }
    }

    private static void renderPotions(DrawContext ctx, TextRenderer tr, MinecraftClient client, Module m, boolean editorMode, boolean previewMode) {
        int accent = m.getTextColor() == 0xFFFFFFFF ? CrowClientMod.getAccentLight() : m.getTextColor();
        if (client.player == null || previewMode) {
            String[] sample = { "Speed II  1:42", "Fire Res  5:10" };
            int rowY = 0;
            for (String line : sample) {
                int w = tr.getWidth(line) + 16;
                if (m.isShowBackground()) {
                    DrawHelper.drawGlassCard(ctx, 0, rowY, w, 16, 5, 0x8E090D16, 0x30FFFFFF);
                    DrawHelper.fillRounded(ctx, 3, rowY + 4, 2, 8, 1, accent);
                }
                ctx.drawText(tr, line, m.isShowBackground() ? 9 : 2, rowY + 4, m.getTextColor(), m.isTextShadow());
                rowY += 18;
            }
            return;
        }
        int rowY = 0;
        for (StatusEffectInstance inst : client.player.getStatusEffects()) {
            String name = inst.getEffectType().value().getName().getString();
            int sec = Math.max(0, inst.getDuration() / 20);
            String time = String.format(Locale.US, "%d:%02d", sec / 60, sec % 60);
            String line = name + "  " + time;
            int w = tr.getWidth(line) + 16;
            if (m.isShowBackground()) {
                DrawHelper.drawGlassCard(ctx, 0, rowY, w, 16, 5, 0x8E090D16, 0x30FFFFFF);
                DrawHelper.fillRounded(ctx, 3, rowY + 4, 2, 8, 1, accent);
            }
            ctx.drawText(tr, line, m.isShowBackground() ? 9 : 2, rowY + 4, m.getTextColor(), m.isTextShadow());
            rowY += 18;
        }
        if (editorMode && rowY == 0) {
            if (m.isShowBackground()) {
                DrawHelper.drawGlassCard(ctx, 0, 0, 112, 18, 5, 0xA810223D, CrowClientMod.accentWithAlpha(220));
            } else {
                DrawHelper.drawRoundedBorder(ctx, 0, 0, 112, 18, 5, CrowClientMod.accentWithAlpha(185));
            }
            ctx.drawText(tr, "Potion Effects", 7, 5, m.getTextColor(), m.isTextShadow());
        }
    }
}
