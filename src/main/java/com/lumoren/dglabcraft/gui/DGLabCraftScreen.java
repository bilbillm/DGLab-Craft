package com.lumoren.dglabcraft.gui;

import com.lumoren.dglabcraft.config.ModConfig;
import com.lumoren.dglabcraft.config.FeedbackSettings;
import com.lumoren.dglabcraft.feedback.Effect;
import com.lumoren.dglabcraft.network.FeedbackClient;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.ContainerObjectSelectionList;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.narration.NarratableEntry;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * DGLab Craft 设置界面 - 使用原版 ContainerObjectSelectionList
 */
public class DGLabCraftScreen extends Screen {

    private final Screen parent;
    private SettingsList list;
    private Button doneButton;
    private Button resetButton;
    // 实时更新标签
    private SettingsList.LabelEntry appStrengthLabel;
    private SettingsList.LabelEntry effectiveStrengthLabel;
    private SettingsList.LabelEntry heartbeatThresholdLabel;
    // 上一次的值，用于检测变化
    private int lastAppStrengthA = -1;
    private int lastAppStrengthB = -1;
    private int lastPercentage = -1;
    private int lastHeartbeatThreshold = -1;
    private boolean lastConnected = false;

    public DGLabCraftScreen(Screen parent) {
        super(Component.translatable("screen.dglabcraft.strength_settings"));
        this.parent = parent;
    }

    private static Component t(String key, Object... args) {
        return Component.translatable(key, args);
    }

    private static Component setting(String key) {
        return t(key).copy().append(": ");
    }

    private static Component onOff(boolean value) {
        return t(value ? "status.dglabcraft.on" : "status.dglabcraft.off");
    }

    private static Component syncButtonText(boolean value) {
        return t("button.dglabcraft.sync_channels", onOff(value));
    }

    private static Component appStrengthDisconnectedText() {
        return t("label.dglabcraft.app_strength.disconnected");
    }

    private static Component effectiveStrengthDisconnectedText() {
        return t("label.dglabcraft.effective_strength.disconnected");
    }

    private static Component appStrengthText(int strengthA, int strengthB) {
        return t("label.dglabcraft.app_strength", strengthA, strengthB);
    }

    private static Component effectiveStrengthText(int strengthA, int strengthB) {
        return t("label.dglabcraft.effective_strength", strengthA, strengthB);
    }

    private static Component heartbeatTriggerText(int health) {
        return t("label.dglabcraft.heartbeat_trigger", health);
    }

    @Override
    protected void init() {
        super.init();

        // 创建滚动列表
        this.list = new SettingsList(this.minecraft, this.width, this.height, 32, this.height - 32, 25);
        this.addWidget(this.list);

        // 构建设置项
        buildSettings();

        // 底部按钮
        int buttonWidth = 100;
        int buttonHeight = 20;
        int bottomY = this.height - 30;
        int centerX = this.width / 2;

        // 完成按钮 - 居中偏左
        this.doneButton = Button.builder(t("button.dglabcraft.done"), button -> this.onClose())
            .bounds(centerX - buttonWidth - 5, bottomY, buttonWidth, buttonHeight).build();
        this.addRenderableWidget(doneButton);

        // 重置按钮 - 居中偏右
        this.resetButton = Button.builder(t("button.dglabcraft.reset_defaults"), button -> resetToDefaults())
            .bounds(centerX + 5, bottomY, buttonWidth, buttonHeight).build();
        this.addRenderableWidget(resetButton);
    }

