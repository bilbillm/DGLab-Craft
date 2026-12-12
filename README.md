# DGLab Craft — Minecraft 1.20.1 Forge

<p align="center"><img src="docs/logo.jpg" alt="DGLab Craft" width="200"></p>

[English](README_EN.md) · [GitHub Releases](https://github.com/bilbillm/DGLab-Craft/releases) · [CurseForge](https://www.curseforge.com/minecraft/mc-mods/dglab-craft)

将 Minecraft 的受伤、低血量和环境变化转换为 DG-LAB 反馈。

## 1.2.0-beta.2 · 客户端测试版

适用于 Minecraft Java 版 1.20.1、Forge 47.2.0 和 Java 17。联机时只需在玩家电脑上安装。

1. 退出游戏，把 `DGLabCraft-1.20.1-1.2.0-beta.2.jar` 放进实例的 `mods` 文件夹，移走旧版同名模组。
2. 进入世界后按 `K`，或在 Forge 模组列表中打开 DGLab Craft 的配置页。
3. 在 DG-LAB App 的「SOCKET 控制」中扫描游戏内二维码。配对后，在 App 中确认设备连接和通道上限，返回游戏。

默认通过 [DG-LAB 官方中继](https://github.com/dungeonlab-open/dglab-kit)传递控制消息。手机与电脑都要联网，可以使用不同网络。无需配置本机入站端口。掉线后模组自动重连，若出现新二维码，请重新扫描。

使用 App 3.x 的 SOCKET 控制协议。[iOS 版 4.2.3 更新记录](https://apps.apple.com/us/app/dg-lab-4-0/id6741622647)标明已加入旧协议兼容。不同系统和设备的组合仍需实测。此版本只配对一个 App，不提供原生 V4 多设备控制。

## 反馈与显示

- 配对后再按 `K` 打开设置。未配对时也可从扫码页的高级选项进入「反馈与显示设置」。
- 全局上限是 App 各通道上限的百分比。上限为零或尚未收到上限时，该通道保持静默。伤害倍率为零可关闭对应伤害反馈，心跳阈值为零可关闭心跳。
- 关闭同步后，A 负责伤害，B 负责心跳与环境。HUD 显示提交给连接的强度值，不代表设备已实际执行。
- 远程服务器未同步的伤害类型由客户端根据血量和环境推断，可能归入普通伤害。

## 局域网直连

如需离线使用，在高级选项选择「局域网直连」。手机和电脑需在可互访的同一网络，默认端口 `8877` 被占用时会自动换端口。只有直连模式才需考虑本机防火墙、无线隔离和网卡选择。可在局域网设置中指定 IPv4 或导出当前二维码。

下表列出各分支此前发布的版本。此测试包仅适用于 1.20.1 Forge。

## 版本与加载器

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

## 构建与维护

在当前分支安装 JDK 17 后执行 `./gradlew build`。成品在 `build/libs/`，反馈核心已随模组打包。单独验证核心可运行 `./gradlew -p feedback-core test`。运行 `./gradlew relaySmoke` 会连接官方中继，让两个模拟客户端配对并传递清空与零强度消息。

[架构与验证说明](docs/architecture.md) · [领域术语](CONTEXT.md) · GPL-3.0
