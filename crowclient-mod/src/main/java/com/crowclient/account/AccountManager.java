package com.crowclient.account;

import com.crowclient.CrowClientMod;
import com.crowclient.mixin.MinecraftClientAccessor;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.session.Session;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.regex.Pattern;

/**
 * Stores saved local/offline account usernames in config/crowclient-accounts.json
 * and lets players switch Minecraft sessions in-game (no passwords or tokens stored).
 */
public final class AccountManager {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path ACCOUNTS_PATH = FabricLoader.getInstance().getConfigDir().resolve("crowclient-accounts.json");
    private static final Pattern VALID_NAME = Pattern.compile("^[A-Za-z0-9_]{3,16}$");

    private static final List<String> ACCOUNTS = new ArrayList<>();
    private static Session originalSession = null;
    private static boolean loaded = false;

    private static class AccountData {
        List<String> accounts = new ArrayList<>();
    }

    private AccountManager() {}

    public static void load() {
        loaded = true;
        ACCOUNTS.clear();
        if (Files.exists(ACCOUNTS_PATH)) {
            try {
                String json = Files.readString(ACCOUNTS_PATH);
                AccountData data = GSON.fromJson(json, AccountData.class);
                if (data != null && data.accounts != null) {
                    for (String name : data.accounts) {
                        if (name != null && isValidUsername(name) && !containsIgnoreCase(name)) {
                            ACCOUNTS.add(name);
                        }
                    }
                }
            } catch (IOException ignored) {
            }
        }
        captureOriginalSession();
    }

    public static void save() {
        try {
            Files.createDirectories(ACCOUNTS_PATH.getParent());
            AccountData data = new AccountData();
            data.accounts.addAll(ACCOUNTS);
            Files.writeString(ACCOUNTS_PATH, GSON.toJson(data));
        } catch (IOException ignored) {
        }
    }

    public static void captureOriginalSession() {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client != null && client.getSession() != null) {
            if (originalSession == null) {
                originalSession = client.getSession();
            }
            String origName = originalSession.getUsername();
            if (origName != null && isValidUsername(origName) && !containsIgnoreCase(origName)) {
                ACCOUNTS.add(0, origName);
                save();
            }
        }
    }

    public static boolean isValidUsername(String name) {
        return name != null && VALID_NAME.matcher(name.trim()).matches();
    }

    private static boolean containsIgnoreCase(String name) {
        for (String existing : ACCOUNTS) {
            if (existing.equalsIgnoreCase(name)) return true;
        }
        return false;
    }

    public static List<String> getAccounts() {
        if (!loaded) load();
        captureOriginalSession();
        return new ArrayList<>(ACCOUNTS);
    }

    public static String getActiveUsername(MinecraftClient client) {
        if (client != null && client.getSession() != null && client.getSession().getUsername() != null) {
            return client.getSession().getUsername();
        }
        return "Player";
    }

    public static String getOriginalUsername() {
        captureOriginalSession();
        return originalSession != null ? originalSession.getUsername() : "";
    }

    public static boolean isUsingOriginal(MinecraftClient client) {
        captureOriginalSession();
        if (originalSession == null || client == null || client.getSession() == null) return true;
        return originalSession.getUsername().equalsIgnoreCase(client.getSession().getUsername())
                && originalSession.getAccountType() == client.getSession().getAccountType();
    }

    public static boolean addAccount(String rawName) {
        if (!loaded) load();
        if (rawName == null) return false;
        String clean = rawName.trim();
        if (!isValidUsername(clean)) return false;
        if (!containsIgnoreCase(clean)) {
            ACCOUNTS.add(clean);
            save();
        }
        return true;
    }

    public static boolean removeAccount(MinecraftClient client, String username) {
        if (username == null) return false;
        String active = getActiveUsername(client);
        String orig = getOriginalUsername();
        if (username.equalsIgnoreCase(active) || username.equalsIgnoreCase(orig)) {
            return false;
        }
        boolean removed = ACCOUNTS.removeIf(a -> a.equalsIgnoreCase(username));
        if (removed) save();
        return removed;
    }

    public static boolean switchToAccount(MinecraftClient client, String rawName) {
        if (client == null || rawName == null) return false;
        String clean = rawName.trim();
        if (!isValidUsername(clean)) return false;
        captureOriginalSession();
        addAccount(clean);

        // If switching back to the launcher's original account, restore the genuine session
        if (originalSession != null && originalSession.getUsername().equalsIgnoreCase(clean)) {
            ((MinecraftClientAccessor) client).crowclient$setSession(originalSession);
            CrowClientMod.playUiClick(1.1f);
            CrowClientMod.pushToast("Account Switched", clean + " (Launcher)", CrowClientMod.getAccentLight());
            return true;
        }

        UUID offlineUuid = UUID.nameUUIDFromBytes(("OfflinePlayer:" + clean).getBytes(StandardCharsets.UTF_8));
        Session offlineSession = new Session(
                clean,
                offlineUuid,
                "0",
                Optional.empty(),
                Optional.empty(),
                Session.AccountType.LEGACY
        );
        ((MinecraftClientAccessor) client).crowclient$setSession(offlineSession);
        CrowClientMod.playUiClick(1.1f);
        CrowClientMod.pushToast("Account Switched", clean, CrowClientMod.getAccentLight());
        return true;
    }

    public static boolean restoreOriginal(MinecraftClient client) {
        captureOriginalSession();
        if (client == null || originalSession == null) return false;
        ((MinecraftClientAccessor) client).crowclient$setSession(originalSession);
        CrowClientMod.playUiClick(1.06f);
        CrowClientMod.pushToast("Account Restored", originalSession.getUsername(), CrowClientMod.getAccentLight());
        return true;
    }

    /** Deterministic rich avatar color derived from username so every account looks unique offline. */
    public static int getAvatarColor(String username) {
        if (username == null || username.isEmpty()) return 0xFF2E86FF;
        int hash = 7;
        for (int i = 0; i < username.length(); i++) {
            hash = hash * 31 + Character.toLowerCase(username.charAt(i));
        }
        int[] palette = {
                0xFF2E86FF, 0xFF22C98A, 0xFFA86BFF, 0xFFFFB636,
                0xFFFF5E7E, 0xFF2AD4E8, 0xFFFF8838, 0xFF6366F1
        };
        return palette[Math.abs(hash) % palette.length];
    }
}