    /**
     * 构建所有设置项
     */
    private void buildSettings() {
        // ===== 通用与心跳设置 =====
        this.list.addEntry(new SettingsList.HeaderEntry(t("header.dglabcraft.general_heartbeat")));

        // 手机APP强度上限（只读显示）
        var ws = FeedbackClient.getInstance().connection();
        boolean isConnected = ws.connected();
        if (!isConnected) {
            this.appStrengthLabel = new SettingsList.LabelEntry(appStrengthDisconnectedText());
            this.effectiveStrengthLabel = new SettingsList.LabelEntry(effectiveStrengthDisconnectedText());
        } else {
            int appMaxStrengthA = ws.limits().a;
            int appMaxStrengthB = ws.limits().b;
            this.appStrengthLabel = new SettingsList.LabelEntry(appStrengthText(appMaxStrengthA, appMaxStrengthB));

            // 全局强度上限百分比 + 实际强度上限
            int effectiveMaxA = ModConfig.getEffectiveMaxIntensity(appMaxStrengthA);
            int effectiveMaxB = ModConfig.getEffectiveMaxIntensity(appMaxStrengthB);
            this.effectiveStrengthLabel = new SettingsList.LabelEntry(effectiveStrengthText(effectiveMaxA, effectiveMaxB));
        }
        this.list.addEntry(this.appStrengthLabel);
        this.list.addEntry(this.effectiveStrengthLabel);

        // 记录初始状态
        this.lastConnected = isConnected;
        this.lastPercentage = ModConfig.MAX_INTENSITY_PERCENTAGE.get().intValue();
        if (isConnected) {
            this.lastAppStrengthA = ws.limits().a;
            this.lastAppStrengthB = ws.limits().b;
        }

        // 全局强度上限百分比滑块
        int percentage = ModConfig.MAX_INTENSITY_PERCENTAGE.get().intValue();
        Slider percentageSlider = new Slider(
            0, 0, 190, 20, setting("setting.dglabcraft.max_intensity_percentage"),
            0, 100, percentage, 1.0, "%", value -> {
                ModConfig.MAX_INTENSITY_PERCENTAGE.set((double) value);
                ModConfig.save();
            }
        );

        // A/B通道同步
        Button syncButton = Button.builder(
            syncButtonText(ModConfig.SYNC_CHANNELS.get()),
            (button) -> {
                boolean newValue = !ModConfig.SYNC_CHANNELS.get();
                ModConfig.SYNC_CHANNELS.set(newValue);
                ModConfig.save();
                button.setMessage(syncButtonText(newValue));
            }
        ).bounds(0, 0, 190, 20).build();

        this.list.addEntry(new SettingsList.RowEntry(percentageSlider, syncButton));

        // 心跳阈值 + 心跳倍率
        Slider thresholdSlider = new Slider(
            0, 0, 190, 20, setting("setting.dglabcraft.heartbeat_threshold"),
            0, 100, ModConfig.HEARTBEAT_THRESHOLD.get(), 1.0, "%", value -> {
                ModConfig.HEARTBEAT_THRESHOLD.set(value);
                ModConfig.save();
            }
        );

        // 心跳触发阈值显示
        float maxHealth = minecraft.player == null ? 20 : minecraft.player.getMaxHealth();
        int thresholdPercent = ModConfig.HEARTBEAT_THRESHOLD.get().intValue();
        int triggerHealth = Effect.threshold(maxHealth, thresholdPercent);
        this.heartbeatThresholdLabel = new SettingsList.LabelEntry(heartbeatTriggerText(triggerHealth));

        Slider heartbeatSlider = new Slider(
            0, 0, 190, 20, setting("setting.dglabcraft.heartbeat_multiplier"),
            0, 5.0, ModConfig.HEARTBEAT_MULTIPLIER.get(), 0.1, "x", value -> {
                ModConfig.HEARTBEAT_MULTIPLIER.set(value);
                ModConfig.save();
            }
        );

        this.list.addEntry(new SettingsList.RowEntry(thresholdSlider, heartbeatSlider));
        this.list.addEntry(this.heartbeatThresholdLabel);

        for (var group : FeedbackSettings.GROUPS) {
            list.addEntry(new SettingsList.HeaderEntry(t("header.dglabcraft." + group.name())));
            var entries = group.entries();
            for (int i = 0; i < entries.size(); i += 2) {
                var left = slider(entries.get(i), group.percent());
                var right = i + 1 < entries.size() ? slider(entries.get(i + 1), group.percent()) : null;
                list.addEntry(new SettingsList.RowEntry(left, right));
            }
        }
    }

