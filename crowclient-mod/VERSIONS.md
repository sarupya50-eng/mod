# Minecraft 1.21 – Latest (1.21.x) Build Matrix

`fabric.mod.json` declares `"minecraft": ">=1.21 <1.22"` so Fabric accepts the mod across the 1.21.x family. For best stability (because Mojang occasionally tweaks Yarn method signatures between minor drops), build a matching JAR per version using the table below:

| Minecraft Version | Yarn Mappings | Fabric API | Loom |
| --- | --- | --- | --- |
| `1.21.5` | `1.21.5+build.1` | `0.119.5+1.21.5` | `1.10-SNAPSHOT` |
| `1.21.4` *(default)* | `1.21.4+build.8` | `0.119.2+1.21.4` | `1.9-SNAPSHOT` |
| `1.21.3` | `1.21.3+build.2` | `0.114.0+1.21.3` | `1.9-SNAPSHOT` |
| `1.21.2` | `1.21.2+build.1` | `0.106.1+1.21.2` | `1.8-SNAPSHOT` |
| `1.21.1` | `1.21.1+build.3` | `0.115.6+1.21.1` | `1.8-SNAPSHOT` |
| `1.21` | `1.21+build.9` | `0.102.0+1.21` | `1.7-SNAPSHOT` |

## One-line minor tweak for 1.21.0 – 1.21.1
In `CrowTitleScreen.java`, replace:
```java
ctx.drawTexture(RenderLayer::getGuiTextured, CROW_ICON, logoX, logoY, 0, 0, logoSize, logoSize, logoSize, logoSize);
```
with:
```java
ctx.drawTexture(CROW_ICON, logoX, logoY, 0, 0, logoSize, logoSize, logoSize, logoSize);
```

## Build with Gradle
```bash
gradle build -Pminecraft_version=1.21.4 -Pyarn_mappings=1.21.4+build.8 -Pfabric_version=0.119.2+1.21.4
```
Output JARs appear in `build/libs/crowclient-mod-1.0.0.jar`.
