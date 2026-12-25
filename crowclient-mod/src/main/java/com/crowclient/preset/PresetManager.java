package com.crowclient.preset;

import com.crowclient.CrowClientMod;
import com.crowclient.module.ModuleManager;
import com.crowclient.module.ModuleProfile;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

/**
 * Saves, loads, and lists portable JSON HUD presets inside config/crowclient-presets/.
 */
public final class PresetManager {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path PRESET_DIR = FabricLoader.getInstance().getConfigDir().resolve("crowclient-presets");

    private PresetManager() {}

    public static Path getPresetDirectory() {
        return PRESET_DIR;
    }

    public static void exportPreset(String name, ModuleManager modules) {
        if (name == null || name.isBlank() || modules == null) return;
        String safe = sanitize(name);
        ModuleProfile profile = new ModuleProfile(name.trim());
        profile.snapshotFrom(modules);
        try {
            Files.createDirectories(PRESET_DIR);
            Files.writeString(PRESET_DIR.resolve(safe + ".json"), GSON.toJson(profile));
            CrowClientMod.pushToast("Preset Saved", name.trim(), CrowClientMod.getAccentLight());
        } catch (IOException ignored) {
        }
    }

    public static boolean importPreset(String name, ModuleManager modules) {
        if (name == null || name.isBlank() || modules == null) return false;
        Path file = PRESET_DIR.resolve(sanitize(name) + ".json");
        if (!Files.exists(file)) return false;
        try {
            ModuleProfile profile = GSON.fromJson(Files.readString(file), ModuleProfile.class);
            if (profile != null) {
                profile.applyTo(modules);
                CrowClientMod.saveConfig();
                CrowClientMod.pushToast("Preset Loaded", profile.name, CrowClientMod.getAccentLight());
                return true;
            }
        } catch (IOException ignored) {
        }
        return false;
    }

    public static List<String> listSavedPresets() {
        List<String> names = new ArrayList<>();
        if (!Files.exists(PRESET_DIR)) return names;
        try (Stream<Path> files = Files.list(PRESET_DIR)) {
            files.filter(p -> p.getFileName().toString().endsWith(".json"))
                    .forEach(p -> {
                        String fn = p.getFileName().toString();
                        names.add(fn.substring(0, fn.length() - 5));
                    });
        } catch (IOException ignored) {
        }
        return names;
    }

    private static String sanitize(String raw) {
        return raw.trim().replaceAll("[^a-zA-Z0-9_-]", "_");
    }
}
