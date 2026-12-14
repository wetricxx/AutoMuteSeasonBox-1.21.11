package ru.seasonworld.automute.rules;

public record RuleViolation(
        String ruleCode,
        String ruleTitle,
        String muteDuration,
        String matchedTrigger,
        boolean warnFirst
) {
}
