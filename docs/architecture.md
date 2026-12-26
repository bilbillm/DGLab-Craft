# DGLab Craft 1.2.1 架构与验证

下文以 Minecraft 1.20.1 Forge 为例。其他 28 个组合复用同一份反馈核心源码，并按游戏 API 适配采样、扫码界面和配置。各安装包的源码提交、校验值和测试计数见[发布清单](releases/1.2.1.json)。[术语](../CONTEXT.md) · [原分阶段计划](refactoring-plan-2026-10-24.md)

## 一次伤害经过哪里

```mermaid
flowchart LR
    F[Forge 客户端 END tick] --> G[GameSession]
    F --> D[DamageHandler]
    D --> I[Effect]
    G --> I
    I --> E[FeedbackEngine]
    E --> P[不可变发送计划]
    P --> C[Commands]
    C --> T[DeviceLink]
    T --> R[RelayConnection]
    T --> L[LanConnection]
    T -.配对与上限快照.-> F
    E -.已提交输出.-> H[HUD 与诊断]
```

`ClientFeedback` 只采样本地玩家。`LivingDamageEvent` 提供来源提示，实际掉血由连续血量样本确定。`DamageHandler` 保存当前世界的短期提示，`GameSession` 负责血量基线、6 tick 去抖与环境节奏。`FeedbackSettings` 保留原 TOML 路径，以同一份配置定义设置项、伤害倍率和重置值。

`feedback-core` 使用 `--release 8`，只依赖 JDK。核心持有通道状态，并接收可替换的单调时钟和发送接口。Forge 的 `FeedbackClient` 将计划编码为命令，交给当前连接。独立核心测试使用受控时钟和记录输出的适配器，能重放过期、降限和失败而无需启动游戏。

## 生命周期与线程

| 触发条件 | 模组行为 |
| --- | --- |
| 尚未打开扫码页 | 不启动监听或访问中继 |
| 新配对 | 创建新会话，两个通道上限均为零，等待合法报告 |
| 同步模式切换 | 先停止活动通道，再按新路由接受事件 |
| 降低 App 或全局上限 | 下一客户端 tick 降低或停止对应通道，不续期。提高上限不放大已提交的反馈 |
| 暂停、死亡、退服、换世界或玩家对象变化 | 可发送时尝试静默，清除旧血量和来源提示。再次采样先建立基线 |
| 断线或换路线 | 旧快照立即失效。重新配对不重放旧反馈，需重新获得上限 |
| 发送中断 | 不提交部分成功的反馈。尝试双路停止，失败时只重试停止，直至会话失效或成功 |

网络线程只更新不可变的最新连接快照，客户端线程在每个 tick 取一次。两次采样之间的多条上限报告合并为最新值，不保留事件队列。发送时在同一把连接锁下检查会话和快照再入队。若上限已变化，只有清空或零强度命令可通过。旧会话连停止命令也不能发往新会话。网络锁不进入 Minecraft 或反馈引擎，关闭监听器时先释放锁，再等待网络线程退出。

中继连接使用 [DG-LAB V3](https://github.com/dungeonlab-open/dglab-kit) 单 App 配对。中继断线后按 1、2、4、8、15 秒退避重试，收到配对码后重置。局域网启动时选择地址，仅在监听成功后生成码。端口冲突时由系统分配端口，未绑定连接 10 秒后释放。两个扫码页共用 `PairingTexture`，不从磁盘读取旧码。诊断报告不写入配对标识，中继模式不采集本机地址。

## 反馈语义

- 伤害优先于心跳，心跳优先于环境。独立模式的伤害在 A，心跳与环境在 B。同步模式按各自上限计算。
- 租约按单调时间计算，每 tick 折算 50 毫秒。普通伤害 12 tick，持续伤害 30，心跳 55，维度 55，传送门和细雪 40。客户端线程被阻塞时，清理需等恢复执行。
- 保留每 40 tick 的心跳和维度反馈、每 30 tick 的传送门与细雪反馈。同次环境采样按传送门、细雪、维度择一。脚下细雪沿用原末次请求的 10 倍基值，仅身体接触使用 8 倍基值。
- 新波形先清队列，再按 A、B 加载，每块最多 100 帧，最后提交强度。同来源同波形且租约有效时续播不清队列。资源重载只接受有效的十六进制帧，坏文件回退到内置资源。
- 反馈关闭与重新启用遵从 App 上限。界面显示最近成功提交的绝对强度，不能据此判断蓝牙或硬件执行结果。

## 如何修改和验证

| 变化 | 主要文件 | 验证 |
| --- | --- | --- |
| 新增伤害别名或波形 | `DamageTypes`、`FeedbackSettings`、资源文件 | `DamageTypesTest`、`ModConfigTest`、`WaveformManagerTest` |
| 改优先级、限幅、节奏或续播 | `Effect`、`GameSession`、`FeedbackEngine`、`Commands` | `FeedbackEngineTest`、`RulesTest` |
| 改扫码、重连、端口或绑定 | `DeviceLink` 的两个适配器、`PairingTexture` | `RelayConnectionTest`、`LanConnectionTest`、`PairingCodeTest` |
| Forge 客户端入口或 HUD | 1.19.2 和 1.21.1 的 `DGLabCraft`、1.21.1 的 `DGLabCraftHUD` | `DGLabCraftConstructorTest`、`HudCompatibilityTest`，在新旧 Forge 中检查最终 JAR |
| 迁移到其他加载器 | 接入本地玩家采样、配置、资源和显示，复用固定版本核心 | 先运行独立核心测试，再验证对应游戏版本的构建、配对与退出 |

```powershell
./gradlew.bat -p feedback-core test
./gradlew.bat build
./scripts/release-check.ps1 -Tag v1.2.1 -RequireBuiltJar -SkipGitHubReleaseCheck
```

构建入口 `verifyModJar` 读取重映射后的成品，核查模组版本、核心、适配器和嵌套依赖。发布构建还运行 `scripts/verify-player.py`，用 `javap` 检查所有 Forge 玩家包都保留公开无参入口。JUnit 报告有跳过、错误或失败时，构建校验失败。

Forge 43.3.5 和 52.0.0 按无参签名创建模组实例。1.19.2 和 1.21.1 通过 `ModLoadingContext.get()` 注册一次配置。1.21.1 在客户端检查图层接口是否存在，旧版只订阅 `CustomizeGuiOverlayEvent.Chat`，新版只在 `PRE_SLEEP_STACK` 的 `HOTBAR` 上方注册绘制层。将可选类型留在独立类中，避免旧版 Forge 扫描订阅者时解析不存在的方法参数。

[1.2.1 验证记录](releases/1.2.1-verification.md) 区分了游戏启动、界面显示和无设备协议测试。可选的 `relaySmoke` 会连接公网中继，未用于本次验证。
