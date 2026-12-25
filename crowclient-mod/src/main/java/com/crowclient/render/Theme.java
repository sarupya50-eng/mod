package com.crowclient.render;

import com.crowclient.CrowClientMod;

/**
 * Centralized Crow Client visual theme tokens (accent presets, glass opacity, radius helpers).
 */
public final class Theme {
    public static final int[] ACCENT_PRESETS = {
            0xFF2E86FF, // Cobalt
            0xFF22C98A, // Emerald
            0xFFA86BFF, // Violet
            0xFFFFB636, // Amber
            0xFFFF5E7E, // Rose
            0xFF2AD4E8  // Cyan
    };
    public static final String[] ACCENT_NAMES = {
            "Cobalt", "Emerald", "Violet", "Amber", "Rose", "Cyan"
    };

    private Theme() {}

    public static int accent() {
        return CrowClientMod.accentColor;
    }

    public static int accentLight() {
        return CrowClientMod.getAccentLight();
    }

    public static int accentAlpha(int alpha) {
        return CrowClientMod.accentWithAlpha(alpha);
    }

    public static int panelBg(int rgbHex) {
        return CrowClientMod.panelBg(rgbHex);
    }

    public static int cornerRadius() {
        return CrowClientMod.cornerRadius;
    }

    public static int activeAccentIndex() {
        for (int i = 0; i < ACCENT_PRESETS.length; i++) {
            if (ACCENT_PRESETS[i] == CrowClientMod.accentColor) return i;
        }
        return 0;
    }
}
