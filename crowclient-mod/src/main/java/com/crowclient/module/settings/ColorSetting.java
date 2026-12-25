package com.crowclient.module.settings;

public class ColorSetting extends Setting<Integer> {
    public ColorSetting(String key, String label, int defaultArgb) {
        super(key, label, defaultArgb);
    }

    public int getArgb() {
        return value != null ? value : 0xFFFFFFFF;
    }
}
