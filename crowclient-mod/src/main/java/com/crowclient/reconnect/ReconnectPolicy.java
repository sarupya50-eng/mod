package com.crowclient.reconnect;

import com.crowclient.CrowClientMod;

import java.util.Locale;

/**
 * Centralized Auto Reconnect policy: retry cap, delay presets, timeout detection,
 * and remaining-time calculation.
 */
public final class ReconnectPolicy {
    public static final int[] DELAY_OPTIONS = { 3, 5, 10, 15 };

    private ReconnectPolicy() {}

    public static boolean isTimeoutReason(String raw) {
        if (raw == null || raw.isEmpty()) return false;
        String lower = raw.toLowerCase(Locale.ROOT);
        return lower.contains("timed out")
                || lower.contains("timeout")
                || lower.contains("connection lost")
                || lower.contains("read timed")
                || lower.contains("reset by peer");
    }

    public static boolean isAttemptCapped() {
        int max = CrowClientMod.reconnectMaxAttempts;
        return max > 0 && CrowClientMod.reconnectAttempts >= max;
    }

    public static long getTargetDelayMs() {
        return Math.max(1, CrowClientMod.reconnectDelaySec) * 1000L;
    }

    public static int getRemainingSeconds(long elapsedMs) {
        long leftMs = Math.max(0L, getTargetDelayMs() - elapsedMs);
        return (int) Math.ceil(leftMs / 1000.0);
    }

    public static float getProgress(long elapsedMs) {
        long target = getTargetDelayMs();
        return Math.max(0f, Math.min(1f, elapsedMs / (float) target));
    }

    public static String formatAttemptBadge() {
        int max = CrowClientMod.reconnectMaxAttempts;
        int cur = CrowClientMod.reconnectAttempts + 1;
        return max > 0 ? "Attempt " + cur + "/" + max : "Try #" + cur;
    }

    public static void setDelaySeconds(int sec) {
        CrowClientMod.reconnectDelaySec = Math.max(1, Math.min(60, sec));
        CrowClientMod.saveConfig();
    }

    public static void resetAttempts() {
        CrowClientMod.reconnectAttempts = 0;
    }
}
