package com.crowclient.config;

import com.crowclient.CrowClientMod;
import com.crowclient.module.Module;
import com.crowclient.module.ModuleManager;
import com.crowclient.module.ModuleProfile;
import com.crowclient.waypoint.Waypoint;
import com.crowclient.waypoint.WaypointManager;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class ConfigManager {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path CONFIG_PATH = FabricLoader.getInstance().getConfigDir().resolve("crowclient.json");

    private static class ConfigData {
        String activeProfile = "Main";
        boolean useCustomTitleScreen = true;
        int accentColor = 0xFF2E86FF;
        float glassOpacity = 0.48f;
        int cornerRadius = 12;
        boolean ambientFeathers = true;
        boolean uiSounds = true;
        boolean smartHud = true;
        boolean discordRpc = true;
        String discordAppId = "";
        boolean voiceEnabled = false;
        String skinStyle = "crow";
        String lastServerAddress = "";
        String lastServerName = "";
        boolean autoReconnect = true;
        int reconnectDelaySec = 5;
        int reconnectMaxAttempts = 5;
        Map<String, Boolean> enabled = new HashMap<>();
        Map<String, Boolean> favorites = new HashMap<>();
        Map<String, int[]> hudPositions = new HashMap<>();
        Map<String, Float> hudScales = new HashMap<>();
        Map<String, Boolean> showBackground = new HashMap<>();
        Map<String, Boolean> textShadow = new HashMap<>();
        Map<String, Integer> textColor = new HashMap<>();
        Map<String, Boolean> settingBools = new HashMap<>();
        Map<String, Double> settingNums = new HashMap<>();
        Map<String, Integer> settingColors = new HashMap<>();
        List<ModuleProfile> profiles = new ArrayList<>();
        List<Waypoint> waypoints = new ArrayList<>();
    }

    public static void load(ModuleManager modules, WaypointManager waypoints) {
        if (!Files.exists(CONFIG_PATH)) return;
        try {
            String json = Files.readString(CONFIG_PATH);
            ConfigData data = GSON.fromJson(json, ConfigData.class);
            if (data == null) return;

            CrowClientMod.useCustomTitleScreen = data.useCustomTitleScreen;
            if (data.accentColor != 0) CrowClientMod.accentColor = data.accentColor;
            CrowClientMod.glassOpacity = Math.max(0.25f, Math.min(0.90f, data.glassOpacity));
            CrowClientMod.cornerRadius = Math.max(4, Math.min(18, data.cornerRadius));
            CrowClientMod.ambientFeathers = data.ambientFeathers;
            CrowClientMod.uiSounds = data.uiSounds;
            CrowClientMod.smartHud = data.smartHud;
            CrowClientMod.discordRpc = data.discordRpc;
            if (data.discordAppId != null) CrowClientMod.discordAppId = data.discordAppId.trim();
            CrowClientMod.voiceEnabled = data.voiceEnabled;
            if (data.skinStyle != null && !data.skinStyle.isBlank()) CrowClientMod.skinStyle = data.skinStyle;
            if (data.lastServerAddress != null) CrowClientMod.lastServerAddress = data.lastServerAddress;
            if (data.lastServerName != null) CrowClientMod.lastServerName = data.lastServerName;
            CrowClientMod.autoReconnect = data.autoReconnect;
            CrowClientMod.reconnectDelaySec = Math.max(1, Math.min(60, data.reconnectDelaySec));
            CrowClientMod.reconnectMaxAttempts = Math.max(0, Math.min(25, data.reconnectMaxAttempts));
            for (Module m : modules.getAll()) {
                if (data.enabled != null && data.enabled.containsKey(m.getId())) {
                    m.setEnabled(data.enabled.get(m.getId()));
                }
                if (data.favorites != null && data.favorites.containsKey(m.getId())) {
                    m.setFavorite(Boolean.TRUE.equals(data.favorites.get(m.getId())));
                }
                if (data.hudPositions != null && data.hudPositions.containsKey(m.getId())) {
                    int[] pos = data.hudPositions.get(m.getId());
                    if (pos != null && pos.length == 2) m.setHudPosition(pos[0], pos[1]);
                }
                if (data.hudScales != null && data.hudScales.containsKey(m.getId())) {
                    m.setScale(data.hudScales.get(m.getId()));
                }
                if (data.showBackground != null && data.showBackground.containsKey(m.getId())) {
                    m.setShowBackground(data.showBackground.get(m.getId()));
                }
                if (data.textShadow != null && data.textShadow.containsKey(m.getId())) {
                    m.setTextShadow(data.textShadow.get(m.getId()));
                }
                if (data.textColor != null && data.textColor.containsKey(m.getId())) {
                    m.setTextColor(data.textColor.get(m.getId()));
                }
                for (var s : m.getSettings()) {
                    String sk = m.getId() + "." + s.getKey();
                    switch (s.getType()) {
                        case BOOLEAN -> {
                            if (data.settingBools != null && data.settingBools.containsKey(sk)) {
                                s.setBool(Boolean.TRUE.equals(data.settingBools.get(sk)));
                            }
                        }
                        case NUMBER -> {
                            if (data.settingNums != null && data.settingNums.containsKey(sk)) {
                                s.setNumber(data.settingNums.get(sk));
                            }
                        }
                        case COLOR -> {
                            if (data.settingColors != null && data.settingColors.containsKey(sk)) {
                                s.setColor(data.settingColors.get(sk));
                            }
                        }
                    }
                }
            }
            if (data.profiles != null && !data.profiles.isEmpty()) {
                modules.getProfiles().clear();
                modules.getProfiles().addAll(data.profiles);
            }
            if (data.activeProfile != null) {
                modules.switchProfile(data.activeProfile);
            }
            if (data.waypoints != null) {
                waypoints.getAll().clear();
                waypoints.getAll().addAll(data.waypoints);
            }
        } catch (IOException ignored) {
        }
    }

    public static void save(ModuleManager modules, WaypointManager waypoints) {
        try {
            Files.createDirectories(CONFIG_PATH.getParent());
            ConfigData data = new ConfigData();
            data.activeProfile = modules.getActiveProfileName();
            data.useCustomTitleScreen = CrowClientMod.useCustomTitleScreen;
            data.accentColor = CrowClientMod.accentColor;
            data.glassOpacity = CrowClientMod.glassOpacity;
            data.cornerRadius = CrowClientMod.cornerRadius;
            data.ambientFeathers = CrowClientMod.ambientFeathers;
            data.uiSounds = CrowClientMod.uiSounds;
            data.smartHud = CrowClientMod.smartHud;
            data.discordRpc = CrowClientMod.discordRpc;
            data.discordAppId = CrowClientMod.discordAppId;
            data.voiceEnabled = CrowClientMod.voiceEnabled;
            data.skinStyle = CrowClientMod.skinStyle;
            data.lastServerAddress = CrowClientMod.lastServerAddress;
            data.lastServerName = CrowClientMod.lastServerName;
            data.autoReconnect = CrowClientMod.autoReconnect;
            data.reconnectDelaySec = CrowClientMod.reconnectDelaySec;
            data.reconnectMaxAttempts = CrowClientMod.reconnectMaxAttempts;
            for (Module m : modules.getAll()) {
                data.enabled.put(m.getId(), m.isEnabled());
                if (m.isFavorite()) data.favorites.put(m.getId(), true);
                data.hudPositions.put(m.getId(), new int[]{m.getHudX(), m.getHudY()});
                data.hudScales.put(m.getId(), m.getScale());
                data.showBackground.put(m.getId(), m.isShowBackground());
                data.textShadow.put(m.getId(), m.isTextShadow());
                data.textColor.put(m.getId(), m.getTextColor());
                for (var s : m.getSettings()) {
                    String sk = m.getId() + "." + s.getKey();
                    switch (s.getType()) {
                        case BOOLEAN -> data.settingBools.put(sk, s.getBool());
                        case NUMBER -> data.settingNums.put(sk, s.getNumber());
                        case COLOR -> data.settingColors.put(sk, s.getColor());
                    }
                }
            }
            data.profiles.addAll(modules.getProfiles());
            data.waypoints.addAll(waypoints.getAll());
            Files.writeString(CONFIG_PATH, GSON.toJson(data));
        } catch (IOException ignored) {
        }
    }
}
