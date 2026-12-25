package com.crowclient.module.settings;

import java.util.Arrays;
import java.util.List;

public class ModeSetting extends Setting<String> {
    private final List<String> modes;

    public ModeSetting(String key, String label, String defaultValue, String... modes) {
        super(key, label, defaultValue);
        this.modes = Arrays.asList(modes);
    }

    public List<String> getModes() { return modes; }

    public void cycleNext() {
        if (modes.isEmpty()) return;
        int idx = modes.indexOf(value);
        this.value = modes.get((idx + 1) % modes.size());
    }
}
