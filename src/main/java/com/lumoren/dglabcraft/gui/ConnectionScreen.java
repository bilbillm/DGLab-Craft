package com.lumoren.dglabcraft.gui;

import com.lumoren.dglabcraft.network.DeviceLink;
import com.lumoren.dglabcraft.network.FeedbackClient;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** First-use pairing; detailed connection tools stay in the options screen. */
public class ConnectionScreen extends Screen {
    private final Screen parent;
    private final PairingTexture qr = new PairingTexture();
    private Button retry, format;
    private QuickConnectLayout.Layout layout;

    public ConnectionScreen(Screen parent) {
        super(Component.translatable("connect.dglabcraft.title")); this.parent = parent;
    }
    @Override protected void init() {
        layout = QuickConnectLayout.calculate(width, height);
        FeedbackClient.getInstance().start();
        retry = addRenderableWidget(Button.builder(Component.translatable("connect.dglabcraft.retry"), b -> {
            qr.close();
            FeedbackClient.getInstance().retry();
        }).bounds(width / 2 - 60, layout.qrY() + layout.qrSize() / 2 - 10, 120, 20).build());
        addRenderableWidget(Button.builder(Component.translatable("connect.dglabcraft.options_short"),
            b -> minecraft.setScreen(new ConnectionOptionsScreen(this)))
            .bounds(width / 2 - 135, layout.buttonY(), 88, 20).build());
        format = addRenderableWidget(Button.builder(formatAction(), b -> {
            PairingCode.toggle();
            b.setMessage(formatAction());
            tick();
        }).bounds(width / 2 - 43, layout.buttonY(), 86, 20).build());
        addRenderableWidget(Button.builder(Component.translatable("button.dglabcraft.done"), b -> onClose())
            .bounds(width / 2 + 47, layout.buttonY(), 88, 20).build());
        tick();
    }
    private static Component formatAction() {
        return Component.translatable("connect.dglabcraft." + PairingCode.actionKey());
    }
    @Override public void tick() {
        var link = FeedbackClient.getInstance().connection();
        format.active = link.state() == DeviceLink.State.WAITING_FOR_APP;
        boolean ready = qr.update(PairingCode.current(link));
        retry.visible = link.state() == DeviceLink.State.RETRYING || link.state() == DeviceLink.State.IDLE
                || (link.state() == DeviceLink.State.WAITING_FOR_APP && !ready);
    }
    @Override public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics);
        var server = FeedbackClient.getInstance().view();
        DeviceLink.State state = server.connection().state();
        boolean connected = state == DeviceLink.State.CONNECTED;
        graphics.drawCenteredString(font, title, width / 2, 12, 0xFFFFFF);
        graphics.drawCenteredString(font, Component.translatable("connect.dglabcraft.state." + state.name().toLowerCase(java.util.Locale.ROOT)),
            width / 2, 30, connected ? 0x67E8A6 : 0x86D9FF);
        boolean pending = connected && server.connection().limits().a == 0 && server.connection().limits().b == 0;
        int x = (width - layout.qrSize()) / 2, y = layout.qrY(), size = layout.qrSize();
        if (connected) {
            graphics.fill(x, y, x + size, y + size, 0xA51B4332);
            graphics.drawCenteredString(font, Component.translatable("connect.dglabcraft.ready"), width / 2, y + size / 2 - 12, 0xA7F3D0);
            graphics.drawCenteredString(font, Component.translatable(pending ? "connect.dglabcraft.pending" : "connect.dglabcraft.play"), width / 2, y + size / 2 + 6, 0xFFFFFF);
        } else if (!qr.draw(graphics, PairingCode.current(server.connection()), x, y, size) && !retry.visible) {
            graphics.drawCenteredString(font, Component.translatable("connect.dglabcraft.preparing"), width / 2, y + size / 2, 0xAAAAAA);
        }
        Component hint = Component.translatable(connected ? "connect.dglabcraft.device_hint"
            : server.relay() ? "connect.dglabcraft.scan_hint"
            : state == DeviceLink.State.IDLE ? "connect.dglabcraft.no_lan" : "connect.dglabcraft.lan_hint");
        int lineY = y + size + 10;
        for (var line : font.split(hint, Math.min(360, width - 24))) {
            if (lineY + 9 > layout.buttonY() - 3) break;
            graphics.drawCenteredString(font, line, width / 2, lineY, 0xC7CDD6); lineY += 10;
        }
        super.render(graphics, mouseX, mouseY, partialTick);
    }
    @Override public void removed() { qr.close(); super.removed(); }
    @Override public void onClose() { minecraft.setScreen(parent); }
    @Override public boolean isPauseScreen() { return true; }
}
