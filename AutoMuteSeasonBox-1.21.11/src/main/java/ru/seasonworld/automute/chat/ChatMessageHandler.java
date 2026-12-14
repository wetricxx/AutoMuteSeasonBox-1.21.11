package ru.seasonworld.automute.chat;

import net.minecraft.client.MinecraftClient;
import net.minecraft.text.Text;
import ru.seasonworld.automute.AutoMuteClient;
import ru.seasonworld.automute.config.ModConfig;
import ru.seasonworld.automute.rules.ChatRuleEngine;
import ru.seasonworld.automute.rules.RuleViolation;
import ru.seasonworld.automute.rules.WordDictionary;

import java.util.Locale;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class ChatMessageHandler {
    private final ChatRuleEngine ruleEngine = new ChatRuleEngine();

    public void onChatMessage(Text message) {
        ModConfig config = AutoMuteClient.CONFIG;
        WordDictionary dict = AutoMuteClient.DICTIONARY;

        if (!config.enabled) return;

        String raw = message.getString().replaceAll("§[0-9a-fk-orA-FK-OR]", "").trim();
        if (raw.isEmpty() || raw.startsWith("[AutoMute]")) return;

        MinecraftClient client = MinecraftClient.getInstance();
        String selfName = client.getSession() != null ? client.getSession().getUsername() : "";

        boolean isBcChannel = config.bcChannelMarkers.stream().anyMatch(raw::contains);

        if (config.ignoreStaffPrefixes) {
            for (String prefix : config.staffPrefixes) {
                if (raw.contains("[" + prefix + "]") || raw.contains(" " + prefix + " ")) {
                    return;
                }
            }
        }

        ParsedChat parsed = parseMessage(raw, config);
        if (parsed == null) return;

        String player = parsed.player;
        String content = parsed.content;

        if (!selfName.isEmpty() && player.equalsIgnoreCase(selfName)) return;
        for (String whitelisted : config.whitelistedPlayers) {
            if (whitelisted.equalsIgnoreCase(player)) return;
        }

        Optional<RuleViolation> violationOpt = ruleEngine.evaluate(
                player, content, parsed.isPrivateMessage, isBcChannel, config, dict
        );

        violationOpt.ifPresent(violation ->
                AutoMuteClient.WARNING_MANAGER.addWarning(player, raw, violation, config)
        );
    }

    private ParsedChat parseMessage(String raw, ModConfig config) {
        for (int i = 0; i < config.chatRegexPatterns.size(); i++) {
            String regex = config.chatRegexPatterns.get(i);
            try {
                Pattern pattern = Pattern.compile(regex, Pattern.CASE_INSENSITIVE);
                Matcher matcher = pattern.matcher(raw);
                if (matcher.find() && matcher.groupCount() >= 2) {
                    String player = matcher.group(1);
                    String content = matcher.group(2);
                    boolean isPm = (i == 0) || raw.toLowerCase(Locale.ROOT).contains("-> я]") || raw.toLowerCase(Locale.ROOT).contains("<- ");
                    return new ParsedChat(player, content, isPm);
                }
            } catch (Exception e) {
                AutoMuteClient.LOGGER.warn("Некорректный regex в конфиге: " + regex);
            }
        }
        return null;
    }

    private record ParsedChat(String player, String content, boolean isPrivateMessage) {}
}
