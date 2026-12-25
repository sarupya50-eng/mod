package com.crowclient;

import com.crowclient.account.AccountManager;
import com.crowclient.config.ConfigManager;
import com.crowclient.discord.DiscordRpc;
import com.crowclient.gui.screens.CrowModMenuScreen;
import com.crowclient.gui.screens.HudEditorScreen;
import com.crowclient.hud.HudRenderer;
import com.crowclient.module.ModuleManager;
import com.crowclient.waypoint.WaypointManager;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.client.util.InputUtil;
import net.minecraft.entity.LivingEntity;
import net.minecraft.sound.SoundEvents;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayDeque;
import java.util.Deque;

public class CrowClientMod implements ClientModInitializer {
    public static final String MOD_ID = "crowclient";

    public static final int[] ACCENT_PRESETS = {
            0xFF2E86FF, // Cobalt
            0xFF22C98A, // Emerald
            0xFFA86BFF, // Violet
            0xFFFFB636, // Amber
            0xFFFF5E7E, // Rose
            0xFF2AD4E8  // Cyan
    };
    public static final String[] ACCENT_NAMES = {
            "Cobalt", "Emerald", "Violet", "Amber", "Rose", "Cyan"
    };

    public static ModuleManager MODULES;
    public static WaypointManager WAYPOINTS;

    public static KeyBinding MENU_KEY;
    public static KeyBinding HUD_EDITOR_KEY;
    public static KeyBinding ZOOM_KEY;
    public static KeyBinding FREELOOK_KEY;

    private static final Deque<Long> LEFT_CLICKS = new ArrayDeque<>();
    private static final Deque<Long> RIGHT_CLICKS = new ArrayDeque<>();
    private static final Deque<Toast> TOASTS = new ArrayDeque<>();

    public static int comboCount = 0;
    public static long lastHitTimeMs = 0L;
    public static double lastReachBlocks = 0.0;
    public static double zoomTarget = 0.28;
    public static double zoomCurrent = 1.0;
    public static long lastZoomFrameNs = 0L;
    public static boolean freeLookActive = false;
    public static float freeLookYaw = 0f;
    public static float freeLookPitch = 0f;
    public static boolean toggleSneakActive = false;
    private static boolean prevSneakKeyDown = false;
    public static boolean useCustomTitleScreen = true;
    public static int accentColor = 0xFF2E86FF;
    public static float glassOpacity = 0.48f;
    public static int cornerRadius = 12;
    public static boolean ambientFeathers = true;
    public static boolean uiSounds = true;
    public static boolean smartHud = true;
    public static boolean discordRpc = true;
    public static String discordAppId = "";
    public static boolean voiceEnabled = false;
    public static String skinStyle = "crow";
    public static final long sessionStartMs = System.currentTimeMillis();
    public static String lastServerAddress = "";
    public static String lastServerName = "";
    public static boolean autoReconnect = true;
    public static int reconnectDelaySec = 5;
    public static int reconnectMaxAttempts = 5;
    public static int reconnectAttempts = 0;
    public static String lastDisconnectReason = "";
    public static double savedGamma = -1.0;

    // Live Target Info tracking
    public static String lastTargetName = "";
    public static float lastTargetHp = 0f;
    public static float lastTargetMaxHp = 20f;
    public static long lastTargetTimeMs = 0L;

    public static class Toast {
        public final String title;
        public final String subtitle;
        public final int color;
        public final long createdMs;

        public Toast(String title, String subtitle, int color) {
            this.title = title;
            this.subtitle = subtitle;
            this.color = color;
            this.createdMs = System.currentTimeMillis();
        }
    }

