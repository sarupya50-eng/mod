package com.crowclient.module.settings;

public class NumberSetting extends Setting<Double> {
    private final double min;
    private final double max;
    private final double step;

    public NumberSetting(String key, String label, double defaultValue, double min, double max, double step) {
        super(key, label, defaultValue);
        this.min = min;
        this.max = max;
        this.step = step;
    }

    @Override
    public void setValue(Double value) {
        if (value == null) return;
        this.value = Math.max(min, Math.min(max, value));
    }

    public void increment() { setValue(getValue() + step); }
    public void decrement() { setValue(getValue() - step); }

    public double getMin() { return min; }
    public double getMax() { return max; }
    public double getStep() { return step; }
}
