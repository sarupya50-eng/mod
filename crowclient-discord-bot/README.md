# Crow Client Discord Bot

Ready-to-run Discord server management bot pre-configured for server ID **`1584625540139323466`**.

## Features
- **`/setup-server`** — Builds clean styled categories, text channels (`『📜』rules`, `『📢』announcements`, `『👋』welcome`, `『🚀』downloads`, `『💬』general`, `『⚔』pvp-clips`, etc.), and voice channels (`「🔊」General VC`, `「⚔」PvP Lobby`, `「🎮」Survival`, `「💤」AFK`). Automatically locks read-only info channels.
- **Welcome Embed + Banner Image** — Sends a dark obsidian + cobalt PNG welcome card with the member's avatar and member count when someone joins.
- **Channel & Moderation Tools** — `/lock`, `/unlock`, `/slowmode`, `/clear`, `/announce`, `/kick`, `/ban`, `/timeout`, `/welcome-test`.
- **Auto-Mod & Auto-Role** — Blocks Discord invite spam from non-staff and optionally assigns the `Member` role on join.

## 3-Step Setup
1. Go to [discord.com/developers/applications](https://discord.com/developers/applications), create an app, open **Bot**:
   - Click **Reset Token** and copy your **Bot Token** (keep it secret!).
   - Turn ON **Server Members Intent** and **Message Content Intent**.
2. Open **OAuth2 → URL Generator**, check **`bot`** + **`applications.commands`**, pick **Administrator**, open the link, and invite the bot to server **`1584625540139323466`**.
3. Copy `.env.example` to `.env`, paste your `DISCORD_TOKEN` and `CLIENT_ID`, then double-click **`start-bot.bat`**.

Once the bot is online, run **`/setup-server`** in your Discord server!
