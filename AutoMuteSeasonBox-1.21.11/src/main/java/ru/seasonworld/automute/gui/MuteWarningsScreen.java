package ru.seasonworld.automute.gui;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;
import ru.seasonworld.automute.AutoMuteClient;
import ru.seasonworld.automute.rules.RulePreset;
import ru.seasonworld.automute.warning.WarningEntry;

import java.util.List;

public class MuteWarningsScreen extends Screen {
    private static final int CARD_BG = 0xF0181B15;
    private static final int CARD_BORDER = 0xFF424E31;
    private static final int FIELD_BG = 0xFF21261C;
    private static final int FIELD_BORDER = 0xFF333C29;
    private static final int BTN_CONFIRM_BG = 0xFF5D8A2E;
    private static final int BTN_CONFIRM_HOVER = 0xFF6FA337;
    private static final int BTN_NEUTRAL_BG = 0xFF282E22;
    private static final int BTN_NEUTRAL_HOVER = 0xFF363E2E;

    private int presetIndex = 0;
    private long lastSyncedWarningId = -1L;

    public MuteWarningsScreen() {
        super(Text.literal("Варнинги на мут"));
    }

    @Override
    protected void init() {
        syncPresetWithActiveWarning();
        rebuildWidgets();
    }

    private void syncPresetWithActiveWarning() {
        WarningEntry active = AutoMuteClient.WARNING_MANAGER.getActiveWarning();
        if (active == null) {
            lastSyncedWarningId = -1L;
            return;
        }
        if (active.id() != lastSyncedWarningId) {
            lastSyncedWarningId = active.id();
            presetIndex = 0;
            List<RulePreset> presets = RulePreset.ALL_PRESETS;
            for (int i = 0; i < presets.size(); i++) {
                if (presets.get(i).code().equalsIgnoreCase(active.ruleCode())) {
                    presetIndex = i;
                    break;
                }
            }
        }
    }

