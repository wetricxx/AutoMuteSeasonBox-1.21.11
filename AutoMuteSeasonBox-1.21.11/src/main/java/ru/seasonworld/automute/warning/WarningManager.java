package ru.seasonworld.automute.warning;

import net.minecraft.client.MinecraftClient;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import ru.seasonworld.automute.AutoMuteClient;
import ru.seasonworld.automute.config.ModConfig;
import ru.seasonworld.automute.rules.RuleViolation;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.concurrent.atomic.AtomicLong;

public class WarningManager {
    private static final AtomicLong ID_SEQ = new AtomicLong(1);
    private final Deque<WarningEntry> queue = new ArrayDeque<>();
    private long lastAutoSendMs = 0L;

    public synchronized void addWarning(String player, String rawChatLine, RuleViolation violation, ModConfig config) {
        WarningEntry entry = new WarningEntry(
                ID_SEQ.getAndIncrement(),
                player,
                violation.matchedTrigger(),
                violation.ruleCode(),
                violation.ruleTitle(),
                violation.muteDuration(),
                rawChatLine,
                violation.warnFirst(),
                System.currentTimeMillis()
        );

        queue.addLast(entry);
        while (queue.size() > config.maxQueuedWarnings) {
            queue.pollFirst();
        }

        if (config.actionMode == ModConfig.ActionMode.AUTO && !violation.warnFirst()) {
            long now = System.currentTimeMillis();
            if (now - lastAutoSendMs >= config.autoSendCooldownMs) {
                lastAutoSendMs = now;
                executeMute(entry, entry.ruleCode(), entry.muteDuration(), false);
                queue.remove(entry);
            }
        }
    }

    public synchronized WarningEntry getActiveWarning() {
        return queue.peekFirst();
    }

    public synchronized List<WarningEntry> getAllWarnings() {
        return new ArrayList<>(queue);
    }

    public synchronized int count() {
        return queue.size();
    }

    public synchronized void skipActive() {
        queue.pollFirst();
    }

    public synchronized void removeById(long id) {
        queue.removeIf(item -> item.id() == id);
    }

    public synchronized void clearAll() {
        queue.clear();
    }

    public void executeMute(WarningEntry entry, String chosenRuleCode, String chosenDuration, boolean removeFromQueue) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player == null || client.getNetworkHandler() == null) return;

        ModConfig config = AutoMuteClient.CONFIG;
        String commandToSend;

        if (entry.warnFirst()) {
            commandToSend = config.warnCommandTemplate
                    .replace("{player}", entry.player())
                    .replace("{reason}", chosenRuleCode);
        } else {
            commandToSend = config.commandTemplate
                    .replace("{player}", entry.player())
                    .replace("{time}", chosenDuration)
                    .replace("{reason}", chosenRuleCode);
        }

        String normalizedCmd = commandToSend.startsWith("/") ? commandToSend.substring(1) : commandToSend;
        client.getNetworkHandler().sendChatCommand(normalizedCmd);

        client.player.sendMessage(
                Text.literal("[AutoMute] ").formatted(Formatting.GREEN, Formatting.BOLD)
                        .append(Text.literal("Отправлено: ").formatted(Formatting.GRAY))
                        .append(Text.literal(commandToSend.startsWith("/") ? commandToSend : "/" + commandToSend)
                                .formatted(Formatting.WHITE)),
                false
        );

        if (removeFromQueue) {
            removeById(entry.id());
        }
    }
}
