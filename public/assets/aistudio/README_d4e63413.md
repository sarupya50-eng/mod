# Crow Client

Requirements: Node.js 18+ and Java 21 (Minecraft 1.20.5+) or Java 17 (older versions).

## Run it
Double-click `start.bat` (or run `npm install` then `npm start`).

## Make an .exe (Windows)
1. Install Node.js from nodejs.org.
2. Double-click `build-exe.bat` (or run `npm install` then `npm run dist`).
3. Your files appear in the `dist` folder:
   - `Crow Client Setup 1.0.0.exe` = installer
   - `Crow Client 1.0.0.exe` = portable, no install needed
Windows may show a SmartScreen warning because the app is not code-signed. Click More info > Run anyway.
Edit `servers.js` BEFORE building, because it is packed inside the exe.

## Promote servers
Open `servers.js`, change the names, IPs and descriptions, save. Put icons/banners in `assets/servers/`.

## Data
Profiles, mods and game files are in your app data folder under `crow-client/crow`. Settings > Open folder opens it.

## Backgrounds
Pages use the videos/images in `assets/bg`.
- 3D skin: your skin is a real 3D model on Play (waves, follows the mouse, click to wave) and Looks (drag to rotate). Needs WebGL; falls back to the flat skin if unavailable.
- Play page: launch progress card with live status, Minecraft-running timer, crash message with details, playtime tracking, greeting, quick settings button.
