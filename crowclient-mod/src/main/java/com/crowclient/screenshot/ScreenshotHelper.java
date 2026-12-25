package com.crowclient.screenshot;

import com.crowclient.CrowClientMod;
import net.minecraft.client.MinecraftClient;

/**
 * Utility helper for copying text/paths from screenshots cleanly to clipboard.
 */
public final class ScreenshotHelper {
    private ScreenshotHelper() {}

    public static void copyToClipboard(MinecraftClient client, String text, String toastLabel) {
        if (client == null || client.keyboard == null || text == null) return;
        try {
            client.keyboard.setClipboard(text);
            CrowClientMod.pushToast("Copied", toastLabel, CrowClientMod.getAccentLight());
        } catch (Throwable ignored) {
        }
    }
}
