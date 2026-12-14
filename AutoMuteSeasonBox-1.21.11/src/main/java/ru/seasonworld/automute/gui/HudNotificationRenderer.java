package ru.seasonworld.automute.gui;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.RenderTickCounter;
import ru.seasonworld.automute.AutoMuteClient;
import ru.seasonworld.automute.warning.WarningEntry;

public class HudNotificationRenderer {
    public static final int PANEL_BG = 0xD91A1D17;
    public static final int PANEL_BORDER = 0xFF3E4A2E;
    public static final int ACCENT_GREEN = 0xFF7CB342;
    public static final int ACCENT_GOLD = 0xFFFFB74D;
    public static final int TEXT_PRIMARY = 0xFFF3F5EF;
    public static final int TEXT_MUTED = 0xFFB8C0B0;

    public static void render(DrawContext context, RenderTickCounter tickCounter) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player == null || client.options.hudHidden) return;
        if (!AutoMuteClient.CONFIG.enabled) return;

        if (client.currentScreen instanceof MuteWarningsScreen) return;

        WarningEntry active = AutoMuteClient.WARNING_MANAGER.getActiveWarning();
        if (active == null) return;

        int totalWarnings = AutoMuteClient.WARNING_MANAGER.count();
        String keyLabel = AutoMuteClient.getBoundKeyShortName();

        TextRenderer tr = client.textRenderer;
        int screenWidth = client.getWindow().getScaledWidth();

        String line1Left = "AutoMute";
        String line1Right = " • " + active.player();
        String line2Prefix = "Триггер: ";
        String line2Value = active.trigger() + " [" + active.ruleCode() + "]";
        String line3 = "Бинд [" + keyLabel + "] • Варнингов: " + totalWarnings;

        int w1 = tr.getWidth(line1Left + line1Right);
        int w2 = tr.getWidth(line2Prefix + line2Value);
        int w3 = tr.getWidth(line3);
        int contentWidth = Math.max(w1, Math.max(w2, w3));

        int padX = 10;
        int padY = 7;
        int boxWidth = contentWidth + padX * 2 + 4;
        int boxHeight = 36 + padY;

        int x = screenWidth - boxWidth - 8;
        int y = 8;

        context.fill(x, y, x + boxWidth, y + boxHeight, PANEL_BG);
        context.fill(x, y, x + 3, y + boxHeight, ACCENT_GREEN);
        drawBorder(context, x, y, boxWidth, boxHeight, PANEL_BORDER);

        int textX = x + padX + 2;
        int textY = y + 6;

        context.drawText(tr, line1Left, textX, textY, ACCENT_GREEN, true);
        context.drawText(tr, line1Right, textX + tr.getWidth(line1Left), textY, TEXT_PRIMARY, true);

        int line2Y = textY + 10;
        context.drawText(tr, line2Prefix, textX, line2Y, TEXT_MUTED, true);
        context.drawText(tr, line2Value, textX + tr.getWidth(line2Prefix), line2Y, ACCENT_GOLD, true);

        int line3Y = line2Y + 10;
        context.drawText(tr, line3, textX, line3Y, TEXT_MUTED, true);
    }

    public static void drawBorder(DrawContext context, int x, int y, int width, int height, int color) {
        context.fill(x, y, x + width, y + 1, color);
        context.fill(x, y + height - 1, x + width, y + height, color);
        context.fill(x, y, x + 1, y + height, color);
        context.fill(x + width - 1, y, x + width, y + height, color);
    }
}
