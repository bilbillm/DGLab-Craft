package com.lumoren.dglabcraft.gui;

import com.lumoren.dglabcraft.config.ModConfig;
import com.lumoren.dglabcraft.network.LanAddress;
import com.lumoren.dglabcraft.network.FeedbackClient;
import com.lumoren.dglabcraft.util.QRCodeGenerator;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

/**
 * DGLab Craft 连接设置界面
 * 显示连接状态和二维码
 */
public class AdvancedConnectionScreen extends Screen {
    private static final Component MANUAL_IP_HINT = Component.translatable("hint.dglabcraft.manual_ip")
        .withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC);

    private final Screen parent;
    private Button refreshQrButton;
    private Button openQrButton;
    private Button openQrFolderButton;
    private Button doneButton;
    private EditBox manualIpInput;
    private boolean manualIpInvalid = false;
    private final PairingTexture qr = new PairingTexture();
    private int helpScrollOffset = 0;
    private int maxHelpScroll = 0;
    private ConnectionLayout.Layout currentLayout;

    public AdvancedConnectionScreen(Screen parent) {
        super(Component.translatable("screen.dglabcraft.connection_settings"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        super.init();

        ConnectionLayout.Layout layout = ConnectionLayout.calculate(this.width, this.height);
        this.currentLayout = layout;
        this.helpScrollOffset = 0;

        ConnectionLayout.Rect manualInput = layout.manualInput();
        this.manualIpInput = new EditBox(this.font, manualInput.x(), manualInput.y(), manualInput.width(), manualInput.height(), Component.translatable("label.dglabcraft.manual_lan_ip"));
        String currentHost = ModConfig.WS_HOST.get();
        if (currentHost != null && !currentHost.isBlank() && !"localhost".equalsIgnoreCase(currentHost)) {
            this.manualIpInput.setValue(currentHost);
        }
        this.manualIpInput.setHint(MANUAL_IP_HINT);
        this.addRenderableWidget(this.manualIpInput);

        FeedbackClient.getInstance().start();
        tick();

        // 刷新二维码按钮
        this.refreshQrButton = Button.builder(Component.translatable("button.dglabcraft.refresh_qr"), button -> {
            if (commitManualIpInput()) {
                FeedbackClient.getInstance().retry();
            }
        }).bounds(
            layout.controlButtons().get(0).x(),
            layout.controlButtons().get(0).y(),
            layout.controlButtons().get(0).width(),
            layout.controlButtons().get(0).height()
        ).build();
        this.addRenderableWidget(this.refreshQrButton);

        // 打开二维码按钮
        this.openQrButton = Button.builder(Component.translatable("button.dglabcraft.open_qr_image"), button -> {
            File qrFile = exportCurrentCode();
            if (qrFile != null) {
                net.minecraft.Util.getPlatform().openFile(qrFile);
            }
        }).bounds(
            layout.controlButtons().get(1).x(),
            layout.controlButtons().get(1).y(),
            layout.controlButtons().get(1).width(),
            layout.controlButtons().get(1).height()
        ).build();
        this.addRenderableWidget(this.openQrButton);

        this.openQrFolderButton = Button.builder(Component.translatable("button.dglabcraft.open_qr_folder"), button -> {
            File qrFile = exportCurrentCode();
            if (qrFile == null) return;
            File qrFolder = qrFile.getParentFile();
            if (qrFolder != null && qrFolder.isDirectory()) {
                net.minecraft.Util.getPlatform().openFile(qrFolder);
            }
        }).bounds(
            layout.controlButtons().get(2).x(),
            layout.controlButtons().get(2).y(),
            layout.controlButtons().get(2).width(),
            layout.controlButtons().get(2).height()
        ).build();
        this.addRenderableWidget(this.openQrFolderButton);

        // 完成按钮
        ConnectionLayout.Rect done = layout.doneButton();
        this.doneButton = Button.builder(Component.translatable("button.dglabcraft.done"), button -> this.onClose())
            .bounds(done.x(), done.y(), done.width(), done.height()).build();
        this.addRenderableWidget(this.doneButton);
    }

    @Override
    public void onClose() {
        String before = ModConfig.WS_HOST.get();
        if (!commitManualIpInput()) return;
        if (!before.equals(ModConfig.WS_HOST.get()) && !FeedbackClient.getInstance().connection().connected()) {
            FeedbackClient.getInstance().retry();
        }
        this.minecraft.setScreen(this.parent);
    }

    private boolean commitManualIpInput() {
        String value = this.manualIpInput == null ? "" : this.manualIpInput.getValue().trim();
        if (value.isEmpty()) {
            if (!"localhost".equals(ModConfig.WS_HOST.get())) {
                ModConfig.WS_HOST.set("localhost");
                ModConfig.save();
            }
            manualIpInvalid = false;
            return true;
        }
        if (!LanAddress.valid(value)) {
            manualIpInvalid = true;
            return false;
        }

        if (!value.equals(ModConfig.WS_HOST.get())) {
            ModConfig.WS_HOST.set(value);
            ModConfig.save();
        }
        manualIpInvalid = false;
        return true;
    }

    @Override public void tick() {
        qr.update(PairingCode.current(FeedbackClient.getInstance().connection()));
    }

    private File exportCurrentCode() {
        var client = FeedbackClient.getInstance();
        String token = PairingCode.current(client.connection());
        if (token.isEmpty()) return null;
        File file = QRCodeGenerator.generateQRCode(token);
        return token.equals(PairingCode.current(client.connection())) ? file : null;
    }

    @Override
    public void render(GuiGraphics guiGraphics, int pMouseX, int pMouseY, float pPartialTick) {
        this.renderBackground(guiGraphics);

        int centerX = this.width / 2;
        ConnectionLayout.Layout layout = ConnectionLayout.calculate(this.width, this.height);
        this.currentLayout = layout;
        var server = FeedbackClient.getInstance().view();
        boolean isConnected = server.isConnected();

        // 已连接时隐藏二维码按钮
        if (this.refreshQrButton != null) {
            this.refreshQrButton.visible = !isConnected;
        }
        if (this.openQrButton != null) {
            this.openQrButton.visible = !PairingCode.current(server.connection()).isEmpty();
        }
        if (this.openQrFolderButton != null) {
            this.openQrFolderButton.visible = !PairingCode.current(server.connection()).isEmpty();
        }

        super.render(guiGraphics, pMouseX, pMouseY, pPartialTick);

        guiGraphics.drawCenteredString(this.font, Component.translatable("screen.dglabcraft.connection_settings"),
            centerX, ConnectionLayout.HEADER_TITLE_Y, 0xFFFFFF);
        Component statusText;
        int statusColor;
        if (isConnected) {
            statusText = Component.translatable("status.dglabcraft.connected");
            statusColor = 0x00FF00;
        } else {
            statusText = Component.translatable("status.dglabcraft.waiting_connection");
            statusColor = 0xFFFF00;
        }
        guiGraphics.drawCenteredString(this.font, statusText, centerX, ConnectionLayout.HEADER_STATUS_Y, statusColor);

        // 服务器信息
        guiGraphics.drawCenteredString(this.font, Component.translatable("label.dglabcraft.address",
            server.host(), server.port()), centerX, ConnectionLayout.HEADER_ADDRESS_Y, 0xAAAAAA);

        if (!isConnected) {
            renderQrPanel(guiGraphics, layout, PairingCode.current(server.connection()));
            renderConnectionHelp(guiGraphics, layout);
        } else {
            this.maxHelpScroll = 0;
            this.helpScrollOffset = 0;
        }

    }

    private void renderQrPanel(GuiGraphics guiGraphics, ConnectionLayout.Layout layout, String token) {
        ConnectionLayout.Rect panel = layout.qrPanel();
        ConnectionLayout.Rect qr = layout.qrImage();
        guiGraphics.fill(panel.x() - 2, panel.y() - 2, panel.right() + 2, panel.bottom() + 2, 0xFF111111);
        guiGraphics.fill(panel.x(), panel.y(), panel.right(), panel.bottom(), 0xFFFFFFFF);

        if (!this.qr.draw(guiGraphics, token, qr.x(), qr.y(), qr.width())) {
            guiGraphics.drawCenteredString(this.font, Component.translatable("message.dglabcraft.scan_qr"),
                qr.x() + qr.width() / 2, qr.y() + qr.height() / 2 - 4, 0x555555);
        }
    }

    private void renderConnectionHelp(GuiGraphics guiGraphics, ConnectionLayout.Layout layout) {
        ConnectionLayout.Rect controls = layout.controls();
        Component manualLabel = manualIpInvalid
            ? Component.translatable("error.dglabcraft.invalid_manual_ip")
            : Component.translatable("label.dglabcraft.manual_lan_ip");
        int manualLabelColor = manualIpInvalid ? 0xFF5555 : 0xAAAAAA;
        guiGraphics.drawCenteredString(this.font, manualLabel,
            controls.x() + controls.width() / 2, layout.manualLabelY(), manualLabelColor);

        ConnectionLayout.Rect viewport = layout.helpViewport();
        if (viewport.height() <= 0) {
            this.maxHelpScroll = 0;
            this.helpScrollOffset = 0;
            return;
        }

        List<HelpLine> lines = buildHelpLines(Math.max(40, viewport.width() - 16));
        int contentHeight = lines.stream().mapToInt(HelpLine::height).sum();
        this.maxHelpScroll = DiagnosticLayout.maxScroll(contentHeight, viewport.y(), viewport.bottom());
        this.helpScrollOffset = DiagnosticLayout.clampScroll(this.helpScrollOffset, this.maxHelpScroll);

        int centerX = viewport.x() + viewport.width() / 2;
        int y = viewport.y() - this.helpScrollOffset;
        guiGraphics.enableScissor(viewport.x(), viewport.y(), viewport.right(), viewport.bottom());
        for (HelpLine line : lines) {
            if (line.text() != null && y + line.height() > viewport.y() && y < viewport.bottom()) {
                guiGraphics.drawCenteredString(this.font, line.text(), centerX, y, line.color());
            }
            y += line.height();
        }
        guiGraphics.disableScissor();
        renderHelpScrollBar(guiGraphics, viewport, contentHeight);
    }

    private List<HelpLine> buildHelpLines(int maxWidth) {
        List<HelpLine> lines = new ArrayList<>();
        addWrappedHelpLine(lines, Component.translatable("section.dglabcraft.connection_guide"), maxWidth, 0xFFFF55, 13);
        addWrappedHelpLine(lines, Component.translatable("guide.dglabcraft.connection.step1"), maxWidth, 0xAAAAAA, 11);
        addWrappedHelpLine(lines, Component.translatable("guide.dglabcraft.connection.step2"), maxWidth, 0xAAAAAA, 11);
        addWrappedHelpLine(lines, Component.translatable("guide.dglabcraft.connection.step3"), maxWidth, 0xAAAAAA, 11);
        addWrappedHelpLine(lines, Component.translatable("guide.dglabcraft.connection.step4"), maxWidth, 0xDDDDDD, 11);
        addWrappedHelpLine(lines, Component.translatable("guide.dglabcraft.connection.step5"), maxWidth, 0xFFFF55, 11);
        lines.add(new HelpLine(null, 0, 5));
        addWrappedHelpLine(lines, Component.translatable("section.dglabcraft.connection_troubleshooting"), maxWidth, 0xFF6666, 13);
        addWrappedHelpLine(lines, Component.translatable("troubleshoot.dglabcraft.connection.same_wifi"), maxWidth, 0xFF7777, 11);
        addWrappedHelpLine(lines, Component.translatable("troubleshoot.dglabcraft.connection.firewall"), maxWidth, 0xFF7777, 11);
        addWrappedHelpLine(lines, Component.translatable("troubleshoot.dglabcraft.connection.manual_ip"), maxWidth, 0xFF7777, 11);
        addWrappedHelpLine(lines, Component.translatable("troubleshoot.dglabcraft.connection.port"), maxWidth, 0xFF7777, 11);
        return lines;
    }

    private void addWrappedHelpLine(List<HelpLine> lines, Component text, int maxWidth, int color, int lineHeight) {
        for (FormattedCharSequence wrappedLine : this.font.split(text, maxWidth)) {
            lines.add(new HelpLine(wrappedLine, color, lineHeight));
        }
    }

    private void renderHelpScrollBar(GuiGraphics guiGraphics, ConnectionLayout.Rect viewport, int contentHeight) {
        if (this.maxHelpScroll <= 0 || viewport.height() <= 0) {
            return;
        }

        int trackX = viewport.right() - 3;
        int thumbHeight = Math.max(10, viewport.height() * viewport.height() / Math.max(1, contentHeight));
        int thumbY = viewport.y()
            + (viewport.height() - thumbHeight) * this.helpScrollOffset / this.maxHelpScroll;
        guiGraphics.fill(trackX, viewport.y(), trackX + 2, viewport.bottom(), 0x55333333);
        guiGraphics.fill(trackX, thumbY, trackX + 2, thumbY + thumbHeight, 0xFFAAAAAA);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollY) {
        ConnectionLayout.Layout layout = this.currentLayout != null
            ? this.currentLayout
            : ConnectionLayout.calculate(this.width, this.height);
        if (layout.helpViewport().contains(mouseX, mouseY) && this.maxHelpScroll > 0) {
            this.helpScrollOffset = DiagnosticLayout.scrollByWheel(
                this.helpScrollOffset, scrollY, this.maxHelpScroll);
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, scrollY);
    }

    @Override
    public void removed() {
        qr.close();
        super.removed();
    }

    @Override
    public boolean isPauseScreen() {
        return true;
    }

    private record HelpLine(FormattedCharSequence text, int color, int height) {
    }
}
