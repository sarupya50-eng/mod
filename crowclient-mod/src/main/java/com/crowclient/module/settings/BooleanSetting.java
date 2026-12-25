package com.crowclient.module.settings;

public class BooleanSetting extends Setting<Boolean> {
    public BooleanSetting(String key, String label, boolean defaultValue) {
        super(key, label, defaultValue);
    }

    public void toggle() {
        this.value = !Boolean.TRUE.equals(this.value);
    }

    public boolean isEnabled() {
        return Boolean.TRUE.equals(this.value);
    }
}
