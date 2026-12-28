package com.lumoren.dglabcraft.gui;

import com.lumoren.dglabcraft.network.FeedbackClient;
import com.lumoren.dglabcraft.network.DeviceLink;
import com.google.zxing.common.BitMatrix;
import com.lumoren.dglabcraft.util.PairingQr;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;

/** Draw the current pairing token in memory. Integer module edges keep the entire quiet zone visible. */
public final class ConnectionScreen extends GuiScreen {
    private final GuiScreen parent;
    private final FeedbackClient client = FeedbackClient.getInstance();
    private String token = "";
    private BitMatrix matrix;

    public ConnectionScreen(GuiScreen parent) {
        
        this.parent = parent;
    }

    private static String tr(String key) { return net.minecraft.client.resources.I18n.format("connect.dglabcraft." + key); }

    @Override public void initGui() {
        client.start();
        int mid = width / 2;
        buttonList.clear();
        buttonList.add(new GuiButton(0, mid - 135, height - 26, 88, 20, tr("settings")));
        buttonList.add(new GuiButton(1, mid - 43, height - 26, 86, 20, net.minecraft.client.resources.I18n.format("button.dglabcraft.done")));
        buttonList.add(new GuiButton(2, mid + 47, height - 26, 88, 20, tr("retry")));
        buttonList.add(new GuiButton(3, mid - 135, height - 50, 88, 20, tr(client.usesRelay() ? "lan_short" : "relay_short")));
        buttonList.add(new GuiButton(5, mid - 43, height - 50, 86, 20, tr(PairingCode.actionKey())));
        buttonList.add(new GuiButton(4, mid + 47, height - 50, 88, 20, tr("tools_short")));
    }

    @Override protected void actionPerformed(GuiButton button) {
        switch (button.id) {
            case 0: mc.displayGuiScreen(new MainScreen()); break;
            case 1: mc.displayGuiScreen(parent); break;
            case 2: client.retry(); break;
            case 3: client.useRelay(!client.usesRelay()); mc.displayGuiScreen(new ConnectionScreen(parent)); break;
            case 4: if (client.usesRelay()) client.useRelay(false); mc.displayGuiScreen(new AdvancedConnectionScreen(this)); break;
            case 5: PairingCode.toggle(); button.displayString = tr(PairingCode.actionKey()); break;
        }
    }

    @Override public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        drawDefaultBackground();
        super.drawScreen(mouseX, mouseY, partialTicks);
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
        drawCenteredString(fontRendererObj, tr("state." + link.state().name().toLowerCase(java.util.Locale.ROOT)), mid, 9, 0xFFFFFFFF);
        if (matrix != null && available >= matrix.getWidth()) {
            int modules = matrix.getWidth();
            int size = modules * Math.max(1, Math.min(6, available / modules));
            int x = mid - size / 2;
            y += (available - size) / 2;
            drawRect(x, y, x + size, y + size, 0xFFFFFFFF);
            for (int row = 0; row < modules; row++) {
                for (int col = 0; col < modules;) {
                    if (!matrix.get(col, row)) { col++; continue; }
                    int start = col++;
                    while (col < modules && matrix.get(col, row)) col++;
                    drawRect(x + size * start / modules, y + size * row / modules,
                            x + size * col / modules, y + size * (row + 1) / modules, 0xFF000000);
                }
            }
        } else {
            boolean pending = link.connected() && link.limits().a == 0 && link.limits().b == 0;
            drawCenteredString(fontRendererObj, tr(link.connected() ? (pending ? "pending" : "play") : matrix != null ? "scale" : "preparing"),
                    mid, y + available / 2, 0xFF91EDC9);
        }
        drawCenteredString(fontRendererObj, tr(link.connected() ? "device_hint" : client.usesRelay() ? "scan_hint" : "lan_hint"),
                mid, height - 65, 0xFFD4E3F0);
    }
}
