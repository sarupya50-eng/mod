package com.crowclient.media;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.concurrent.TimeUnit;

/**
 * Lightweight non-blocking background tracker that reads what is playing on the user's own PC
 * (Spotify, YouTube, YouTube Music, SoundCloud, VLC) without any API keys or external binaries.
 */
public final class MediaTracker {
    public static volatile String track = "";
    public static volatile String artist = "";
    public static volatile String source = "Idle"; // Spotify, YouTube, YT Music, SoundCloud, VLC, Idle
    public static volatile boolean playing = false;

    private static volatile boolean started = false;
    private static volatile long lastPollRequestMs = 0L;

    private MediaTracker() {}

    public static void ensureStarted() {
        lastPollRequestMs = System.currentTimeMillis();
        if (started) return;
        synchronized (MediaTracker.class) {
            if (started) return;
            started = true;
            Thread t = new Thread(MediaTracker::pollLoop, "crowclient-media-tracker");
            t.setDaemon(true);
            t.start();
        }
    }

    private static void pollLoop() {
        String os = System.getProperty("os.name", "").toLowerCase(Locale.ROOT);
        while (true) {
            try {
                // Only poll OS while HUD widget is actively being displayed
                if (System.currentTimeMillis() - lastPollRequestMs < 10000L) {
                    if (os.contains("win")) {
                        pollWindows();
                    } else if (os.contains("mac")) {
                        pollMac();
                    } else {
                        pollLinux();
                    }
                }
            } catch (Throwable ignored) {
                playing = false;
            }
            try {
                Thread.sleep(2500L);
            } catch (InterruptedException e) {
                return;
            }
        }
    }

    private static void pollWindows() throws Exception {
        ProcessBuilder pb = new ProcessBuilder(
                "powershell", "-NoProfile", "-WindowStyle", "Hidden", "-Command",
                "Get-Process Spotify,chrome,msedge,firefox,brave,opera,vlc -ErrorAction SilentlyContinue | " +
                        "Where-Object {$_.MainWindowTitle -ne ''} | ForEach-Object { $_.ProcessName + '|' + $_.MainWindowTitle }"
        );
        pb.redirectErrorStream(true);
        Process proc = pb.start();
        if (!proc.waitFor(1500L, TimeUnit.MILLISECONDS)) {
            proc.destroyForcibly();
            return;
        }
        String foundSource = null, foundTrack = null, foundArtist = null;
        try (BufferedReader br = new BufferedReader(new InputStreamReader(proc.getInputStream(), StandardCharsets.UTF_8))) {
            String line;
            while ((line = br.readLine()) != null) {
                int sep = line.indexOf('|');
                if (sep <= 0) continue;
                String procName = line.substring(0, sep).trim().toLowerCase(Locale.ROOT);
                String title = line.substring(sep + 1).trim();
                if (title.isEmpty()) continue;

                if ("spotify".equals(procName)) {
                    if (!title.equalsIgnoreCase("Spotify") && !title.equalsIgnoreCase("Spotify Free") && !title.equalsIgnoreCase("Spotify Premium")) {
                        int dash = title.indexOf(" - ");
                        foundSource = "Spotify";
                        if (dash > 0) {
                            foundArtist = title.substring(0, dash).trim();
                            foundTrack = title.substring(dash + 3).trim();
                        } else {
                            foundArtist = "Spotify";
                            foundTrack = title;
                        }
                        break;
                    }
                } else if (title.contains("YouTube Music")) {
                    String clean = stripBrowserSuffix(title).replace(" - YouTube Music", "").trim();
                    foundSource = "YT Music";
                    splitArtistTrack(clean);
                    foundArtist = artist;
                    foundTrack = track;
                } else if (title.contains(" - YouTube")) {
                    String clean = stripBrowserSuffix(title).replace(" - YouTube", "").trim();
                    clean = clean.replaceFirst("^\\(\\d+\\)\\s*", "");
                    if (!clean.isEmpty() && !clean.equalsIgnoreCase("YouTube") && foundSource == null) {
                        foundSource = "YouTube";
                        int dash = clean.indexOf(" - ");
                        if (dash > 0) {
                            foundArtist = clean.substring(0, dash).trim();
                            foundTrack = clean.substring(dash + 3).trim();
                        } else {
                            foundArtist = "YouTube";
                            foundTrack = clean;
                        }
                    }
                } else if (title.contains("SoundCloud") && foundSource == null) {
                    String clean = stripBrowserSuffix(title).replace(" - Listen online for free on SoundCloud", "").replace(" - SoundCloud", "").trim();
                    if (!clean.isEmpty()) {
                        foundSource = "SoundCloud";
                        foundArtist = "SoundCloud";
                        foundTrack = clean;
                    }
                } else if ("vlc".equals(procName) && title.contains(" - VLC") && foundSource == null) {
                    foundSource = "VLC";
                    foundArtist = "Local Media";
                    foundTrack = title.replace(" - VLC media player", "").trim();
                }
            }
        }
        if (foundTrack != null && !foundTrack.isEmpty()) {
            source = foundSource;
            track = foundTrack;
            artist = foundArtist != null ? foundArtist : foundSource;
            playing = true;
        } else {
            playing = false;
            source = "Idle";
        }
    }

    private static void pollMac() throws Exception {
        ProcessBuilder pb = new ProcessBuilder(
                "osascript", "-e",
                "if application \"Spotify\" is running then tell application \"Spotify\" to if player state is playing then return \"Spotify|\" & artist of current track & \"|\" & name of current track"
        );
        pb.redirectErrorStream(true);
        Process proc = pb.start();
        if (!proc.waitFor(1200L, TimeUnit.MILLISECONDS)) {
            proc.destroyForcibly();
            return;
        }
        parsePipeLine(proc);
    }

