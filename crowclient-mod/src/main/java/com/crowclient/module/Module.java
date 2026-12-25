package com.crowclient.module;

import java.util.ArrayList;
import java.util.List;

public class Module {
    private final String id;
    private final String name;
    private final String description;
    private final ModuleCategory category;
    private final boolean isHud;
    private boolean enabled;
    private int hudX;
    private int hudY;
    private float scale = 1.0f;
    private boolean showBackground = true;
    private boolean textShadow = true;
    private int textColor = 0xFFFFFFFF;
    private boolean favorite = false;
    private final List<ModuleSetting> settings = new ArrayList<>();

    public Module(String id, String name, String description, ModuleCategory category, boolean isHud, boolean defaultEnabled, int hudX, int hudY) {
        this.id = id;
        this.name = name;
        this.description = description;
        this.category = category;
        this.isHud = isHud;
        this.enabled = defaultEnabled;
        this.hudX = hudX;
        this.hudY = hudY;
    }

    public Module addSetting(ModuleSetting setting) {
        this.settings.add(setting);
        return this;
    }

    public String getId() { return id; }
    public String getName() { return name; }
    public String getDescription() { return description; }
    public ModuleCategory getCategory() { return category; }
    public boolean isHud() { return isHud; }
    public boolean isEnabled() { return enabled; }
    public void setEnabled(boolean enabled) { this.enabled = enabled; }
    public void toggle() { this.enabled = !this.enabled; }

    public int getHudX() { return hudX; }
    public int getHudY() { return hudY; }
    public void setHudPosition(int x, int y) {
        this.hudX = Math.max(2, x);
        this.hudY = Math.max(2, y);
    }

    public float getScale() { return scale; }
    public void setScale(float scale) { this.scale = Math.max(0.5f, Math.min(2.0f, scale)); }
    public boolean isShowBackground() { return showBackground; }
    public void setShowBackground(boolean showBackground) { this.showBackground = showBackground; }
    public boolean isTextShadow() { return textShadow; }
    public void setTextShadow(boolean textShadow) { this.textShadow = textShadow; }
    public int getTextColor() { return textColor; }
    public void setTextColor(int textColor) { this.textColor = textColor; }
    public boolean isFavorite() { return favorite; }
    public void setFavorite(boolean favorite) { this.favorite = favorite; }
    public void toggleFavorite() { this.favorite = !this.favorite; }
    public List<ModuleSetting> getSettings() { return settings; }

    public ModuleSetting getSetting(String key) {
        for (ModuleSetting s : settings) {
            if (s.getKey().equals(key)) return s;
        }
        return null;
    }
}
