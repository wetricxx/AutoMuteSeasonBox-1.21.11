package ru.seasonworld.automute.warning;

public record WarningEntry(
        long id,
        String player,
        String trigger,
        String ruleCode,
        String ruleTitle,
        String muteDuration,
        String rawChatLine,
        boolean warnFirst,
        long createdAtMs
) {
    public String formattedReasonOption() {
        return "Причина: " + ruleCode + " - " + ruleTitle + " (" + muteDuration + ")";
    }
}
