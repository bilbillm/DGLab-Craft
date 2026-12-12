# AGENTS.md — DGLab Craft

Client-only Minecraft 1.20.1 Forge mod. Java 17 for Minecraft and Forge. The standalone feedback-core module targets Java 8.

## Build and verify

- ./gradlew build runs both test suites and verifies the remapped player JAR in build/libs.
- ./gradlew -p feedback-core test runs without Forge or Minecraft.
- ./gradlew relaySmoke is an opt-in network test with two simulated clients. Never pair it with a physical device.
- ./gradlew runClient launches an interactive development client.
- Read CONTEXT.md and docs/architecture.md for the domain and acceptance criteria.
- Preserve existing TOML paths, all six translations and the existing branch-specific release matrix. Never log pairing codes, raw frames or device identifiers.

## Ownership

- ClientModEvents registers key bindings, resource reload and the Forge config page. ClientFeedback is the client tick, logout and shutdown entry. No device operations on a dedicated server.
- DamageHandler observes Minecraft state. GameSession owns player identity, health baseline and periodic triggers. FeedbackSettings indexes the existing Forge config.
- FeedbackEngine owns arbitration, limits, lease expiry and accepted output. Commands encodes a complete plan. Keep feedback-core free of game, GUI, network and loader dependencies.
- FeedbackClient joins the client thread to DeviceLink. RelayConnection and LanConnection own their respective sockets and timers. Never mutate engine or Minecraft state from transport callbacks.
- The HUD and diagnostic pages consume immutable views. PairingTexture renders the current token. PNG generation is explicit export only.
- Default pairing starts on opening the connection page. The official relay uses V3. LAN is opt-in, and its QR must use the actual bound port.
- The distributable embeds the core classes, Java-WebSocket and ZXing. Do not distribute the standalone core as a mod.
