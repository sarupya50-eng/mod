package com.crowclient.audio;

import com.crowclient.CrowClientMod;

import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Lightweight, non-blocking futuristic OS voice announcer (no extra JARs or API keys).
 * Uses Windows System.Speech, macOS say, or Linux spd-say/espeak-ng on a single daemon thread.
 */
public final class CrowVoice {
    private static final String OS = System.getProperty("os.name", "").toLowerCase(Locale.ROOT);
    private static final ExecutorService EXEC = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "crowclient-voice");
        t.setDaemon(true);
        return t;
    });

    private static volatile long lastSpeakMs = 0L;

    private CrowVoice() {}

    public static void speak(String rawText) {
        speak(rawText, false);
    }

    public static void speak(String rawText, boolean force) {
        if (!force && !CrowClientMod.voiceEnabled) return;
        String safe = sanitize(rawText);
        if (safe.isEmpty()) return;

        long now = System.currentTimeMillis();
        if (!force && now - lastSpeakMs < 650L) return;
        lastSpeakMs = now;

        EXEC.submit(() -> {
            try {
                ProcessBuilder pb;
                if (OS.contains("win")) {
                    String cmd = "Add-Type -AssemblyName System.Speech; "
                            + "$s = New-Object System.Speech.Synthesis.SpeechSynthesizer; "
                            + "$s.Rate = 1; $s.Volume = 85; "
                            + "$s.Speak('" + safe + "');";
                    pb = new ProcessBuilder("powershell", "-NoProfile", "-WindowStyle", "Hidden", "-Command", cmd);
                } else if (OS.contains("mac")) {
                    pb = new ProcessBuilder("say", "-r", "195", safe);
                } else {
                    pb = new ProcessBuilder("spd-say", safe);
                }
                pb.redirectErrorStream(true);
                Process p = pb.start();
                p.waitFor();
            } catch (Throwable ignored) {
                // Fallback on Linux if spd-say is unavailable
                if (!OS.contains("win") && !OS.contains("mac")) {
                    try {
                        new ProcessBuilder("espeak-ng", safe).redirectErrorStream(true).start();
                    } catch (Throwable ignored2) {}
                }
            }
        });
    }

    /** Strictly allows letters, digits, spaces, and basic punctuation so no shell escaping issues can ever occur. */
    private static String sanitize(String raw) {
        if (raw == null) return "";
        StringBuilder sb = new StringBuilder(Math.min(120, raw.length()));
        for (int i = 0; i < raw.length() && sb.length() < 120; i++) {
            char c = raw.charAt(i);
            if ((c >= 'a' && c <= 'z') || (c >= 'A' && c <= 'Z') || (c >= '0' && c <= '9')
                    || c == ' ' || c == '.' || c == ',' || c == '-' || c == '!') {
                sb.append(c);
            }
        }
        return sb.toString().trim();
    }
}
