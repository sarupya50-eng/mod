package com.crowclient.module;

public class ModuleSetting {
    public enum Type {
        BOOLEAN, NUMBER, COLOR
    }

    private final String key;
    private final String label;
    private final Type type;
    private boolean boolValue;
    private boolean defaultBool;
    private double numValue;
    private double defaultNum;
    private double min;
    private double max;
    private double step;
    private int colorValue;
    private int defaultColor;

    public static ModuleSetting bool(String key, String label, boolean defaultValue) {
        ModuleSetting s = new ModuleSetting(key, label, Type.BOOLEAN);
        s.boolValue = defaultValue;
        s.defaultBool = defaultValue;
        return s;
    }

    public static ModuleSetting number(String key, String label, double defaultValue, double min, double max, double step) {
        ModuleSetting s = new ModuleSetting(key, label, Type.NUMBER);
        s.numValue = defaultValue;
        s.defaultNum = defaultValue;
        s.min = min;
        s.max = max;
        s.step = step;
        return s;
    }

    public static ModuleSetting color(String key, String label, int argb) {
        ModuleSetting s = new ModuleSetting(key, label, Type.COLOR);
        s.colorValue = argb;
        s.defaultColor = argb;
        return s;
    }

    private ModuleSetting(String key, String label, Type type) {
        this.key = key;
        this.label = label;
        this.type = type;
    }

    public void reset() {
        this.boolValue = defaultBool;
        this.numValue = defaultNum;
        this.colorValue = defaultColor;
    }

    public String getKey() { return key; }
    public String getLabel() { return label; }
    public Type getType() { return type; }
    public boolean getBool() { return boolValue; }
    public void setBool(boolean value) { this.boolValue = value; }
    public double getNumber() { return numValue; }
    public void setNumber(double value) { this.numValue = Math.max(min, Math.min(max, value)); }
    public double getMin() { return min; }
    public double getMax() { return max; }
    public double getStep() { return step; }
    public int getColor() { return colorValue; }
    public void setColor(int argb) { this.colorValue = argb; }
}
