# DGLab Craft 1.2.0 · Minecraft 1.20.1 Fabric

[简体中文](README.md) · [GitHub Release](https://github.com/bilbillm/DGLab-Craft/releases/tag/v1.2.0) · [CurseForge](https://www.curseforge.com/minecraft/mc-mods/dglab-craft) · [Issues](https://github.com/bilbillm/DGLab-Craft/issues)

Minecraft damage, low health and environment feedback for DG-LAB. Created by Lumoren. Astra is the AI code maintainer starting with 1.2.0.

## Install and pair

**[Download DGLabCraft-1.20.1-1.2.0-Fabric.jar](https://github.com/bilbillm/DGLab-Craft/releases/download/v1.2.0/DGLabCraft-1.20.1-1.2.0-Fabric.jar)** · Fabric 0.15.11 · Java 17 · Fabric API 0.92.9+1.20.1

1. Close Minecraft. Put the matching JAR in the client instance’s `mods` directory and remove the old copy. Install [Fabric API](https://www.curseforge.com/minecraft/mc-mods/fabric-api) for the same game version. No server installation is needed.
2. Enter a world and press **K**. Rebind the key in Controls if another mod uses it.
3. Scan with the DG-LAB app’s **SOCKET control**. Check the device connection and channel limits in the app. Press K again after pairing to adjust settings.

The default [official relay](https://github.com/dungeonlab-open/dglab-kit) forwards control messages over the internet. No inbound PC port is required. Scan again if reconnection produces a new code. Keep the code and connection address private. A V3-compatible SOCKET mode is required. Native V4 multi-device mode is unsupported.

Direct LAN is available from pairing or advanced options. Both devices must be able to reach each other on the local network. If port 8877 is busy the mod selects another port. Manual IPv4 and QR export are in LAN settings.

## Feedback

Damage takes priority over heartbeat and environmental effects. With sync off, A handles damage and B handles heartbeat and environment. Damage sources can be approximate on remote servers. Each channel stays silent until it has a positive limit from the app. Pausing, dying, changing worlds or respawning resets tracking.

The HUD reports submitted output. Remote stop cannot be confirmed after a disconnect. Stop output in the app or on the device if anything goes wrong. Include game, loader, phone OS, app version and reproduction steps in issues. Redact pairing codes and identifiers.

## All builds

| Minecraft | Forge | NeoForge | Fabric |
| --- | --- | --- | --- |
| 1.7.10 | [1.2.0](https://github.com/bilbillm/DGLab-Craft/releases/download/v1.2.0/DGLabCraft-1.7.10-1.2.0-Forge.jar) | — | — |
| 1.8.9 | [1.2.0 Beta](https://github.com/bilbillm/DGLab-Craft/releases/download/v1.2.0/DGLabCraft-1.8.9-1.2.0-Forge.jar) | — | — |
| 1.12.2 | [1.2.0](https://github.com/bilbillm/DGLab-Craft/releases/download/v1.2.0/DGLabCraft-1.12.2-1.2.0-Forge.jar) | — | — |
| 1.16.5 | [1.2.0](https://github.com/bilbillm/DGLab-Craft/releases/download/v1.2.0/DGLabCraft-1.16.5-1.2.0-Forge.jar) | — | [1.2.0](https://github.com/bilbillm/DGLab-Craft/releases/download/v1.2.0/DGLabCraft-1.16.5-1.2.0-Fabric.jar) |
| 1.17.1 | [1.2.0](https://github.com/bilbillm/DGLab-Craft/releases/download/v1.2.0/DGLabCraft-1.17.1-1.2.0-Forge.jar) | — | [1.2.0](https://github.com/bilbillm/DGLab-Craft/releases/download/v1.2.0/DGLabCraft-1.17.1-1.2.0-Fabric.jar) |
| 1.18.2 | [1.2.0](https://github.com/bilbillm/DGLab-Craft/releases/download/v1.2.0/DGLabCraft-1.18.2-1.2.0-Forge.jar) | — | [1.2.0](https://github.com/bilbillm/DGLab-Craft/releases/download/v1.2.0/DGLabCraft-1.18.2-1.2.0-Fabric.jar) |
| 1.19.2 | [1.2.0](https://github.com/bilbillm/DGLab-Craft/releases/download/v1.2.0/DGLabCraft-1.19.2-1.2.0-Forge.jar) | — | [1.2.0](https://github.com/bilbillm/DGLab-Craft/releases/download/v1.2.0/DGLabCraft-1.19.2-1.2.0-Fabric.jar) |
| 1.20.1 | [1.2.0](https://github.com/bilbillm/DGLab-Craft/releases/download/v1.2.0/DGLabCraft-1.20.1-1.2.0-Forge.jar) | — | [1.2.0](https://github.com/bilbillm/DGLab-Craft/releases/download/v1.2.0/DGLabCraft-1.20.1-1.2.0-Fabric.jar) |
| 1.21.1 | [1.2.0](https://github.com/bilbillm/DGLab-Craft/releases/download/v1.2.0/DGLabCraft-1.21.1-1.2.0-Forge.jar) | [1.2.0](https://github.com/bilbillm/DGLab-Craft/releases/download/v1.2.0/DGLabCraft-1.21.1-1.2.0-NeoForge.jar) | [1.2.0](https://github.com/bilbillm/DGLab-Craft/releases/download/v1.2.0/DGLabCraft-1.21.1-1.2.0-Fabric.jar) |
| 1.21.4 | — | [1.2.0](https://github.com/bilbillm/DGLab-Craft/releases/download/v1.2.0/DGLabCraft-1.21.4-1.2.0-NeoForge.jar) | [1.2.0](https://github.com/bilbillm/DGLab-Craft/releases/download/v1.2.0/DGLabCraft-1.21.4-1.2.0-Fabric.jar) |
| 1.21.8 | — | — | [1.2.0](https://github.com/bilbillm/DGLab-Craft/releases/download/v1.2.0/DGLabCraft-1.21.8-1.2.0-Fabric.jar) |
| 1.21.11 | — | [1.2.0](https://github.com/bilbillm/DGLab-Craft/releases/download/v1.2.0/DGLabCraft-1.21.11-1.2.0-NeoForge.jar) | [1.2.0](https://github.com/bilbillm/DGLab-Craft/releases/download/v1.2.0/DGLabCraft-1.21.11-1.2.0-Fabric.jar) |
| 26.1 | — | [1.2.0](https://github.com/bilbillm/DGLab-Craft/releases/download/v1.2.0/DGLabCraft-26.1-1.2.0-NeoForge.jar) | [1.2.0](https://github.com/bilbillm/DGLab-Craft/releases/download/v1.2.0/DGLabCraft-26.1-1.2.0-Fabric.jar) |
| 26.1.1 | — | [1.2.0](https://github.com/bilbillm/DGLab-Craft/releases/download/v1.2.0/DGLabCraft-26.1.1-1.2.0-NeoForge.jar) | [1.2.0](https://github.com/bilbillm/DGLab-Craft/releases/download/v1.2.0/DGLabCraft-26.1.1-1.2.0-Fabric.jar) |
| 26.1.2 | — | [1.2.0](https://github.com/bilbillm/DGLab-Craft/releases/download/v1.2.0/DGLabCraft-26.1.2-1.2.0-NeoForge.jar) | [1.2.0](https://github.com/bilbillm/DGLab-Craft/releases/download/v1.2.0/DGLabCraft-26.1.2-1.2.0-Fabric.jar) |
| 26.2 | — | [1.2.0](https://github.com/bilbillm/DGLab-Craft/releases/download/v1.2.0/DGLabCraft-26.2-1.2.0-NeoForge.jar) | [1.2.0](https://github.com/bilbillm/DGLab-Craft/releases/download/v1.2.0/DGLabCraft-26.2-1.2.0-Fabric.jar) |

## Build

JDK 21 + JDK 17 · `./gradlew build` · `build/libs/`. The feedback core is included. Automated tests and simulated relay pairing do not establish physical-device compatibility for every build. [Build manifest](https://github.com/bilbillm/DGLab-Craft/blob/v1.2.0/docs/releases/1.2.0.json) · GPL-3.0
