package com.crowclient.module.settings;

public class TextSetting extends Setting<String> {
    private final int maxLength;

    public TextSetting(String key, String label, String defaultValue, int maxLength) {
        super(key, label, defaultValue);
        this.maxLength = maxLength;
    }

    @Override
    public void setValue(String value) {
        if (value == null) return;
        this.value = value.length() > maxLength ? value.substring(0, maxLength) : value;
    }

    public int getMaxLength() { return maxLength; }
}
