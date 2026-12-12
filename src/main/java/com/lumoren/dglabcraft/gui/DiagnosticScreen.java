package com.lumoren.dglabcraft.gui;

import com.lumoren.dglabcraft.config.ModConfig;
import com.lumoren.dglabcraft.network.FeedbackClient;
import com.lumoren.dglabcraft.util.IssueReportBuilder;
import net.minecraft.ChatFormatting;
import net.minecraft.SharedConstants;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraftforge.fml.ModList;

import java.util.ArrayList;
import java.util.List;

public class DiagnosticScreen extends Screen {
    private static final int BUTTON_WIDTH = 150;
    private static final int BUTTON_HEIGHT = 20;
    private static final int BUTTON_GAP = 4;
    private static final int CONTENT_WIDTH = 320;
    private static final int LINE_HEIGHT = 10;
    private static final int TITLE_HEIGHT = 12;
    private static final int SECTION_GAP = 8;

    private final Screen parent;
    private Button regenerateQrButton;
    private Button copyIssueButton;
    private Button silenceButton;
    private Button doneButton;
    private Component copyStatus = Component.empty();
    private int scrollOffset;
    private int maxScroll;

    public DiagnosticScreen(Screen parent) {
        super(Component.translatable("screen.dglabcraft.diagnostics"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        super.init();

        int centerX = this.width / 2;
        int totalButtonWidth = BUTTON_WIDTH * 2 + BUTTON_GAP;
        int startX = centerX - totalButtonWidth / 2;
        int firstRowY = this.height - 54;
        int secondRowY = this.height - 30;

        this.regenerateQrButton = Button.builder(Component.translatable("button.dglabcraft.regenerate_qr"), button -> {
            FeedbackClient.getInstance().retry();
            minecraft.setScreen(new ConnectionScreen(this));
        }).bounds(startX, firstRowY, BUTTON_WIDTH, BUTTON_HEIGHT).build();
        this.addRenderableWidget(this.regenerateQrButton);

        this.copyIssueButton = Button.builder(Component.translatable("button.dglabcraft.copy_issue_info"), button -> {
            String report = buildIssueReport(FeedbackClient.getInstance().view());
            this.minecraft.keyboardHandler.setClipboard(report);
            this.copyStatus = Component.translatable("status.dglabcraft.issue_info_copied").withStyle(ChatFormatting.GREEN);
        }).bounds(startX + BUTTON_WIDTH + BUTTON_GAP, firstRowY, BUTTON_WIDTH, BUTTON_HEIGHT).build();
        this.addRenderableWidget(this.copyIssueButton);

        this.silenceButton = Button.builder(Component.translatable("button.dglabcraft.stop_feedback_now"), button -> {
            FeedbackClient.getInstance().silence();
        }).bounds(startX, secondRowY, BUTTON_WIDTH, BUTTON_HEIGHT).build();
        this.addRenderableWidget(this.silenceButton);

        this.doneButton = Button.builder(Component.translatable("button.dglabcraft.done"), button -> this.onClose())
            .bounds(startX + BUTTON_WIDTH + BUTTON_GAP, secondRowY, BUTTON_WIDTH, BUTTON_HEIGHT).build();
        this.addRenderableWidget(this.doneButton);
    }

    @Override
    public void render(GuiGraphics guiGraphics, int pMouseX, int pMouseY, float pPartialTick) {
        this.renderBackground(guiGraphics);

        var server = FeedbackClient.getInstance().view();
        int centerX = this.width / 2;
        int contentX = centerX - CONTENT_WIDTH / 2;
        int y = 20;

        guiGraphics.drawCenteredString(this.font, Component.translatable("screen.dglabcraft.diagnostics"), centerX, y, 0xFFFFFF);
        y += 18;
        guiGraphics.drawCenteredString(this.font, Component.translatable("message.dglabcraft.diagnostics_summary"), centerX, y, 0xAAAAAA);
        y += 20;
        if (!copyStatus.getString().isEmpty()) {
            guiGraphics.drawCenteredString(this.font, copyStatus, centerX, y, 0x55FF55);
        }
        y += 14;

        int viewportTop = y;
        int viewportBottom = DiagnosticLayout.viewportBottom(this.height);
        List<RenderLine> lines = buildRenderLines(server);
        int contentHeight = lines.stream().mapToInt(line -> line.height).sum();
        this.maxScroll = DiagnosticLayout.maxScroll(contentHeight, viewportTop, viewportBottom);
        clampScroll();

        int lineY = viewportTop - this.scrollOffset;
        for (RenderLine line : lines) {
            if (line.text != null && DiagnosticLayout.isLineFullyVisible(lineY, line.height, viewportTop, viewportBottom)) {
                guiGraphics.drawString(this.font, line.text, contentX, lineY, line.color, false);
            }
            lineY += line.height;
        }
        renderScrollBar(guiGraphics, contentX + CONTENT_WIDTH + 8, viewportTop, viewportBottom, contentHeight);

        this.regenerateQrButton.active = !server.isConnected();
        this.silenceButton.active = server.isConnected();

        super.render(guiGraphics, pMouseX, pMouseY, pPartialTick);
    }

    private List<Component> buildConnectionLines(FeedbackClient.View server) {
        List<Component> lines = new ArrayList<>();

        if (server.isConnected()) {
            lines.add(Component.translatable("diagnostic.dglabcraft.connection.connected"));
            lines.add(Component.translatable(server.connection().limits().a == 0 && server.connection().limits().b == 0
                    ? "connect.dglabcraft.device_hint" : "diagnostic.dglabcraft.connection.check_channels"));
        } else if (server.relay()) {
            lines.add(Component.translatable("connect.dglabcraft.state." + server.connection().state().name().toLowerCase(java.util.Locale.ROOT)));
            lines.add(Component.translatable("connect.dglabcraft.scan_hint"));
        } else if (server.isWaitingForAppBind()) {
            lines.add(Component.translatable("diagnostic.dglabcraft.connection.waiting_bind"));
            lines.add(Component.translatable("diagnostic.dglabcraft.connection.confirm_or_rescan"));
        } else if (server.isRunning()) {
            lines.add(Component.translatable("diagnostic.dglabcraft.connection.not_connected"));
            lines.add(Component.translatable("diagnostic.dglabcraft.connection.scan_same_lan"));
        } else {
            lines.add(Component.translatable("diagnostic.dglabcraft.connection.service_stopped"));
            lines.add(Component.translatable("diagnostic.dglabcraft.connection.check_port"));
        }

        return lines;
    }

    private List<Component> buildChannelLines(FeedbackClient.View server, String channel) {
        List<Component> lines = new ArrayList<>();
        boolean active = server.channel(channel).active();
        int intensity = server.channel(channel).intensity;
        Component detail = toPlainDetail(server.channel(channel).source, server.channel(channel).detail);

        if (!server.isConnected()) {
            lines.add(Component.translatable("diagnostic.dglabcraft.channel.disconnected"));
            return lines;
        }

        if (active) {
            lines.add(Component.translatable("diagnostic.dglabcraft.channel.active", channel));
            lines.add(Component.translatable("diagnostic.dglabcraft.channel.active_detail", intensity, detail));
            lines.add(Component.translatable("diagnostic.dglabcraft.channel.stop_hint"));
        } else {
            lines.add(Component.translatable("diagnostic.dglabcraft.channel.idle", channel));
            lines.add(Component.translatable("diagnostic.dglabcraft.channel.waiting_event"));
        }

        return lines;
    }

    private List<Component> buildRuntimeLines(FeedbackClient.View server) {
        List<Component> lines = new ArrayList<>();

        if (!server.isConnected()) {
            lines.add(Component.translatable("diagnostic.dglabcraft.runtime.none_disconnected"));
            lines.add(Component.translatable("diagnostic.dglabcraft.runtime.connect_first"));
            return lines;
        }

        if (server.output().synced) {
            lines.add(Component.translatable("diagnostic.dglabcraft.runtime.sync_active"));
            lines.add(Component.translatable("diagnostic.dglabcraft.runtime.current_source",
                toPlainDetail(server.output().a.source, server.output().a.detail)));
            lines.add(Component.translatable("diagnostic.dglabcraft.runtime.remaining", formatSeconds(server.output().a.remaining(server.now()))));
            return lines;
        }

        if (server.output().active()) {
            lines.add(Component.translatable("diagnostic.dglabcraft.runtime.active_effects"));
            lines.add(Component.translatable("diagnostic.dglabcraft.runtime.check_channels"));
        } else {
            lines.add(Component.translatable("diagnostic.dglabcraft.runtime.no_recent_effects"));
            lines.add(Component.translatable("diagnostic.dglabcraft.runtime.no_event_now"));
            lines.add(Component.translatable("diagnostic.dglabcraft.runtime.stop_if_device_continues"));
        }

        return lines;
    }

    private List<Component> buildDetailLines(FeedbackClient.View server) {
        List<Component> lines = new ArrayList<>();
        if (server.relay()) lines.add(Component.translatable("connect.dglabcraft.relay"));
        else lines.add(Component.translatable("diagnostic.dglabcraft.detail.address", server.host(), server.port()).withStyle(ChatFormatting.GRAY));
        lines.add(Component.translatable("diagnostic.dglabcraft.detail.service", statusKey(server.isRunning())).withStyle(ChatFormatting.GRAY));
        lines.add(Component.translatable("diagnostic.dglabcraft.detail.socket", statusKey(server.socket())).withStyle(ChatFormatting.GRAY));
        lines.add(Component.translatable("diagnostic.dglabcraft.detail.bind", bindStatus(server)).withStyle(ChatFormatting.GRAY));

        lines.add(Component.literal("A: status=" + server.output().a.status() + ", intensity=" + server.output().a.intensity
            + formatWaveformDetail(server, "A")).withStyle(ChatFormatting.GRAY));
        lines.add(Component.literal("B: status=" + server.output().b.status() + ", intensity=" + server.output().b.intensity
            + formatWaveformDetail(server, "B")).withStyle(ChatFormatting.GRAY));
        return lines;
    }

    private String buildIssueReport(FeedbackClient.View server) {
        IssueReportBuilder.EnvironmentInfo environment = new IssueReportBuilder.EnvironmentInfo(
            modVersion("dglabcraft"),
            SharedConstants.getCurrentVersion().getName(),
            "Forge",
            modVersion("forge"),
            System.getProperty("java.version", "unknown"),
            System.getProperty("os.name", "unknown"),
            System.getProperty("os.version", "unknown"),
            server.relay() ? "DG-LAB relay" : server.host(),
            server.port(),
            server.isRunning(),
            server.socket(),
            server.isConnected(),
            server.isWaitingForAppBind(),
            ModConfig.SYNC_CHANNELS.get(),
            ModConfig.HUD_ENABLED.get(),
            null,
            null
        );

        return IssueReportBuilder.build(
            environment,
            channelInfo(server, "A", server.output().a.status(), server.output().a.intensity),
            channelInfo(server, "B", server.output().b.status(), server.output().b.intensity),
            new IssueReportBuilder.RuntimeInfo(
                server.output().synced,
                server.output().synced ? server.output().a.source.name() : "NONE",
                server.output().synced ? server.output().a.detail : "",
                server.output().synced ? server.output().a.wave : "",
                server.output().synced ? server.output().a.remaining(server.now()) : 0
            )
        );
    }

    private IssueReportBuilder.ChannelInfo channelInfo(FeedbackClient.View server, String channel, String status, int intensity) {
        return new IssueReportBuilder.ChannelInfo(
            channel,
            status,
            intensity,
            server.channel(channel).active(),
            server.channel(channel).source.name(),
            server.channel(channel).detail,
            server.channel(channel).wave,
            server.channel(channel).remaining(server.now())
        );
    }

    private String modVersion(String modId) {
        return ModList.get().getModContainerById(modId)
            .map(container -> container.getModInfo().getVersion().toString())
            .orElse("unknown");
    }

    private Component statusKey(boolean enabled) {
        return Component.translatable(enabled ? "status.dglabcraft.started" : "status.dglabcraft.stopped");
    }

    private Component bindStatus(FeedbackClient.View server) {
        if (server.isConnected()) {
            return Component.translatable("status.dglabcraft.completed");
        }
        if (server.isWaitingForAppBind()) {
            return Component.translatable("status.dglabcraft.waiting_confirmation");
        }
        return Component.translatable("status.dglabcraft.incomplete");
    }

    private String formatWaveformDetail(FeedbackClient.View server, String channel) {
        String waveform = server.channel(channel).wave;
        long remainingMillis = server.channel(channel).remaining(server.now());
        if (waveform == null || waveform.isBlank()) {
            return "";
        }
        return ", waveform=" + waveform + ", remaining=" + formatSeconds(remainingMillis);
    }

    private List<RenderLine> buildRenderLines(FeedbackClient.View server) {
        List<RenderLine> lines = new ArrayList<>();
        addSection(lines, Component.translatable("section.dglabcraft.connection_status"), buildConnectionLines(server));
        addSection(lines, Component.translatable("section.dglabcraft.channel_status", "A"), buildChannelLines(server, "A"));
        addSection(lines, Component.translatable("section.dglabcraft.channel_status", "B"), buildChannelLines(server, "B"));
        addSection(lines, Component.translatable("section.dglabcraft.runtime_summary"), buildRuntimeLines(server));
        addSection(lines, Component.translatable("section.dglabcraft.details"), buildDetailLines(server));
        return lines;
    }

    private void addSection(List<RenderLine> renderLines, Component title, List<Component> lines) {
        renderLines.add(new RenderLine(title.getVisualOrderText(), 0xFFFFFF, TITLE_HEIGHT));
        for (Component line : lines) {
            List<FormattedCharSequence> wrapped = this.font.split(line, CONTENT_WIDTH);
            for (FormattedCharSequence textLine : wrapped) {
                renderLines.add(new RenderLine(textLine, 0xD0D0D0, LINE_HEIGHT));
            }
        }
        renderLines.add(new RenderLine(null, 0, SECTION_GAP));
    }

    private void renderScrollBar(GuiGraphics guiGraphics, int x, int top, int bottom, int contentHeight) {
        int viewportHeight = bottom - top;
        if (this.maxScroll <= 0 || viewportHeight <= 0) {
            return;
        }

        guiGraphics.fill(x, top, x + 4, bottom, 0x66000000);
        int thumbHeight = Math.max(18, viewportHeight * viewportHeight / Math.max(viewportHeight, contentHeight));
        int thumbTop = top + (viewportHeight - thumbHeight) * this.scrollOffset / this.maxScroll;
        guiGraphics.fill(x, thumbTop, x + 4, thumbTop + thumbHeight, 0xFFAAAAAA);
    }

    private void clampScroll() {
        this.scrollOffset = DiagnosticLayout.clampScroll(this.scrollOffset, this.maxScroll);
    }

    @Override
    public boolean mouseScrolled(double pMouseX, double pMouseY, double pDelta) {
        if (this.maxScroll > 0) {
            this.scrollOffset = DiagnosticLayout.scrollByWheel(this.scrollOffset, pDelta, this.maxScroll);
            return true;
        }
        return super.mouseScrolled(pMouseX, pMouseY, pDelta);
    }

    private Component toPlainDetail(com.lumoren.dglabcraft.feedback.Effect.Source source, String detail) {
        return switch (source) {
            case DAMAGE -> switch (normalize(detail)) {
                case "lava" -> Component.translatable("effect.dglabcraft.damage.lava");
                case "onfire" -> Component.translatable("effect.dglabcraft.damage.onfire");
                case "infire" -> Component.translatable("effect.dglabcraft.damage.infire");
                case "hotfloor" -> Component.translatable("effect.dglabcraft.damage.hotfloor");
                case "drown" -> Component.translatable("effect.dglabcraft.damage.drown");
                case "freeze" -> Component.translatable("effect.dglabcraft.damage.freeze");
                case "fall" -> Component.translatable("effect.dglabcraft.damage.fall");
                case "mob", "mob_attack" -> Component.translatable("effect.dglabcraft.damage.mob_attack");
                case "player", "player_attack" -> Component.translatable("effect.dglabcraft.damage.player_attack");
                case "explosion", "explosion.player" -> Component.translatable("effect.dglabcraft.damage.explosion");
                default -> Component.translatable("effect.dglabcraft.damage.default");
            };
            case HEARTBEAT -> Component.translatable("effect.dglabcraft.heartbeat.low_health");
            case ENVIRONMENT -> switch (normalize(detail)) {
                case "nether" -> Component.translatable("effect.dglabcraft.environment.nether");
                case "end" -> Component.translatable("effect.dglabcraft.environment.end");
                case "portal" -> Component.translatable("effect.dglabcraft.environment.portal");
                case "powder_snow" -> Component.translatable("effect.dglabcraft.environment.powder_snow");
                default -> Component.translatable("effect.dglabcraft.environment.default");
            };
            case NONE -> Component.translatable("effect.dglabcraft.none");
        };
    }

    private String normalize(String value) {
        return value == null ? "" : value.toLowerCase(java.util.Locale.ROOT);
    }

    private String formatSeconds(long millis) {
        long seconds = Math.max(1L, (millis + 999L) / 1000L);
        return Component.translatable("duration.dglabcraft.seconds", seconds).getString();
    }

    @Override
    public boolean isPauseScreen() {
        return true;
    }

    @Override
    public void onClose() {
        this.minecraft.setScreen(this.parent);
    }

    private static final class RenderLine {
        private final FormattedCharSequence text;
        private final int color;
        private final int height;

        private RenderLine(FormattedCharSequence text, int color, int height) {
            this.text = text;
            this.color = color;
            this.height = height;
        }
    }
}
