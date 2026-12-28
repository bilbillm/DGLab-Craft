package com.lumoren.dglabcraft.gui;

import com.lumoren.dglabcraft.network.FeedbackClient;
import com.lumoren.dglabcraft.network.DeviceLink;
import com.google.zxing.common.BitMatrix;
import com.lumoren.dglabcraft.util.PairingQr;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TranslatableComponent;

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

    private static Component tr(String key) { return new TranslatableComponent("connect.dglabcraft." + key); }

    @Override protected void init() {
        client.start();
        int mid = width / 2;
        addRenderableWidget(new Button(mid - 135, height - 26, 88, 20, tr("settings"), b -> { minecraft.setScreen(new MainScreen()); }));
        addRenderableWidget(new Button(mid - 43, height - 26, 86, 20, new TranslatableComponent("button.dglabcraft.done"), b -> { minecraft.setScreen(parent); }));
        addRenderableWidget(new Button(mid + 47, height - 26, 88, 20, tr("retry"), b -> { client.retry(); }));
        addRenderableWidget(new Button(mid - 135, height - 50, 88, 20, tr(client.usesRelay() ? "lan_short" : "relay_short"), b -> { client.useRelay(!client.usesRelay()); minecraft.setScreen(new ConnectionScreen(parent)); }));
        addRenderableWidget(new Button(mid - 43, height - 50, 86, 20, tr(PairingCode.actionKey()), b -> {
            PairingCode.toggle();
            b.setMessage(tr(PairingCode.actionKey()));
        }));
        addRenderableWidget(new Button(mid + 47, height - 50, 88, 20, tr("tools_short"), b -> { if (client.usesRelay()) client.useRelay(false); minecraft.setScreen(new AdvancedConnectionScreen(this)); }));
    }

    @Override public void onClose() { minecraft.setScreen(parent); }

    @Override public void render(PoseStack poseStack, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(poseStack);
        super.render(poseStack, mouseX, mouseY, partialTick);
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
        drawCenteredString(poseStack, font, tr("state." + link.state().name().toLowerCase(java.util.Locale.ROOT)), mid, 9, 0xFFFFFFFF);
        if (matrix != null && available >= matrix.getWidth()) {
            int modules = matrix.getWidth();
            int size = modules * Math.max(1, Math.min(6, available / modules));
            int x = mid - size / 2;
            y += (available - size) / 2;
            fill(poseStack, x, y, x + size, y + size, 0xFFFFFFFF);
            for (int row = 0; row < modules; row++) {
                for (int col = 0; col < modules;) {
                    if (!matrix.get(col, row)) { col++; continue; }
                    int start = col++;
                    while (col < modules && matrix.get(col, row)) col++;
                    fill(poseStack, x + size * start / modules, y + size * row / modules,
                            x + size * col / modules, y + size * (row + 1) / modules, 0xFF000000);
                }
            }
        } else {
            boolean pending = link.connected() && link.limits().a == 0 && link.limits().b == 0;
            drawCenteredString(poseStack, font, tr(link.connected() ? (pending ? "pending" : "play") : matrix != null ? "scale" : "preparing"),
                    mid, y + available / 2, 0xFF91EDC9);
        }
        drawCenteredString(poseStack, font, tr(link.connected() ? "device_hint" : client.usesRelay() ? "scan_hint" : "lan_hint"),
                mid, height - 65, 0xFFD4E3F0);
    }
}
