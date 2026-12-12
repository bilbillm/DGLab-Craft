# DGLab Craft — Minecraft 1.20.1 Forge

<p align="center"><img src="docs/logo.jpg" alt="DGLab Craft" width="200"></p>

[中文](README.md) · [GitHub Releases](https://github.com/bilbillm/DGLab-Craft/releases) · [CurseForge](https://www.curseforge.com/minecraft/mc-mods/dglab-craft)

Haptic feedback for damage, low health and environmental events.

## 1.2.0-beta.2 · Client beta

Minecraft Java Edition 1.20.1, Forge 47.2.0 and Java 17. Multiplayer servers do not need this mod.

1. Close the game. Replace the old mod in your instance’s `mods` directory with `DGLabCraft-1.20.1-1.2.0-beta.2.jar`.
2. Enter a world and press `K`, or open the DGLab Craft configuration page in Forge’s Mods list.
3. Scan the in-game code with SOCKET Control in the DG-LAB app. Confirm the device and channel limits in the app, then return to the game.

The [official DG-LAB relay](https://github.com/dungeonlab-open/dglab-kit) carries control messages over the Internet. The phone and computer may use different networks. No inbound port is required. If a new code appears after reconnection, scan it again.

This build uses the single-app V3 protocol. The [iOS 4.2.3 release notes](https://apps.apple.com/us/app/dg-lab-4-0/id6741622647) document backward compatibility with 3.x SOCKET Control. Hardware and mobile OS combinations still require real-device testing.

## Feedback and connection options

Press `K` after pairing for settings, or open Feedback and display from Advanced before pairing. An unknown or zero limit mutes that channel. A zero event multiplier disables that source. With sync off, damage uses A and heartbeat and environment use B. HUD levels represent commands submitted locally. Remote damage types may be inferred from local state.

For offline use, select LAN in Advanced. Both devices need to reach each other on the local network. If port `8877` is busy, the mod picks another. Manual IPv4 selection and image export are available under LAN settings.

The following table lists earlier public releases. This beta is for Forge 1.20.1 only.

## Versions

| Minecraft | Forge | NeoForge | Fabric |
| --- | --- | --- | --- |
| 1.7.10 | [1.1.4](https://github.com/bilbillm/DGLab-Craft/releases/tag/v1.1.4-1.7.10-Forge) | — | — |
| 1.8.9 | [1.1.4](https://github.com/bilbillm/DGLab-Craft/releases/tag/v1.1.4-1.8.9-Forge) beta | — | — |
| 1.12.2 | [1.1.4](https://github.com/bilbillm/DGLab-Craft/releases/tag/v1.1.4-1.12.2-Forge) | — | — |
| 1.16.5 | [1.1.4](https://github.com/bilbillm/DGLab-Craft/releases/tag/v1.1.4-1.16.5-Forge) | — | [1.1.2](https://github.com/bilbillm/DGLab-Craft/releases) |
| 1.17.1 | [1.1.1](https://github.com/bilbillm/DGLab-Craft/releases) | — | [1.1.4](https://github.com/bilbillm/DGLab-Craft/releases/tag/v1.1.4-1.17.1-Fabric) |
| 1.18.2 | [1.1.4](https://github.com/bilbillm/DGLab-Craft/releases/tag/v1.1.4-1.18.2-Forge) | — | [1.1.4](https://github.com/bilbillm/DGLab-Craft/releases/tag/v1.1.4-1.18.2-Fabric) |
| 1.19.2 | [1.1.1](https://github.com/bilbillm/DGLab-Craft/releases) | — | [1.1.4](https://github.com/bilbillm/DGLab-Craft/releases/tag/v1.1.4-1.19.2-Fabric) |
| 1.20.1 | [1.1.1](https://github.com/bilbillm/DGLab-Craft/releases) | — | [1.1.4](https://github.com/bilbillm/DGLab-Craft/releases/tag/v1.1.4-1.20.1-Fabric) |
| 1.21.1 | [1.1.4](https://github.com/bilbillm/DGLab-Craft/releases/tag/v1.1.4-1.21.1-Forge) | [1.1.1](https://github.com/bilbillm/DGLab-Craft/releases) | [1.1.4](https://github.com/bilbillm/DGLab-Craft/releases/tag/v1.1.4-1.21.1-Fabric) |
| 1.21.4 | — | [1.1.1](https://github.com/bilbillm/DGLab-Craft/releases) | [1.1.4](https://github.com/bilbillm/DGLab-Craft/releases/tag/v1.1.4-1.21.4-Fabric) |
| 1.21.8 | — | — | [1.1.4](https://github.com/bilbillm/DGLab-Craft/releases/tag/v1.1.4-1.21.8-Fabric) |
| 1.21.11 | — | [1.1.4](https://github.com/bilbillm/DGLab-Craft/releases/tag/v1.1.4-1.21.11-NeoForge) | [1.1.4](https://github.com/bilbillm/DGLab-Craft/releases/tag/v1.1.4-1.21.11-Fabric) |
| 26.1 | — | [1.1.2](https://github.com/bilbillm/DGLab-Craft/releases) | [1.1.4](https://github.com/bilbillm/DGLab-Craft/releases/tag/v1.1.4-26.1-Fabric) |
| 26.1.1 | — | [1.1.2](https://github.com/bilbillm/DGLab-Craft/releases) | [1.1.4](https://github.com/bilbillm/DGLab-Craft/releases/tag/v1.1.4-26.1.1-Fabric) |
| 26.1.2 | — | [1.1.2](https://github.com/bilbillm/DGLab-Craft/releases) | [1.1.4](https://github.com/bilbillm/DGLab-Craft/releases/tag/v1.1.4-26.1.2-Fabric) |
| 26.2 | — | [1.1.2](https://github.com/bilbillm/DGLab-Craft/releases) | [1.1.4](https://github.com/bilbillm/DGLab-Craft/releases/tag/v1.1.4-26.2-Fabric) |

## Build

With JDK 17 installed, run `./gradlew build`. The mod in `build/libs/` includes the feedback core. Run `./gradlew -p feedback-core test` to test it independently. The optional `./gradlew relaySmoke` uses two simulated clients on the official relay and sends only clear and zero-strength commands.

[Architecture and validation](docs/architecture.md) · GPL-3.0
