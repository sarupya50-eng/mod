package com.crowclient.module;

import java.util.HashMap;
import java.util.Map;

public class ModuleProfile {
    public String name;
    public Map<String, Boolean> enabledStates = new HashMap<>();
    public Map<String, int[]> hudPositions = new HashMap<>();
    public Map<String, Float> hudScales = new HashMap<>();

    public ModuleProfile() {}

    public ModuleProfile(String name) {
        this.name = name;
    }

    public void snapshotFrom(ModuleManager manager) {
        enabledStates.clear();
        hudPositions.clear();
        hudScales.clear();
        for (Module m : manager.getAll()) {
            enabledStates.put(m.getId(), m.isEnabled());
            hudPositions.put(m.getId(), new int[]{m.getHudX(), m.getHudY()});
            hudScales.put(m.getId(), m.getScale());
        }
    }

    public void applyTo(ModuleManager manager) {
        for (Module m : manager.getAll()) {
            Boolean state = enabledStates.get(m.getId());
            if (state != null) m.setEnabled(state);
            int[] pos = hudPositions.get(m.getId());
            if (pos != null && pos.length == 2) m.setHudPosition(pos[0], pos[1]);
            Float sc = hudScales.get(m.getId());
            if (sc != null) m.setScale(sc);
        }
    }
}
