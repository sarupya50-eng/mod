package com.crowclient.discord;

import com.crowclient.CrowClientMod;
import com.crowclient.module.Module;
import com.google.gson.JsonObject;
import net.minecraft.client.MinecraftClient;

import java.io.EOFException;
import java.io.IOException;
import java.io.RandomAccessFile;
import java.net.StandardProtocolFamily;
import java.net.UnixDomainSocketAddress;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.channels.SocketChannel;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.UUID;

/**
 * Zero-dependency Discord Rich Presence IPC client for Java 21.
 * Connects directly to the local Discord desktop app pipe/socket:
 * - Windows: \\.\pipe\discord-ipc-0..9
 * - Linux/macOS: $XDG_RUNTIME_DIR / $TMPDIR / /tmp discord-ipc-0..9
 *
 * Requires a Discord Application ID configured in Settings or config/crowclient.json.
 */
public final class DiscordRpc {
    private static final int OP_HANDSHAKE = 0;
    private static final int OP_FRAME = 1;
    private static final int OP_CLOSE = 2;

    private static volatile boolean started = false;
    private static volatile boolean connected = false;
    private static volatile boolean forceUpdate = true;
    private static volatile String status = "Add App ID";
    private static volatile String activeAppId = "";
    private static volatile String lastPayloadSig = "";
    private static volatile boolean running = true;

    private static final boolean IS_WINDOWS =
            System.getProperty("os.name", "").toLowerCase(Locale.ROOT).contains("win");

    private static RandomAccessFile winPipe = null;
    private static SocketChannel unixChannel = null;

    private DiscordRpc() {}

    public static void start() {
        if (started) return;
        synchronized (DiscordRpc.class) {
            if (started) return;
            started = true;
            Runtime.getRuntime().addShutdownHook(new Thread(() -> {
                running = false;
                try {
                    if (connected) sendClearActivity();
                } catch (Throwable ignored) {}
                closeTransport();
            }, "crowclient-discord-shutdown"));
            Thread t = new Thread(DiscordRpc::loop, "crowclient-discord-ipc");
            t.setDaemon(true);
            t.start();
        }
    }

    public static void requestUpdate() {
        forceUpdate = true;
    }

    public static boolean isConnected() {
        return connected && CrowClientMod.discordRpc && hasValidAppId();
    }

    public static String getStatus() {
        if (!CrowClientMod.discordRpc) return "Hidden";
        if (!hasValidAppId()) return "Add App ID";
        return status;
    }

    public static boolean hasValidAppId() {
        String id = sanitizeAppId(CrowClientMod.discordAppId);
        return id.length() >= 15 && id.length() <= 22;
    }

    public static String sanitizeAppId(String raw) {
        if (raw == null) return "";
        StringBuilder sb = new StringBuilder(22);
        for (int i = 0; i < raw.length(); i++) {
            char c = raw.charAt(i);
            if (c >= '0' && c <= '9') sb.append(c);
        }
        return sb.toString();
    }

