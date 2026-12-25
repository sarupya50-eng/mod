package com.crowclient.module.settings;

public class KeybindSetting extends Setting<Integer> {
    public KeybindSetting(String key, String label, int defaultKeyCode) {
        super(key, label, defaultKeyCode);
    }

    public int getKeyCode() {
        return value != null ? value : -1;
    }
}