    private Slider slider(FeedbackSettings.Setting entry, boolean percent) {
        return new Slider(0, 0, 190, 20, setting("setting.dglabcraft." + entry.label()),
                0, percent ? 100 : 5, entry.value().get(), percent ? 1 : 0.1, percent ? "%" : "x", value -> {
                    entry.value().set(value);
                    ModConfig.save();
                });
    }

    private void resetToDefaults() {
        FeedbackSettings.reset();
        ModConfig.save();
        this.rebuildWidgets();
    }

    @Override
    public void render(GuiGraphics guiGraphics, int pMouseX, int pMouseY, float pPartialTick) {
        this.renderBackground(guiGraphics);

        // 渲染列表（原版泥土背景、阴影、滚动条由列表自动处理）
        this.list.render(guiGraphics, pMouseX, pMouseY, pPartialTick);

        // 渲染标题
        guiGraphics.drawCenteredString(this.font, t("screen.dglabcraft.strength_settings"), this.width / 2, 20, 0xFFFFFF);

        // 渲染底部按钮
        super.render(guiGraphics, pMouseX, pMouseY, pPartialTick);
    }

    /**
     * 更新强度上限标签（实时检测变化）
     */
    @Override public void tick() {
        super.tick();
        var ws = FeedbackClient.getInstance().connection();
        boolean isConnected = ws.connected();

        int percentage = ModConfig.MAX_INTENSITY_PERCENTAGE.get().intValue();
        int a = ws.limits().a, b = ws.limits().b;
        if (isConnected != lastConnected || a != lastAppStrengthA || b != lastAppStrengthB || percentage != lastPercentage) {
            lastConnected = isConnected;
            lastAppStrengthA = a;
            lastAppStrengthB = b;
            lastPercentage = percentage;
            appStrengthLabel.setText(isConnected ? appStrengthText(a, b) : appStrengthDisconnectedText());
            effectiveStrengthLabel.setText(isConnected ? effectiveStrengthText(ModConfig.getEffectiveMaxIntensity(a),
                    ModConfig.getEffectiveMaxIntensity(b)) : effectiveStrengthDisconnectedText());
        }

        // 检测心跳阈值变化
        int currentThresholdPercent = ModConfig.HEARTBEAT_THRESHOLD.get().intValue();
        float maxHealth = minecraft.player == null ? 20 : minecraft.player.getMaxHealth();
        int triggerHealth = Effect.threshold(maxHealth, currentThresholdPercent);
        if (triggerHealth != this.lastHeartbeatThreshold) {
            this.lastHeartbeatThreshold = triggerHealth;
            this.heartbeatThresholdLabel.setText(heartbeatTriggerText(triggerHealth));
        }
    }

    @Override
    public boolean isPauseScreen() {
        return true;
    }

    @Override
    public void onClose() {
        commitAllSliders();
        this.minecraft.setScreen(this.parent);
    }

    private void commitAllSliders() {
        if (this.list == null) {
            return;
        }

        for (SettingsList.Entry entry : this.list.children()) {
            for (GuiEventListener child : entry.children()) {
                if (child instanceof Slider slider) {
                    slider.commitCurrentValue();
                }
            }
        }
    }

    // ========== 内部类：滚动列表 ==========

    /**
     * 设置列表 - 继承自 ContainerObjectSelectionList
     */
    static class SettingsList extends ContainerObjectSelectionList<SettingsList.Entry> {

        public SettingsList(net.minecraft.client.Minecraft minecraft, int width, int height, int top, int bottom, int itemHeight) {
            super(minecraft, width, height, top, bottom, itemHeight);
            this.setRenderBackground(true);
            this.setRenderTopAndBottom(true);
        }

        @Override
        protected int getScrollbarPosition() {
            return this.width - 10;
        }

        @Override
        public int getRowWidth() {
            return Math.min(400, this.width - 24);
        }

        @Override
        protected boolean isSelectedItem(int pIndex) {
            return false;
        }

        /**
         * 公开的添加条目方法
         */
        public int addEntry(Entry entry) {
            return super.addEntry(entry);
        }