    private void rebuildWidgets() {
        this.clearChildren();
        syncPresetWithActiveWarning();

        WarningEntry active = AutoMuteClient.WARNING_MANAGER.getActiveWarning();
        int panelWidth = Math.min(390, this.width - 24);
        int panelHeight = 206;
        int left = (this.width - panelWidth) / 2;
        int top = (this.height - panelHeight) / 2;

        if (active == null) {
            this.addDrawableChild(ButtonWidget.builder(Text.literal("Закрыть"), btn -> this.close())
                    .dimensions(left + panelWidth / 2 - 50, top + panelHeight - 32, 100, 20)
                    .build());
            return;
        }

        RulePreset currentPreset = RulePreset.ALL_PRESETS.get(presetIndex);
        int innerX = left + 14;
        int innerW = panelWidth - 28;
        int selectorY = top + 122;

        this.addDrawableChild(ButtonWidget.builder(Text.literal("<"), btn -> {
            int size = RulePreset.ALL_PRESETS.size();
            presetIndex = (presetIndex - 1 + size) % size;
            rebuildWidgets();
        }).dimensions(innerX, selectorY, 20, 20).build());

        this.addDrawableChild(ButtonWidget.builder(Text.literal(currentPreset.displayLabel()), btn -> {
            presetIndex = (presetIndex + 1) % RulePreset.ALL_PRESETS.size();
            rebuildWidgets();
        }).dimensions(innerX + 24, selectorY, innerW - 48, 20).build());

        this.addDrawableChild(ButtonWidget.builder(Text.literal(">"), btn -> {
            presetIndex = (presetIndex + 1) % RulePreset.ALL_PRESETS.size();
            rebuildWidgets();
        }).dimensions(innerX + innerW - 20, selectorY, 20, 20).build());

        int actionY = top + 148;
        int halfW = (innerW - 8) / 2;

        String confirmLabel = active.warnFirst() ? "Отправить варн (1.14)" : "Подтвердить мут";
        this.addDrawableChild(ButtonWidget.builder(Text.literal(confirmLabel), btn -> {
            RulePreset chosen = RulePreset.ALL_PRESETS.get(presetIndex);
            AutoMuteClient.WARNING_MANAGER.executeMute(active, chosen.code(), chosen.duration(), true);
            if (AutoMuteClient.WARNING_MANAGER.count() == 0) {
                this.close();
            } else {
                rebuildWidgets();
            }
        }).dimensions(innerX, actionY, halfW, 20).build());

        this.addDrawableChild(ButtonWidget.builder(Text.literal("Пропустить"), btn -> {
            AutoMuteClient.WARNING_MANAGER.skipActive();
            if (AutoMuteClient.WARNING_MANAGER.count() == 0) {
                this.close();
            } else {
                rebuildWidgets();
            }
        }).dimensions(innerX + halfW + 8, actionY, halfW, 20).build());

        int bottomY = top + 174;
        String keyName = AutoMuteClient.getBoundKeyShortName();
        this.addDrawableChild(ButtonWidget.builder(Text.literal("Клавиша меню: " + keyName), btn -> {
            MinecraftClient.getInstance().setScreen(new net.minecraft.client.gui.screen.option.ControlsOptionsScreen(
                    this, MinecraftClient.getInstance().options
            ));
        }).dimensions(innerX, bottomY, halfW, 20).build());

        this.addDrawableChild(ButtonWidget.builder(Text.literal("Закрыть"), btn -> this.close())
                .dimensions(innerX + halfW + 8, bottomY, halfW, 20).build());
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        context.fill(0, 0, this.width, this.height, 0x88000000);

        syncPresetWithActiveWarning();
        WarningEntry active = AutoMuteClient.WARNING_MANAGER.getActiveWarning();
        int total = AutoMuteClient.WARNING_MANAGER.count();

        int panelWidth = Math.min(390, this.width - 24);
        int panelHeight = 206;
        int left = (this.width - panelWidth) / 2;
        int top = (this.height - panelHeight) / 2;

        context.fill(left, top, left + panelWidth, top + panelHeight, CARD_BG);
        HudNotificationRenderer.drawBorder(context, left, top, panelWidth, panelHeight, CARD_BORDER);

        String headerTitle = "Варнинги на мут";
        context.drawCenteredTextWithShadow(this.textRenderer, headerTitle, left + panelWidth / 2, top + 11, 0xFF9CCC65);

        if (active == null) {
            context.drawCenteredTextWithShadow(this.textRenderer, "Активных варнингов нет", left + panelWidth / 2, top + 64, 0xFFB8C0B0);
            super.render(context, mouseX, mouseY, delta);
            return;
        }

        String counterText = "Варнинг 1 из " + total;
        context.drawCenteredTextWithShadow(this.textRenderer, counterText, left + panelWidth / 2, top + 25, 0xFFC5CEB8);

        int fieldX = left + 14;
        int fieldW = panelWidth - 28;
        int fieldH = 18;

        int y1 = top + 42;
        drawInfoRow(context, fieldX, y1, fieldW, fieldH, "Нарушитель:", active.player(), 0xFFFFFFFF);

        int y2 = top + 65;
        drawInfoRow(context, fieldX, y2, fieldW, fieldH, "Триггер:", active.trigger(), 0xFFFFB74D);

        int y3 = top + 88;
        String trimmedChat = this.textRenderer.trimToWidth(active.rawChatLine(), fieldW - 44);
        drawInfoRow(context, fieldX, y3, fieldW, fieldH, "Чат:", trimmedChat, 0xFFDDE3D5);

        for (var drawable : this.children()) {
            if (drawable instanceof ButtonWidget btn) {
                String label = btn.getMessage().getString();
                boolean hovered = btn.isHovered();
                int bg = BTN_NEUTRAL_BG;
                int border = FIELD_BORDER;
                int textColor = 0xFFE6ECE0;

                if (label.startsWith("Подтвердить") || label.startsWith("Отправить варн")) {
                    bg = hovered ? BTN_CONFIRM_HOVER : BTN_CONFIRM_BG;
                    border = 0xFF8BC34A;
                    textColor = 0xFFFFFFFF;
                } else if (label.startsWith("Причина:")) {
                    bg = hovered ? 0xFF2F3827 : 0xFF23291E;
                    border = 0xFF55663E;
                    textColor = 0xFFDCE775;
                } else if (hovered) {
                    bg = BTN_NEUTRAL_HOVER;
                }

                context.fill(btn.getX(), btn.getY(), btn.getX() + btn.getWidth(), btn.getY() + btn.getHeight(), bg);
                HudNotificationRenderer.drawBorder(context, btn.getX(), btn.getY(), btn.getWidth(), btn.getHeight(), border);
                context.drawCenteredTextWithShadow(
                        this.textRenderer,
                        this.textRenderer.trimToWidth(label, btn.getWidth() - 8),
                        btn.getX() + btn.getWidth() / 2,
                        btn.getY() + (btn.getHeight() - 8) / 2,
                        textColor
                );
            }
        }
    }

    private void drawInfoRow(DrawContext context, int x, int y, int w, int h, String label, String value, int valueColor) {
        context.fill(x, y, x + w, y + h, FIELD_BG);
        HudNotificationRenderer.drawBorder(context, x, y, w, h, FIELD_BORDER);

        int textY = y + (h - 8) / 2;
        int curX = x + 8;

        context.drawTextWithShadow(this.textRenderer, label, curX, textY, 0xFFA5B09A);
        curX += this.textRenderer.getWidth(label) + 6;

        String clippedValue = this.textRenderer.trimToWidth(value, x + w - curX - 8);
        context.drawTextWithShadow(this.textRenderer, clippedValue, curX, textY, valueColor);
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
