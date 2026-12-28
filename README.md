# DGLab Craft 1.2.1 · Minecraft 26.3 Fabric

[English](README_EN.md) · [GitHub Release](https://github.com/bilbillm/DGLab-Craft/releases/tag/v1.2.1) · [CurseForge](https://www.curseforge.com/minecraft/mc-mods/dglab-craft) · [Issues](https://github.com/bilbillm/DGLab-Craft/issues)

把受伤、低血量和环境变化转换成 DG-LAB 反馈。原作者为大肥鱼（Lumoren），从 1.2.0 起由 Astra 担任 AI 代码维护者。[查看 1.2.1 更新说明](https://github.com/bilbillm/DGLab-Craft/blob/v1.2.1/docs/releases/1.2.1.md)

## 26.3 特别鸣谢

感谢 [@xiaojiang233](https://github.com/xiaojiang233) 为 Minecraft 26.3 提交了 [Fabric 适配](https://github.com/bilbillm/DGLab-Craft/pull/26)和 [NeoForge 适配](https://github.com/bilbillm/DGLab-Craft/pull/27)。两份贡献为这次跨版本更新打下了基础。

## 安装与扫码

**26.3 源码分支**　Fabric Loader 0.19.5 · Fabric API 0.166.0+26.3 · Java 25

26.3 尚未发布玩家包。使用 JDK 25 运行 `./gradlew build`，生成 `build/libs/DGLabCraft-26.3-1.2.1-Fabric.jar`。

1. 关闭游戏，把本地构建的 JAR 放入对应客户端实例的 `mods` 目录，移走旧版。无需安装到服务器。 同时安装与游戏版本对应的 [Fabric API](https://www.curseforge.com/minecraft/mc-mods/fabric-api)。
2. 进入世界，按 **K**。若按键冲突，在游戏的控制设置中重新绑定 DGLab Craft。
3. 打开 DG-LAB App 的 **SOCKET 控制**扫码。显示已配对后，在 App 中确认设备连接和 A/B 通道上限，再回到游戏。再次按 K 可进入设置。

默认通过 [DG-LAB 官方中继](https://github.com/dungeonlab-open/dglab-kit)转发控制消息。手机和电脑均需联网，可以使用不同网络，无需开放电脑的入站端口。中继掉线后自动重试，看到新码请重新扫描。不要分享二维码或连接地址。

需要 V3 SOCKET 兼容入口。暂不支持原生 V4 多设备控制。若希望使用局域网直连，在扫码页或高级选项切换，两端须在同一可互访网络。默认端口 8877 被占用时会自动选择其他端口。局域网设置支持手动 IPv4 和导出当前二维码。

## 反馈与限制

- 受伤优先于心跳，心跳优先于环境。关闭同步后 A 负责伤害，B 负责心跳和环境。游戏未同步伤害来源时，客户端只能根据环境和血量推断。
- 全局上限按 App 各通道上限的百分比计算。未收到上限或上限为零时，对应通道保持静默。暂停、死亡、重生、切换世界会重建记录。
- HUD 反映模组已提交的输出。断线后无法确认远端是否已经停止，异常时请在 App 或设备端停止输出。
- 反馈问题时，请附 MC 版本、加载器、手机系统、App 版本和复现步骤，遮住二维码及设备信息。

## 已发布的 1.2.1 版本

| Minecraft | Forge | NeoForge | Fabric |
| --- | --- | --- | --- |
| 1.7.10 | [1.2.1](https://github.com/bilbillm/DGLab-Craft/releases/download/v1.2.1/DGLabCraft-1.7.10-1.2.1-Forge.jar) | — | — |
| 1.8.9 | [1.2.1 Beta](https://github.com/bilbillm/DGLab-Craft/releases/download/v1.2.1/DGLabCraft-1.8.9-1.2.1-Forge.jar) | — | — |
| 1.12.2 | [1.2.1](https://github.com/bilbillm/DGLab-Craft/releases/download/v1.2.1/DGLabCraft-1.12.2-1.2.1-Forge.jar) | — | — |
| 1.16.5 | [1.2.1](https://github.com/bilbillm/DGLab-Craft/releases/download/v1.2.1/DGLabCraft-1.16.5-1.2.1-Forge.jar) | — | [1.2.1](https://github.com/bilbillm/DGLab-Craft/releases/download/v1.2.1/DGLabCraft-1.16.5-1.2.1-Fabric.jar) |
| 1.17.1 | [1.2.1](https://github.com/bilbillm/DGLab-Craft/releases/download/v1.2.1/DGLabCraft-1.17.1-1.2.1-Forge.jar) | — | [1.2.1](https://github.com/bilbillm/DGLab-Craft/releases/download/v1.2.1/DGLabCraft-1.17.1-1.2.1-Fabric.jar) |
| 1.18.2 | [1.2.1](https://github.com/bilbillm/DGLab-Craft/releases/download/v1.2.1/DGLabCraft-1.18.2-1.2.1-Forge.jar) | — | [1.2.1](https://github.com/bilbillm/DGLab-Craft/releases/download/v1.2.1/DGLabCraft-1.18.2-1.2.1-Fabric.jar) |
| 1.19.2 | [1.2.1](https://github.com/bilbillm/DGLab-Craft/releases/download/v1.2.1/DGLabCraft-1.19.2-1.2.1-Forge.jar) | — | [1.2.1](https://github.com/bilbillm/DGLab-Craft/releases/download/v1.2.1/DGLabCraft-1.19.2-1.2.1-Fabric.jar) |
| 1.20.1 | [1.2.1](https://github.com/bilbillm/DGLab-Craft/releases/download/v1.2.1/DGLabCraft-1.20.1-1.2.1-Forge.jar) | — | [1.2.1](https://github.com/bilbillm/DGLab-Craft/releases/download/v1.2.1/DGLabCraft-1.20.1-1.2.1-Fabric.jar) |
| 1.21.1 | [1.2.1](https://github.com/bilbillm/DGLab-Craft/releases/download/v1.2.1/DGLabCraft-1.21.1-1.2.1-Forge.jar) | [1.2.1](https://github.com/bilbillm/DGLab-Craft/releases/download/v1.2.1/DGLabCraft-1.21.1-1.2.1-NeoForge.jar) | [1.2.1](https://github.com/bilbillm/DGLab-Craft/releases/download/v1.2.1/DGLabCraft-1.21.1-1.2.1-Fabric.jar) |
| 1.21.4 | — | [1.2.1](https://github.com/bilbillm/DGLab-Craft/releases/download/v1.2.1/DGLabCraft-1.21.4-1.2.1-NeoForge.jar) | [1.2.1](https://github.com/bilbillm/DGLab-Craft/releases/download/v1.2.1/DGLabCraft-1.21.4-1.2.1-Fabric.jar) |
| 1.21.8 | — | — | [1.2.1](https://github.com/bilbillm/DGLab-Craft/releases/download/v1.2.1/DGLabCraft-1.21.8-1.2.1-Fabric.jar) |
| 1.21.11 | — | [1.2.1](https://github.com/bilbillm/DGLab-Craft/releases/download/v1.2.1/DGLabCraft-1.21.11-1.2.1-NeoForge.jar) | [1.2.1](https://github.com/bilbillm/DGLab-Craft/releases/download/v1.2.1/DGLabCraft-1.21.11-1.2.1-Fabric.jar) |
| 26.1 | — | [1.2.1](https://github.com/bilbillm/DGLab-Craft/releases/download/v1.2.1/DGLabCraft-26.1-1.2.1-NeoForge.jar) | [1.2.1](https://github.com/bilbillm/DGLab-Craft/releases/download/v1.2.1/DGLabCraft-26.1-1.2.1-Fabric.jar) |
| 26.1.1 | — | [1.2.1](https://github.com/bilbillm/DGLab-Craft/releases/download/v1.2.1/DGLabCraft-26.1.1-1.2.1-NeoForge.jar) | [1.2.1](https://github.com/bilbillm/DGLab-Craft/releases/download/v1.2.1/DGLabCraft-26.1.1-1.2.1-Fabric.jar) |
| 26.1.2 | — | [1.2.1](https://github.com/bilbillm/DGLab-Craft/releases/download/v1.2.1/DGLabCraft-26.1.2-1.2.1-NeoForge.jar) | [1.2.1](https://github.com/bilbillm/DGLab-Craft/releases/download/v1.2.1/DGLabCraft-26.1.2-1.2.1-Fabric.jar) |
| 26.2 | — | [1.2.1](https://github.com/bilbillm/DGLab-Craft/releases/download/v1.2.1/DGLabCraft-26.2-1.2.1-NeoForge.jar) | [1.2.1](https://github.com/bilbillm/DGLab-Craft/releases/download/v1.2.1/DGLabCraft-26.2-1.2.1-Fabric.jar) |

## 构建与验证

JDK 25 · `./gradlew build` · `build/libs/`。反馈核心已包含在模组内。自动测试与模拟客户端中继验证不覆盖所有实体设备组合。[架构说明](https://github.com/bilbillm/DGLab-Craft/blob/v1.2.1/docs/architecture.md) · [发布清单](https://github.com/bilbillm/DGLab-Craft/blob/v1.2.1/docs/releases/1.2.1.json) · GPL-3.0
