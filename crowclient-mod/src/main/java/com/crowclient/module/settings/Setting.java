package com.crowclient.module.settings;

/**
 * Base class for typed Crow Client module settings.
 */
public abstract class Setting<T> {
    private final String key;
    private final String label;
    protected T value;
    private final T defaultValue;

    protected Setting(String key, String label, T defaultValue) {
        this.key = key;
        this.label = label;
        this.defaultValue = defaultValue;
        this.value = defaultValue;
    }

    public String getKey() { return key; }
    public String getLabel() { return label; }
    public T getValue() { return value; }
    public T getDefaultValue() { return defaultValue; }

    public void setValue(T value) {
        if (value != null) this.value = value;
    }

    public void reset() {
        this.value = this.defaultValue;
    }
}
