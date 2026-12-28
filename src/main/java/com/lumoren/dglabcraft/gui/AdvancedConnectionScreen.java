package com.lumoren.dglabcraft.gui;

import com.lumoren.dglabcraft.config.ModConfig;
import com.lumoren.dglabcraft.network.FeedbackClient;
import com.lumoren.dglabcraft.util.QRCodeGenerator;
import net.minecraft.client.renderer.texture.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.matrix.MatrixStack;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.widget.button.Button;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.TranslationTextComponent;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.IReorderingProcessor;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;

/**
 * DGLab Craft 连接设置界面
 * 显示连接状态和二维码
 */
public class AdvancedConnectionScreen extends Screen {
    private boolean exportPending;
    private String exported = "";

    private boolean currentExport() {
        return !exported.isEmpty() && exported.equals(PairingCode.current(FeedbackClient.getInstance().connection()));
    }

    private void exportIfReady() {
        String url = PairingCode.current(FeedbackClient.getInstance().connection());
        if (exportPending && !url.isEmpty() && !FeedbackClient.getInstance().usesRelay()) {
            if (QRCodeGenerator.generateQRCode(url) != null) exported = url;
            exportPending = false;
        }
    }

    private static final ITextComponent MANUAL_IP_HINT = new TranslationTextComponent("hint.dglabcraft.manual_ip")
        .withStyle(TextFormatting.GRAY, TextFormatting.ITALIC);

    private final Screen parent;
    private Button refreshQrButton;
    private Button openQrButton;
    private Button openQrFolderButton;
    private Button doneButton;
    private TextFieldWidget manualIpInput;
    private boolean manualIpInvalid = false;
    private ResourceLocation qrTextureLocation;
    private long qrTextureModifiedAt = -1L;
    private int qrTextureWidth = 0;
    private int qrTextureHeight = 0;
    private int helpScrollOffset = 0;
    private int maxHelpScroll = 0;
    private ConnectionLayout.Layout currentLayout;

