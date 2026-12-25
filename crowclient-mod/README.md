# Crow Client Mod v1.1.0 (Fabric 1.21.4)

Readable **Yarn `1.21.4+build.8`** Fabric client mod for **Minecraft `~1.21.4`** (Java 21, Fabric Loom 1.10). Every registered module (**62 total**) has real working client-side code — zero dead/stub toggles and zero server-unfair PvP cheats.

## Requirements
- **Minecraft**: `1.21.4` only (`fabric.mod.json` specifies `"minecraft": "~1.21.4"`)
- **Java**: `21` (Eclipse Temurin / OpenJDK 21)
- **Fabric Loader**: `>=0.16.0` (built against `0.16.10`)
- **Fabric API**: `0.119.2+1.21.4`
- **Mappings**: Yarn `1.21.4+build.8`

## Build Locally
1. Install JDK 21 and Gradle 8.12+ (or generate the wrapper once with `gradle wrapper`).
2. Inside this directory, run:
   ```bash
   ./gradlew build
   ```
   (On Windows: `gradlew.bat build` — or `gradle build` if using system Gradle directly.)
3. Find the compiled mod JAR in `build/libs/crowclient-mod-1.1.0.jar` and drop it into `.minecraft/mods/` alongside Fabric API for 1.21.4.

## Build with GitHub Actions
Push this folder to a GitHub repository and run **Build Crow Client Mod (.jar)** under **Actions**. It builds strictly for **1.21.4** using Java 21 + Gradle 8.12.1 and uploads `crowclient-mod-1.21.4`.

## Highlights
- **62 real modules** (dynamic count in title screen, search placeholder, and settings).
- **Fixed Zoom (`C`)**: single smooth multiplier, eases smoothly both in and out, proportional mouse sensitivity scaling, and scroll-wheel step adjustment (`zoom_scroll`).
- **Kept UI**: Right Shift frosted-glass mod menu (with per-card `BG / NoBG` pills), `H` drag-and-drop HUD editor, custom blurred title screen, Auto Reconnect screen, Account Switcher, Now Playing media HUD, and 2D waypoint horizon tags.
- **21 client mixins** cleanly registered in `crowclient.mixins.json`.
