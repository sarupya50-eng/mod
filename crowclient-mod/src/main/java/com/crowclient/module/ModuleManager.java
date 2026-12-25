package com.crowclient.module;

import com.crowclient.module.impl.hud.HudModules;
import com.crowclient.module.impl.mechanic.MechanicModules;
import com.crowclient.module.impl.pvp.PvpModules;
import com.crowclient.module.impl.server.ServerModules;
import com.crowclient.module.impl.utility.UtilityModules;
import com.crowclient.module.impl.visual.VisualModules;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

public class ModuleManager {
    private final Map<String, Module> modules = new LinkedHashMap<>();
    private final List<ModuleProfile> profiles = new ArrayList<>();
    private String activeProfileName = "Main";

    public ModuleManager() {
        registerAll();
        seedDefaultProfiles();
    }

    public void register(String id, String name, String desc, ModuleCategory cat, boolean hud, boolean enabled, int x, int y, ModuleSetting... settings) {
        Module m = new Module(id, name, desc, cat, hud, enabled, x, y);
        for (ModuleSetting s : settings) m.addSetting(s);
        modules.put(id, m);
    }

    private void registerAll() {
        HudModules.register(this);
        PvpModules.register(this);
        VisualModules.register(this);
        ServerModules.register(this);
        MechanicModules.register(this);
        UtilityModules.register(this);
    }

    private void seedDefaultProfiles() {
        ModuleProfile main = new ModuleProfile("Main");
        main.snapshotFrom(this);
        profiles.add(main);

        ModuleProfile pvp = new ModuleProfile("PvP");
        pvp.snapshotFrom(this);
        pvp.enabledStates.put("keystrokes", true);
        pvp.enabledStates.put("combo_counter", true);
        pvp.enabledStates.put("reach_display", true);
        pvp.enabledStates.put("no_hurt_cam", true);
        pvp.enabledStates.put("low_fire", true);
        pvp.enabledStates.put("pearl_cooldown", true);
        pvp.enabledStates.put("armor_status", true);
        profiles.add(pvp);

        ModuleProfile survival = new ModuleProfile("Survival");
        survival.snapshotFrom(this);
        survival.enabledStates.put("coordinates", true);
        survival.enabledStates.put("direction", true);
        survival.enabledStates.put("biome", true);
        survival.enabledStates.put("day_counter", true);
        survival.enabledStates.put("elytra_durability", true);
        survival.enabledStates.put("waypoints", true);
        profiles.add(survival);

        ModuleProfile recording = new ModuleProfile("Recording");
        recording.snapshotFrom(this);
        recording.enabledStates.put("streamer_mode", true);
        recording.enabledStates.put("chat_timestamps", false);
        recording.enabledStates.put("coordinates", false);
        recording.enabledStates.put("server_ip", false);
        profiles.add(recording);
    }

    public List<Module> getAll() {
        return Collections.unmodifiableList(new ArrayList<>(modules.values()));
    }

    public List<Module> getByCategoryAndSearch(ModuleCategory category, String query) {
        String q = query == null ? "" : query.trim().toLowerCase();
        return modules.values().stream()
                .filter(m -> category == ModuleCategory.ALL || m.getCategory() == category)
                .filter(m -> q.isEmpty() || m.getName().toLowerCase().contains(q) || m.getDescription().toLowerCase().contains(q))
                .collect(Collectors.toList());
    }

    public Module get(String id) {
        return modules.get(id);
    }

    public boolean isEnabled(String id) {
        Module m = modules.get(id);
        return m != null && m.isEnabled();
    }

    public List<ModuleProfile> getProfiles() {
        return profiles;
    }

    public String getActiveProfileName() {
        return activeProfileName;
    }

    public void switchProfile(String name) {
        for (ModuleProfile p : profiles) {
            if (p.name.equalsIgnoreCase(name)) {
                p.applyTo(this);
                activeProfileName = p.name;
                return;
            }
        }
    }

    public void saveAsNewProfile(String name) {
        String clean = name == null ? "" : name.trim();
        if (clean.isEmpty()) return;
        ModuleProfile existing = profiles.stream().filter(p -> p.name.equalsIgnoreCase(clean)).findFirst().orElse(null);
        if (existing != null) {
            existing.snapshotFrom(this);
            activeProfileName = existing.name;
            return;
        }
        ModuleProfile created = new ModuleProfile(clean);
        created.snapshotFrom(this);
        profiles.add(created);
        activeProfileName = created.name;
    }
}