    public AdvancedConnectionScreen(Screen parent) {
        super(new TranslationTextComponent("screen.dglabcraft.connection_settings"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        super.init();

        ConnectionLayout.Layout layout = ConnectionLayout.calculate(this.width, this.height);
        this.currentLayout = layout;
        this.helpScrollOffset = 0;

        FeedbackClient.View server = FeedbackClient.getInstance().view();

        ConnectionLayout.Rect manualInput = layout.manualInput();
        this.manualIpInput = new TextFieldWidget(this.font, manualInput.x(), manualInput.y(), manualInput.width(), manualInput.height(), new TranslationTextComponent("label.dglabcraft.manual_lan_ip"));
        String currentHost = ModConfig.WS_HOST.get();
        if (currentHost != null && !currentHost.trim().isEmpty() && !"localhost".equalsIgnoreCase(currentHost)) {
            this.manualIpInput.setValue(currentHost);
        }
        this.manualIpInput.setSuggestion(MANUAL_IP_HINT.getString());
        this.addButton(this.manualIpInput);



        // 刷新二维码按钮
        ConnectionLayout.Rect refresh = layout.controlButtons().get(0);
        this.refreshQrButton = new Button(refresh.x(), refresh.y(), refresh.width(), refresh.height(),
            new TranslationTextComponent("button.dglabcraft.refresh_qr"), button -> {
            if (commitManualIpInput()) {
                ensureQrCodeGenerated();
            }
        });
        this.addButton(this.refreshQrButton);

        // 打开二维码按钮
        ConnectionLayout.Rect open = layout.controlButtons().get(1);
        this.openQrButton = new Button(open.x(), open.y(), open.width(), open.height(),
            new TranslationTextComponent("button.dglabcraft.open_qr_image"), button -> {
            File qrFile = getQrCodeFile();
            if (currentExport() && qrFile.isFile()) {
                net.minecraft.util.Util.getPlatform().openFile(qrFile);
            }
        });
        this.addButton(this.openQrButton);

        ConnectionLayout.Rect openFolder = layout.controlButtons().get(2);
        this.openQrFolderButton = new Button(openFolder.x(), openFolder.y(), openFolder.width(), openFolder.height(),
            new TranslationTextComponent("button.dglabcraft.open_qr_folder"), button -> {
            File qrFile = getQrCodeFile();
            File qrFolder = qrFile.getParentFile();
            if (qrFolder != null && qrFolder.isDirectory()) {
                net.minecraft.util.Util.getPlatform().openFile(qrFolder);
            }
        });
        this.addButton(this.openQrFolderButton);

        // 完成按钮
        ConnectionLayout.Rect done = layout.doneButton();
        this.doneButton = new Button(done.x(), done.y(), done.width(), done.height(),
            new TranslationTextComponent("button.dglabcraft.done"), button -> this.onClose());
        this.addButton(this.doneButton);
    }

    @Override
    public void onClose() {
        commitManualIpInput();
        this.minecraft.setScreen(this.parent);
    }

    private boolean commitManualIpInput() {
        String value = this.manualIpInput == null ? "" : this.manualIpInput.getValue().trim();
        if (value.isEmpty()) {
            ModConfig.WS_HOST.set("localhost");
            ModConfig.save();
            manualIpInvalid = false;
            return true;
        }
        if (!isValidIpv4(value)) {
            manualIpInvalid = true;
            return false;
        }

        ModConfig.WS_HOST.set(value);
        ModConfig.save();
        manualIpInvalid = false;
        return true;
    }

    private void ensureQrCodeGenerated() {
        FeedbackClient.View server = FeedbackClient.getInstance().view();
        FeedbackClient.getInstance().retry();
        exportPending = true;
        unloadQrTexture();
        if (this.manualIpInput != null) {
            this.manualIpInput.setSuggestion(MANUAL_IP_HINT.getString());
        }
    }

    private boolean isValidIpv4(String value) {
        String[] parts = value.split("\\.");
        if (parts.length != 4) return false;
        try {
            for (String part : parts) {
                if (part.isEmpty() || (part.length() > 1 && part.startsWith("0"))) {
                    return false;
                }
                int number = Integer.parseInt(part);
                if (number < 0 || number > 255) {
                    return false;
                }
            }
            return true;
        } catch (NumberFormatException e) {
            return false;
        }
    }

    @Override
    public void render(MatrixStack poseStack, int mouseX, int mouseY, float partialTick) {
        exportIfReady();
        this.renderBackground(poseStack);

        int centerX = this.width / 2;
        ConnectionLayout.Layout layout = ConnectionLayout.calculate(this.width, this.height);
        this.currentLayout = layout;
        FeedbackClient.View server = FeedbackClient.getInstance().view();
        boolean isConnected = server.isConnected();

        // 已连接时隐藏二维码按钮
        if (this.refreshQrButton != null) {
            this.refreshQrButton.visible = !isConnected;
        }
        if (this.openQrButton != null) {
            this.openQrButton.visible = !isConnected && hasQrImageFile();
        }
        if (this.openQrFolderButton != null) {
            this.openQrFolderButton.visible = !isConnected && hasQrFolder();
        }

        super.render(poseStack, mouseX, mouseY, partialTick);

        drawCenteredString(poseStack, this.font, new TranslationTextComponent("screen.dglabcraft.connection_settings"),
            centerX, ConnectionLayout.HEADER_TITLE_Y, 0xFFFFFF);

        ITextComponent statusText;
        int statusColor;
        if (isConnected) {
            statusText = new TranslationTextComponent("status.dglabcraft.connected");
            statusColor = 0x00FF00;
        } else {
            statusText = new TranslationTextComponent("status.dglabcraft.waiting_connection");
            statusColor = 0xFFFF00;
        }
        drawCenteredString(poseStack, this.font, statusText, centerX, ConnectionLayout.HEADER_STATUS_Y, statusColor);

        drawCenteredString(poseStack, this.font, new TranslationTextComponent("label.dglabcraft.address",
            server.resolveConnectionHost(), server.getPort()), centerX, ConnectionLayout.HEADER_ADDRESS_Y, 0xAAAAAA);

        if (!isConnected) {
            File qrFile = getQrCodeFile();
            renderQrPanel(poseStack, layout, qrFile);
            renderConnectionHelp(poseStack, layout);
        } else {
            this.maxHelpScroll = 0;
            this.helpScrollOffset = 0;
        }

        if (isConnected) {
            String clientId = server.getConnectedClientId();
            if (clientId != null) {
                drawCenteredString(poseStack, this.font, new TranslationTextComponent("label.dglabcraft.device", clientId), centerX, 90, 0xAAAAAA);
            }
        }
    }

    private File getQrCodeFile() {
        File qrFile = QRCodeGenerator.getQrCodeFile();
        if (qrFile != null) {
            return qrFile;
        }
        return new File(Minecraft.getInstance().gameDirectory, "dglab-qrcode.png");
    }

    private boolean hasQrImageFile() {
        return currentExport() && getQrCodeFile().isFile();
    }

    private boolean hasQrFolder() {
        File qrFolder = getQrCodeFile().getParentFile();
        return qrFolder != null && qrFolder.isDirectory();
    }

    private void renderQrPanel(MatrixStack poseStack, ConnectionLayout.Layout layout, File qrFile) {
        ConnectionLayout.Rect panel = layout.qrPanel();
        ConnectionLayout.Rect qr = layout.qrImage();
        fill(poseStack, panel.x() - 2, panel.y() - 2, panel.right() + 2, panel.bottom() + 2, 0xFF111111);
        fill(poseStack, panel.x(), panel.y(), panel.right(), panel.bottom(), 0xFFFFFFFF);

        if (currentExport() && qrFile.isFile() && loadQrTexture(qrFile)) {
            Minecraft.getInstance().getTextureManager().bind(qrTextureLocation);
            blit(poseStack, layout.qrImage().x(), layout.qrImage().y(),
                layout.qrImage().width(), layout.qrImage().height(), 0.0F, 0.0F,
                qrTextureWidth, qrTextureHeight, qrTextureWidth, qrTextureHeight);
        } else {
            drawCenteredString(poseStack, this.font, new TranslationTextComponent("message.dglabcraft.scan_qr"),
                qr.x() + qr.width() / 2, qr.y() + qr.height() / 2 - 4, 0x555555);
        }
    }

    private void renderConnectionHelp(MatrixStack poseStack, ConnectionLayout.Layout layout) {
        ConnectionLayout.Rect controls = layout.controls();
        ITextComponent manualLabel = manualIpInvalid
            ? new TranslationTextComponent("error.dglabcraft.invalid_manual_ip")
            : new TranslationTextComponent("label.dglabcraft.manual_lan_ip");
        int manualLabelColor = manualIpInvalid ? 0xFF5555 : 0xAAAAAA;
        drawCenteredString(poseStack, this.font, manualLabel,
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
        enableScissor(viewport);
        for (HelpLine line : lines) {
            if (line.text() != null && y + line.height() > viewport.y() && y < viewport.bottom()) {
                this.font.draw(poseStack, line.text(), centerX - this.font.width(line.text()) / 2.0F, y, line.color());
            }
            y += line.height();
        }
        RenderSystem.disableScissor();
        renderHelpScrollBar(poseStack, viewport, contentHeight);
    }

    private List<HelpLine> buildHelpLines(int maxWidth) {
        List<HelpLine> lines = new ArrayList<>();
        addWrappedHelpLine(lines, new TranslationTextComponent("section.dglabcraft.connection_guide"), maxWidth, 0xFFFF55, 13);
        addWrappedHelpLine(lines, new TranslationTextComponent("guide.dglabcraft.connection.step1"), maxWidth, 0xAAAAAA, 11);
        addWrappedHelpLine(lines, new TranslationTextComponent("guide.dglabcraft.connection.step2"), maxWidth, 0xAAAAAA, 11);
        addWrappedHelpLine(lines, new TranslationTextComponent("guide.dglabcraft.connection.step3"), maxWidth, 0xAAAAAA, 11);
        addWrappedHelpLine(lines, new TranslationTextComponent("guide.dglabcraft.connection.step4"), maxWidth, 0xDDDDDD, 11);
        addWrappedHelpLine(lines, new TranslationTextComponent("guide.dglabcraft.connection.step5"), maxWidth, 0xFFFF55, 11);
        lines.add(new HelpLine(null, 0, 5));
        addWrappedHelpLine(lines, new TranslationTextComponent("section.dglabcraft.connection_troubleshooting"), maxWidth, 0xFF6666, 13);
        addWrappedHelpLine(lines, new TranslationTextComponent("troubleshoot.dglabcraft.connection.same_wifi"), maxWidth, 0xFF7777, 11);
        addWrappedHelpLine(lines, new TranslationTextComponent("troubleshoot.dglabcraft.connection.firewall"), maxWidth, 0xFF7777, 11);
        addWrappedHelpLine(lines, new TranslationTextComponent("troubleshoot.dglabcraft.connection.manual_ip"), maxWidth, 0xFF7777, 11);
        addWrappedHelpLine(lines, new TranslationTextComponent("troubleshoot.dglabcraft.connection.port"), maxWidth, 0xFF7777, 11);
        return lines;
    }

    private void addWrappedHelpLine(List<HelpLine> lines, ITextComponent text, int maxWidth, int color, int lineHeight) {
        for (IReorderingProcessor wrappedLine : this.font.split(text, maxWidth)) {
            lines.add(new HelpLine(wrappedLine, color, lineHeight));
        }
    }

    private void renderHelpScrollBar(MatrixStack poseStack, ConnectionLayout.Rect viewport, int contentHeight) {
        if (this.maxHelpScroll <= 0 || viewport.height() <= 0) {
            return;
        }

        int trackX = viewport.right() - 3;
        int thumbHeight = Math.max(10, viewport.height() * viewport.height() / Math.max(1, contentHeight));
        int thumbY = viewport.y()
            + (viewport.height() - thumbHeight) * this.helpScrollOffset / this.maxHelpScroll;
        fill(poseStack, trackX, viewport.y(), trackX + 2, viewport.bottom(), 0x55333333);
        fill(poseStack, trackX, thumbY, trackX + 2, thumbY + thumbHeight, 0xFFAAAAAA);
    }

    private void enableScissor(ConnectionLayout.Rect viewport) {
        double scale = this.minecraft.getWindow().getGuiScale();
        int x = (int) Math.floor(viewport.x() * scale);
        int y = (int) Math.floor((this.height - viewport.bottom()) * scale);
        int width = (int) Math.ceil(viewport.width() * scale);
        int height = (int) Math.ceil(viewport.height() * scale);
        RenderSystem.enableScissor(x, y, width, height);
    }

    private boolean loadQrTexture(File qrFile) {
        long modifiedAt = qrFile.lastModified();
        if (qrTextureLocation != null && qrTextureModifiedAt == modifiedAt) {
            return true;
        }

        unloadQrTexture();

        try (InputStream input = new FileInputStream(qrFile)) {
            NativeImage image = NativeImage.read(input);
            qrTextureWidth = image.getWidth();
            qrTextureHeight = image.getHeight();
            qrTextureLocation = this.minecraft.getTextureManager().register("dglabcraft_qrcode", new DynamicTexture(image));
            qrTextureModifiedAt = modifiedAt;
            return true;
        } catch (IOException e) {
            qrTextureLocation = null;
            qrTextureModifiedAt = -1L;
            return false;
        }
    }

    private void unloadQrTexture() {
        if (qrTextureLocation != null && this.minecraft != null) {
            this.minecraft.getTextureManager().release(qrTextureLocation);
        }
        qrTextureLocation = null;
        qrTextureModifiedAt = -1L;
        qrTextureWidth = 0;
        qrTextureHeight = 0;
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
        unloadQrTexture();
        super.removed();
    }

    @Override
    public boolean isPauseScreen() {
        return true;
    }

    private static final class HelpLine {
        private final IReorderingProcessor text;
        private final int color;
        private final int height;

        private HelpLine(IReorderingProcessor text, int color, int height) {
            this.text = text;
            this.color = color;
            this.height = height;
        }

        IReorderingProcessor text() { return text; }
        int color() { return color; }
        int height() { return height; }
    }
}