    @Override
    public void onInitializeClient() {
        MODULES = new ModuleManager();
        WAYPOINTS = new WaypointManager();
        ConfigManager.load(MODULES, WAYPOINTS);
        AccountManager.load();
        DiscordRpc.start();

        MENU_KEY = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.crowclient.menu", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_RIGHT_SHIFT, "category.crowclient"));
        HUD_EDITOR_KEY = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.crowclient.hud_editor", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_H, "category.crowclient"));
        ZOOM_KEY = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.crowclient.zoom", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_C, "category.crowclient"));
        FREELOOK_KEY = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.crowclient.freelook", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_V, "category.crowclient"));

        HudRenderCallback.EVENT.register((drawContext, tickCounter) -> {
            MinecraftClient client = MinecraftClient.getInstance();
            if (client == null) return;
            if (client.player != null && !client.options.hudHidden && !(client.currentScreen instanceof HudEditorScreen)) {
                HudRenderer.renderAll(drawContext, client, false);
            }
            HudRenderer.renderToasts(drawContext, client);
        });

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (MENU_KEY.wasPressed()) {
                if (client.currentScreen instanceof CrowModMenuScreen menu) {
                    menu.close();
                } else {
                    client.setScreen(new CrowModMenuScreen(client.currentScreen));
                }
            }
            while (HUD_EDITOR_KEY.wasPressed()) {
                client.setScreen(new HudEditorScreen());
            }

            // Toggle Sprint
            if (client.player != null && MODULES.isEnabled("toggle_sprint")) {
                if (client.options.forwardKey.isPressed() && !client.player.isSneaking() && !client.player.isUsingItem()) {
                    client.player.setSprinting(true);
                }
            }

            // Toggle Sneak (visual crouch toggle on sneak key rising edge)
            if (client.player != null && client.options != null) {
                boolean sneakModOn = MODULES.isEnabled("toggle_sneak");
                boolean keyDown = client.options.sneakKey.isPressed();
                if (sneakModOn && client.currentScreen == null) {
                    if (keyDown && !prevSneakKeyDown) {
                        toggleSneakActive = !toggleSneakActive;
                    }
                    client.options.sneakKey.setPressed(toggleSneakActive);
                } else if (!sneakModOn && toggleSneakActive) {
                    toggleSneakActive = false;
                }
                prevSneakKeyDown = keyDown;
            } else {
                prevSneakKeyDown = false;
                toggleSneakActive = false;
            }

            // FreeLook (360-degree camera orbit while holding V without turning player body)
            if (client.player != null && client.currentScreen == null && MODULES.isEnabled("freelook") && FREELOOK_KEY.isPressed()) {
                if (!freeLookActive) {
                    freeLookActive = true;
                    freeLookYaw = client.player.getYaw();
                    freeLookPitch = client.player.getPitch();
                }
            } else {
                freeLookActive = false;
            }

            // Fullbright (safely restores prior gamma when disabled)
            if (client.options != null && MODULES != null) {
                if (MODULES.isEnabled("fullbright")) {
                    if (savedGamma < 0.0) savedGamma = client.options.getGamma().getValue();
                    if (client.options.getGamma().getValue() < 1.0) {
                        client.options.getGamma().setValue(1.0);
                    }
                } else if (savedGamma >= 0.0) {
                    client.options.getGamma().setValue(savedGamma);
                    savedGamma = -1.0;
                }
            }

            // Reset zoom target back to module setting when key is not held
            if (MODULES != null && !ZOOM_KEY.isPressed()) {
                var zoomMod = MODULES.get("zoom");
                if (zoomMod != null && zoomMod.getSetting("fovFactor") != null) {
                    zoomTarget = Math.max(0.08, Math.min(0.75, zoomMod.getSetting("fovFactor").getNumber()));
                }
            }

            // Keep auto_reconnect module state synced with legacy boolean
            if (MODULES != null && MODULES.get("auto_reconnect") != null) {
                autoReconnect = MODULES.isEnabled("auto_reconnect");
            }

            // Track targeted entity for Target Info HUD
            if (client.targetedEntity instanceof LivingEntity living && living.isAlive()) {
                lastTargetName = living.getName().getString();
                lastTargetHp = living.getHealth();
                lastTargetMaxHp = Math.max(1f, living.getMaxHealth());
                lastTargetTimeMs = System.currentTimeMillis();
            }

            // Track last joined multiplayer server for Home Quick Rejoin & Auto Reconnect
            if (client.getCurrentServerEntry() != null) {
                if (client.player != null && reconnectAttempts > 0) {
                    reconnectAttempts = 0;
                }
                String addr = client.getCurrentServerEntry().address;
                String sname = client.getCurrentServerEntry().name;
                if (addr != null && !addr.isEmpty() && !addr.equals(lastServerAddress)) {
                    lastServerAddress = addr;
                    lastServerName = (sname == null || sname.isEmpty()) ? addr : sname;
                    saveConfig();
                }
            }

            if (System.currentTimeMillis() - lastHitTimeMs > 4000L) {
                comboCount = 0;
            }
        });
    }

    public static void pushToast(String title, String subtitle, int color) {
        if (TOASTS.size() >= 3) {
            TOASTS.pollFirst();
        }
        TOASTS.addLast(new Toast(title, subtitle, color));
    }

    public static Deque<Toast> getToasts() {
        long now = System.currentTimeMillis();
        while (!TOASTS.isEmpty() && now - TOASTS.peekFirst().createdMs > 2400L) {
            TOASTS.pollFirst();
        }
        return TOASTS;
    }

    /** Softened lighter tint of the active theme accent for text/highlights. */
    public static int getAccentLight() {
        int r = Math.min(255, ((accentColor >>> 16) & 0xFF) + 58);
        int g = Math.min(255, ((accentColor >>> 8) & 0xFF) + 58);
        int b = Math.min(255, (accentColor & 0xFF) + 58);
        return 0xFF000000 | (r << 16) | (g << 8) | b;
    }

    /** Apply RGB of active accent with custom alpha (0..255). */
    public static int accentWithAlpha(int alpha) {
        return ((Math.max(0, Math.min(255, alpha))) << 24) | (accentColor & 0x00FFFFFF);
    }

    /** Dynamic frosted panel background color controlled by the Live Glass Opacity slider. */
    public static int panelBg(int rgbHex) {
        int a = Math.max(40, Math.min(238, Math.round(glassOpacity * 255f)));
        return (a << 24) | (rgbHex & 0x00FFFFFF);
    }

    /** Soft optional UI click feedback sound (respects uiSounds & cyber_ui_sfx). */
    public static void playUiClick(float pitch) {
        if (!uiSounds) return;
        if (MODULES != null && MODULES.get("cyber_ui_sfx") != null && !MODULES.isEnabled("cyber_ui_sfx")) return;
        try {
            float mult = 1.0f;
            if (MODULES != null) {
                var sfx = MODULES.get("cyber_ui_sfx");
                if (sfx != null && sfx.getSetting("pitch") != null) {
                    mult = (float) Math.max(0.7, Math.min(1.8, sfx.getSetting("pitch").getNumber()));
                }
            }
            MinecraftClient c = MinecraftClient.getInstance();
            if (c != null && c.getSoundManager() != null) {
                float finalPitch = Math.max(0.5f, Math.min(2.0f, pitch * (mult / 1.15f)));
                c.getSoundManager().play(PositionedSoundInstance.master(SoundEvents.UI_BUTTON_CLICK.value(), finalPitch, 0.28f));
            }
        } catch (Throwable ignored) {
        }
    }

    /** Soft sci-fi chime used by the Settings "Test Voice & Chime" button. */
    public static void playChime() {
        try {
            MinecraftClient c = MinecraftClient.getInstance();
            if (c != null && c.getSoundManager() != null) {
                c.getSoundManager().play(PositionedSoundInstance.master(SoundEvents.BLOCK_NOTE_BLOCK_CHIME.value(), 1.18f, 0.35f));
            }
        } catch (Throwable ignored) {
        }
    }

    public static void recordLeftClick() {
        LEFT_CLICKS.addLast(System.currentTimeMillis());
    }

    public static void recordRightClick() {
        RIGHT_CLICKS.addLast(System.currentTimeMillis());
    }

    public static int getLeftCps() {
        return trimClicks(LEFT_CLICKS);
    }

    public static int getRightCps() {
        return trimClicks(RIGHT_CLICKS);
    }

    private static int trimClicks(Deque<Long> deque) {
        long cutoff = System.currentTimeMillis() - 1000L;
        while (!deque.isEmpty() && deque.peekFirst() < cutoff) {
            deque.pollFirst();
        }
        return deque.size();
    }

    public static void saveConfig() {
        ConfigManager.save(MODULES, WAYPOINTS);
    }
}
