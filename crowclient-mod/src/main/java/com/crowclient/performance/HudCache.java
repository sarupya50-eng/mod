package com.crowclient.performance;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/**
 * Lightweight throttled string/metric cache so HUD overlays never spam allocations every frame.
 */
public final class HudCache {
    private static final DateTimeFormatter FMT_12 = DateTimeFormatter.ofPattern("hh:mm a", Locale.US);
    private static final DateTimeFormatter FMT_24 = DateTimeFormatter.ofPattern("HH:mm", Locale.US);

    private static long lastClockMs = 0L;
    private static String clock12 = "";
    private static String clock24 = "";

    private static long lastMemMs = 0L;
    private static long memUsedMb = 0L;
    private static long memMaxMb = 1024L;
    private static float memFrac = 0f;
    private static int memPct = 0;

    private HudCache() {}

    public static String getClock(boolean format24h) {
        long now = System.currentTimeMillis();
        if (now - lastClockMs > 500L || clock12.isEmpty()) {
            LocalTime t = LocalTime.now();
            clock12 = t.format(FMT_12);
            clock24 = t.format(FMT_24);
            lastClockMs = now;
        }
        return format24h ? clock24 : clock12;
    }

    public static void refreshMemoryIfNeeded() {
        long now = System.currentTimeMillis();
        if (now - lastMemMs < 250L && memMaxMb > 0L) return;
        Runtime rt = Runtime.getRuntime();
        memUsedMb = (rt.totalMemory() - rt.freeMemory()) / (1024L * 1024L);
        memMaxMb = Math.max(1L, rt.maxMemory() / (1024L * 1024L));
        memFrac = Math.min(1f, memUsedMb / (float) memMaxMb);
        memPct = Math.round(memFrac * 100f);
        lastMemMs = now;
    }

    public static long getMemUsedMb() { refreshMemoryIfNeeded(); return memUsedMb; }
    public static long getMemMaxMb() { refreshMemoryIfNeeded(); return memMaxMb; }
    public static float getMemFrac() { refreshMemoryIfNeeded(); return memFrac; }
    public static int getMemPct() { refreshMemoryIfNeeded(); return memPct; }
}