    private static void loop() {
        long lastConnectAttemptMs = 0L;
        long lastSendMs = 0L;
        while (running) {
            try {
                if (!CrowClientMod.discordRpc) {
                    if (connected) {
                        sendClearActivity();
                        closeTransport();
                    }
                    status = "Hidden";
                    lastPayloadSig = "";
                    sleep(600L);
                    continue;
                }

                String appId = sanitizeAppId(CrowClientMod.discordAppId);
                if (appId.length() < 15 || appId.length() > 22) {
                    if (connected) {
                        sendClearActivity();
                        closeTransport();
                    }
                    status = "Add App ID";
                    lastPayloadSig = "";
                    sleep(1000L);
                    continue;
                }

                // Re-handshake if user changed their Discord Application ID
                if (connected && !appId.equals(activeAppId)) {
                    closeTransport();
                    lastPayloadSig = "";
                }

                long now = System.currentTimeMillis();
                if (!connected) {
                    if (now - lastConnectAttemptMs >= 6000L || forceUpdate) {
                        lastConnectAttemptMs = now;
                        if (connectAndHandshake(appId)) {
                            activeAppId = appId;
                            connected = true;
                            status = "Connected";
                            forceUpdate = true;
                            lastPayloadSig = "";
                        } else {
                            status = "Waiting for Discord";
                        }
                    }
                    sleep(800L);
                    continue;
                }

                // Drain any incoming frames (e.g., CLOSE / ERROR)
                drainIncoming();

                String[] presence = buildPresenceText();
                String sig = presence[0] + "|" + presence[1];
                if (forceUpdate || !sig.equals(lastPayloadSig) || now - lastSendMs >= 15000L) {
                    forceUpdate = false;
                    sendSetActivity(presence[0], presence[1]);
                    lastPayloadSig = sig;
                    lastSendMs = now;
                    status = "Connected";
                }
                sleep(1000L);
            } catch (Throwable ignored) {
                closeTransport();
                status = "Waiting for Discord";
                lastPayloadSig = "";
                sleep(2500L);
            }
        }
    }

    private static String[] buildPresenceText() {
        MinecraftClient client = MinecraftClient.getInstance();
        int enabled = 0;
        if (CrowClientMod.MODULES != null) {
            for (Module m : CrowClientMod.MODULES.getAll()) {
                if (m.isEnabled()) enabled++;
            }
        }
        String ver = (client != null && client.getGameVersion() != null) ? client.getGameVersion() : "1.21.4";
        String details = "Crow Client " + ver;
        String state;
        if (client != null && client.getCurrentServerEntry() != null) {
            String srv = client.getCurrentServerEntry().name;
            if (srv == null || srv.isBlank()) srv = client.getCurrentServerEntry().address;
            state = "Multiplayer · " + srv + " (" + enabled + " ON)";
        } else if (client != null && client.world != null) {
            state = "Singleplayer · " + enabled + " mods ON";
        } else {
            state = "Main Menu · " + enabled + " mods ON";
        }
        if (state.length() > 120) state = state.substring(0, 117) + "...";
        return new String[]{ details, state };
    }

    private static boolean connectAndHandshake(String appId) {
        closeTransport();
        for (int i = 0; i < 10; i++) {
            try {
                if (IS_WINDOWS) {
                    String pipePath = "\\\\.\\pipe\\discord-ipc-" + i;
                    RandomAccessFile raf = new RandomAccessFile(pipePath, "rw");
                    winPipe = raf;
                } else {
                    Path sock = findUnixSocket(i);
                    if (sock == null) continue;
                    SocketChannel ch = SocketChannel.open(StandardProtocolFamily.UNIX);
                    ch.configureBlocking(true);
                    ch.connect(UnixDomainSocketAddress.of(sock));
                    unixChannel = ch;
                }

                JsonObject hs = new JsonObject();
                hs.addProperty("v", 1);
                hs.addProperty("client_id", appId);
                writePacket(OP_HANDSHAKE, hs.toString());

                // Read READY response
                String reply = readPacket();
                if (reply != null && reply.contains("\"READY\"")) {
                    return true;
                }
                closeTransport();
            } catch (Throwable ignored) {
                closeTransport();
            }
        }
        return false;
    }

    private static Path findUnixSocket(int idx) {
        String[] envVars = { "XDG_RUNTIME_DIR", "TMPDIR", "TMP", "TEMP" };
        for (String k : envVars) {
            String dir = System.getenv(k);
            if (dir == null || dir.isBlank()) continue;
            Path p = Path.of(dir, "discord-ipc-" + idx);
            if (Files.exists(p)) return p;
            Path snap = Path.of(dir, "snap.discord", "discord-ipc-" + idx);
            if (Files.exists(snap)) return snap;
            Path flatpak = Path.of(dir, "app", "com.discordapp.Discord", "discord-ipc-" + idx);
            if (Files.exists(flatpak)) return flatpak;
        }
        Path tmp = Path.of("/tmp", "discord-ipc-" + idx);
        return Files.exists(tmp) ? tmp : null;
    }