        // ========== SettingsList 的内部类 ==========

        /**
         * 设置项基类
         */
        abstract static class Entry extends ContainerObjectSelectionList.Entry<SettingsList.Entry> {
            protected final net.minecraft.client.Minecraft minecraft;

            protected Entry() {
                this.minecraft = net.minecraft.client.Minecraft.getInstance();
            }
        }

        /**
         * 标题条目 - 用于显示分类标题
         */
        static class HeaderEntry extends Entry {
            private final Component title;

            public HeaderEntry(Component title) {
                super();
                this.title = title;
            }

            @Override
            public void render(GuiGraphics guiGraphics, int entryIdx, int top, int left, int entryWidth, int entryHeight, int mouseX, int mouseY, boolean isHovered, float partialTick) {
                // 渲染深色背景条
                guiGraphics.fill(left + 10, top, left + entryWidth - 10, top + entryHeight, 0x4D000000);

                // 渲染居中标题文本（带阴影）
                int textWidth = this.minecraft.font.width(this.title);
                guiGraphics.drawString(this.minecraft.font, this.title, left + (entryWidth - textWidth) / 2, top + 7, 0xFFFFFFFF);
            }

            @Override
            public List<? extends GuiEventListener> children() {
                return List.of();
            }

            @Override
            public List<? extends NarratableEntry> narratables() {
                return List.of();
            }
        }

        /**
         * 标签条目 - 用于显示只读文本（支持动态更新）
         */
        static class LabelEntry extends Entry {
            private Component text;

            public LabelEntry(Component text) {
                super();
                this.text = text;
            }

            public void setText(Component text) {
                this.text = text;
            }

            public Component getText() {
                return this.text;
            }

            @Override
            public void render(GuiGraphics guiGraphics, int entryIdx, int top, int left, int entryWidth, int entryHeight, int mouseX, int mouseY, boolean isHovered, float partialTick) {
                // 渲染标签文本
                guiGraphics.drawString(
                    net.minecraft.client.Minecraft.getInstance().font,
                    text,
                    left + 15,
                    top + 5,
                    0xFFFFFF);
            }

            @Override
            public List<? extends NarratableEntry> narratables() {
                return List.of();
            }

            @Override
            public List<? extends GuiEventListener> children() {
                return List.of();
            }
        }

        /**
         * 行条目 - 用于显示设置项，支持双列两个 Widget
         */
        static class RowEntry extends Entry {
            private final AbstractWidget leftWidget;
            private final AbstractWidget rightWidget;
            private final List<AbstractWidget> widgets;

            public RowEntry(AbstractWidget left, AbstractWidget right) {
                super();
                this.leftWidget = left;
                this.rightWidget = right;
                this.widgets = new ArrayList<>();
                if (leftWidget != null) widgets.add(leftWidget);
                if (rightWidget != null) widgets.add(rightWidget);
            }

            @Override
            public void render(GuiGraphics guiGraphics, int entryIdx, int top, int left, int entryWidth, int entryHeight, int mouseX, int mouseY, boolean isHovered, float partialTick) {
                int gap = 15;
                int widgetWidth = (entryWidth - gap - 20) / 2;

                // 渲染左侧 Widget
                if (leftWidget != null) {
                    leftWidget.setX(left + 10);
                    leftWidget.setY(top + 2);
                    leftWidget.setWidth(widgetWidth);
                    leftWidget.render(guiGraphics, mouseX, mouseY, partialTick);
                }

                // 渲染右侧 Widget
                if (rightWidget != null) {
                    rightWidget.setX(left + 10 + widgetWidth + gap);
                    rightWidget.setY(top + 2);
                    rightWidget.setWidth(widgetWidth);
                    rightWidget.render(guiGraphics, mouseX, mouseY, partialTick);
                }
            }

            @Override
            public List<? extends GuiEventListener> children() {
                return widgets;
            }

            @Override
            public List<? extends NarratableEntry> narratables() {
                return widgets;
            }
        }
    }
}
