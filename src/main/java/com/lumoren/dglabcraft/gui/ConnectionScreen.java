package com.lumoren.dglabcraft.gui;

import com.lumoren.dglabcraft.network.FeedbackClient;
import com.lumoren.dglabcraft.network.DeviceLink;
import com.google.zxing.common.BitMatrix;
import com.lumoren.dglabcraft.util.PairingQr;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Draw the current pairing token in memory. Integer module edges keep the entire quiet zone visible. */
public final class ConnectionScreen extends Screen {
    private final Screen parent;
    private final FeedbackClient client = FeedbackClient.getInstance();
    private String token = "";
    private BitMatrix matrix;

    public ConnectionScreen(Screen parent) {
        super(tr("title"));
        this.parent = parent;
    }

    private static Component tr(String key) { return Component.translatable("connect.dglabcraft." + key); }

    @Override protected void init() {
        client.start();
        int mid = width / 2;
        addRenderableWidget(Button.builder(tr("settings"), b -> { minecraft.setScreen(new MainScreen()); }).bounds(mid - 135, height - 26, 88, 20).build());
        addRenderableWidget(Button.builder(Component.translatable("button.dglabcraft.done"), b -> { minecraft.setScreen(parent); }).bounds(mid - 43, height - 26, 86, 20).build());
        addRenderableWidget(Button.builder(tr("retry"), b -> { client.retry(); }).bounds(mid + 47, height - 26, 88, 20).build());
        addRenderableWidget(Button.builder(tr(client.usesRelay() ? "lan_short" : "relay_short"), b -> { client.useRelay(!client.usesRelay()); minecraft.setScreen(new ConnectionScreen(parent)); }).bounds(mid - 135, height - 50, 88, 20).build());
        addRenderableWidget(Button.builder(tr(PairingCode.actionKey()), b -> {
            PairingCode.toggle();
            b.setMessage(tr(PairingCode.actionKey()));
        }).bounds(mid - 43, height - 50, 86, 20).build());
        addRenderableWidget(Button.builder(tr("tools_short"), b -> { if (client.usesRelay()) client.useRelay(false); minecraft.setScreen(new AdvancedConnectionScreen(this)); }).bounds(mid + 47, height - 50, 88, 20).build());
    }

    @Override public void onClose() { minecraft.setScreen(parent); }

    @Override public void render(GuiGraphics guiGraphics, int pMouseX, int pMouseY, float pPartialTick) {
        this.renderBackground(guiGraphics, pMouseX, pMouseY, pPartialTick);
        super.render(guiGraphics, pMouseX, pMouseY, pPartialTick);
        DeviceLink.Snapshot link = client.connection();
        String currentCode = PairingCode.current(link);
        if (!token.equals(currentCode)) {
            token = currentCode;
            matrix = null;
            if (!token.isEmpty()) {
                try { matrix = PairingQr.modules(token); }
                catch (com.google.zxing.WriterException | RuntimeException invalid) { matrix = null; }
            }
        }
        int mid = width / 2;
        int available = Math.min(width - 16, height - 97);
        int y = 26;
        guiGraphics.drawCenteredString(font, tr("state." + link.state().name().toLowerCase(java.util.Locale.ROOT)), mid, 9, 0xFFFFFFFF);
        if (matrix != null && available >= matrix.getWidth()) {
            int modules = matrix.getWidth();
            int size = modules * Math.max(1, Math.min(6, available / modules));
            int x = mid - size / 2;
            y += (available - size) / 2;
            guiGraphics.fill(x, y, x + size, y + size, 0xFFFFFFFF);
            for (int row = 0; row < modules; row++) {
                for (int col = 0; col < modules;) {
                    if (!matrix.get(col, row)) { col++; continue; }
                    int start = col++;
                    while (col < modules && matrix.get(col, row)) col++;
                    guiGraphics.fill(x + size * start / modules, y + size * row / modules,
                            x + size * col / modules, y + size * (row + 1) / modules, 0xFF000000);
                }
            }
        } else {
            boolean pending = link.connected() && link.limits().a == 0 && link.limits().b == 0;
            guiGraphics.drawCenteredString(font, tr(link.connected() ? (pending ? "pending" : "play") : matrix != null ? "scale" : "preparing"),
                    mid, y + available / 2, 0xFF91EDC9);
        }
        guiGraphics.drawCenteredString(font, tr(link.connected() ? "device_hint" : client.usesRelay() ? "scan_hint" : "lan_hint"),
                mid, height - 65, 0xFFD4E3F0);
    }
}