    private static void sendSetActivity(String details, String state) throws IOException {
        JsonObject activity = new JsonObject();
        activity.addProperty("details", details);
        activity.addProperty("state", state);

        JsonObject timestamps = new JsonObject();
        timestamps.addProperty("start", CrowClientMod.sessionStartMs / 1000L);
        activity.add("timestamps", timestamps);

        activity.addProperty("instance", false);

        JsonObject args = new JsonObject();
        args.addProperty("pid", ProcessHandle.current().pid());
        args.add("activity", activity);

        JsonObject root = new JsonObject();
        root.addProperty("cmd", "SET_ACTIVITY");
        root.add("args", args);
        root.addProperty("nonce", UUID.randomUUID().toString());
        writePacket(OP_FRAME, root.toString());
    }

    private static void sendClearActivity() throws IOException {
        JsonObject args = new JsonObject();
        args.addProperty("pid", ProcessHandle.current().pid());
        args.add("activity", com.google.gson.JsonNull.INSTANCE);

        JsonObject root = new JsonObject();
        root.addProperty("cmd", "SET_ACTIVITY");
        root.add("args", args);
        root.addProperty("nonce", UUID.randomUUID().toString());
        writePacket(OP_FRAME, root.toString());
    }

    private static void writePacket(int opcode, String json) throws IOException {
        byte[] data = json.getBytes(StandardCharsets.UTF_8);
        ByteBuffer buf = ByteBuffer.allocate(8 + data.length).order(ByteOrder.LITTLE_ENDIAN);
        buf.putInt(opcode);
        buf.putInt(data.length);
        buf.put(data);
        buf.flip();

        if (IS_WINDOWS) {
            if (winPipe == null) throw new IOException("Pipe closed");
            winPipe.write(buf.array());
        } else {
            if (unixChannel == null) throw new IOException("Socket closed");
            while (buf.hasRemaining()) {
                unixChannel.write(buf);
            }
        }
    }

    private static String readPacket() throws IOException {
        ByteBuffer header = ByteBuffer.allocate(8).order(ByteOrder.LITTLE_ENDIAN);
        readFully(header);
        header.flip();
        int op = header.getInt();
        int len = header.getInt();
        if (len < 0 || len > 1024 * 1024) throw new IOException("Invalid IPC packet length: " + len);
        if (op == OP_CLOSE) throw new EOFException("Discord closed IPC");

        ByteBuffer body = ByteBuffer.allocate(len);
        readFully(body);
        return new String(body.array(), StandardCharsets.UTF_8);
    }

    private static void readFully(ByteBuffer target) throws IOException {
        if (IS_WINDOWS) {
            if (winPipe == null) throw new IOException("Pipe closed");
            byte[] arr = new byte[target.remaining()];
            winPipe.readFully(arr);
            target.put(arr);
        } else {
            if (unixChannel == null) throw new IOException("Socket closed");
            while (target.hasRemaining()) {
                int r = unixChannel.read(target);
                if (r < 0) throw new EOFException("Socket EOF");
            }
        }
    }

    private static void drainIncoming() throws IOException {
        if (IS_WINDOWS && winPipe != null) {
            if (winPipe.length() > 0L) {
                readPacket();
            }
        }
    }

    private static void closeTransport() {
        connected = false;
        if (winPipe != null) {
            try { winPipe.close(); } catch (Throwable ignored) {}
            winPipe = null;
        }
        if (unixChannel != null) {
            try { unixChannel.close(); } catch (Throwable ignored) {}
            unixChannel = null;
        }
    }

    private static void sleep(long ms) {
        try { Thread.sleep(ms); } catch (InterruptedException ignored) {}
    }
}