    private static void pollLinux() throws Exception {
        ProcessBuilder pb = new ProcessBuilder("playerctl", "metadata", "--format", "{{playerName}}|{{artist}}|{{title}}");
        pb.redirectErrorStream(true);
        Process proc = pb.start();
        if (!proc.waitFor(1200L, TimeUnit.MILLISECONDS)) {
            proc.destroyForcibly();
            return;
        }
        parsePipeLine(proc);
    }

    private static void parsePipeLine(Process proc) throws Exception {
        try (BufferedReader br = new BufferedReader(new InputStreamReader(proc.getInputStream(), StandardCharsets.UTF_8))) {
            String line = br.readLine();
            if (line == null || line.isBlank()) {
                playing = false;
                source = "Idle";
                return;
            }
            String[] parts = line.split("\\|", 3);
            if (parts.length == 3 && !parts[2].isBlank()) {
                String p = parts[0].trim().toLowerCase(Locale.ROOT);
                source = p.contains("spotify") ? "Spotify"
                        : p.contains("chrom") || p.contains("firefox") || p.contains("youtube") ? "YouTube"
                        : p.contains("vlc") ? "VLC" : "Music";
                artist = parts[1].isBlank() ? source : parts[1].trim();
                track = parts[2].trim();
                playing = true;
            } else {
                playing = false;
                source = "Idle";
            }
        }
    }

    private static String stripBrowserSuffix(String t) {
        return t.replace(" - Google Chrome", "")
                .replace(" - Microsoft\u200B Edge", "")
                .replace(" - Microsoft Edge", "")
                .replace(" — Mozilla Firefox", "")
                .replace(" - Mozilla Firefox", "")
                .replace(" - Brave", "")
                .replace(" - Opera", "")
                .trim();
    }

    private static void splitArtistTrack(String s) {
        int dash = s.indexOf(" - ");
        if (dash > 0) {
            artist = s.substring(0, dash).trim();
            track = s.substring(dash + 3).trim();
        } else {
            artist = "YouTube Music";
            track = s;
        }
    }

    private static final String[][] DEMO_TRACKS = {
            {"Spotify", "Blinding Lights", "The Weeknd"},
            {"YouTube", "Crow Lofi Beats", "Crow Radio"},
            {"SoundCloud", "Midnight Drift", "KXST"},
            {"Apple Music", "Starboy", "Daft Punk"}
    };
    private static volatile int demoIndex = 0;
    private static volatile boolean demoPlaying = true;
    private static volatile long trackStartMs = System.currentTimeMillis();

    public static boolean hasLiveTrack() {
        return playing && !track.isEmpty();
    }

    public static String getDisplayTitle() {
        return hasLiveTrack() ? track : DEMO_TRACKS[demoIndex][1];
    }

    public static String getDisplayArtist() {
        return hasLiveTrack() ? artist : DEMO_TRACKS[demoIndex][2];
    }

    public static String getDisplaySource() {
        return hasLiveTrack() ? source : DEMO_TRACKS[demoIndex][0];
    }

    public static boolean isDisplayPlaying() {
        return hasLiveTrack() ? playing : demoPlaying;
    }

    public static float getDisplayProgress() {
        if (!isDisplayPlaying()) return 0.44f;
        return (float) (((System.currentTimeMillis() - trackStartMs) % 180000L) / 180000.0);
    }

    public static void togglePlayPause() {
        demoPlaying = !demoPlaying;
        if (demoPlaying) trackStartMs = System.currentTimeMillis() - 40000L;
        sendOsMediaKey("playpause");
    }

    public static void nextTrack() {
        demoIndex = (demoIndex + 1) % DEMO_TRACKS.length;
        demoPlaying = true;
        trackStartMs = System.currentTimeMillis();
        sendOsMediaKey("next");
    }

    public static void prevTrack() {
        demoIndex = (demoIndex - 1 + DEMO_TRACKS.length) % DEMO_TRACKS.length;
        demoPlaying = true;
        trackStartMs = System.currentTimeMillis();
        sendOsMediaKey("prev");
    }

    private static void sendOsMediaKey(String cmd) {
        if (!hasLiveTrack()) return;
        Thread t = new Thread(() -> {
            try {
                String os = System.getProperty("os.name", "").toLowerCase(Locale.ROOT);
                if (os.contains("win")) {
                    // Virtual keys: 0xB3 Play/Pause, 0xB0 Next, 0xB1 Prev
                    int vk = "next".equals(cmd) ? 0xB0 : ("prev".equals(cmd) ? 0xB1 : 0xB3);
                    new ProcessBuilder("powershell", "-NoProfile", "-WindowStyle", "Hidden", "-Command",
                            "(New-Object -ComObject WScript.Shell).SendKeys([char]" + vk + ")").start();
                } else if (os.contains("linux")) {
                    String action = "next".equals(cmd) ? "next" : ("prev".equals(cmd) ? "previous" : "play-pause");
                    new ProcessBuilder("playerctl", action).start();
                }
            } catch (Throwable ignored) {}
        }, "crowclient-media-cmd");
        t.setDaemon(true);
        t.start();
    }

    public static int getSourceColor() {
        String s = getDisplaySource();
        return switch (s) {
            case "Spotify" -> 0xFF1DB954;
            case "YouTube", "YT Music", "Apple Music" -> 0xFFFF4D67;
            case "SoundCloud" -> 0xFFFF7A2F;
            default -> 0xFF2E86FF;
        };
    }
}
