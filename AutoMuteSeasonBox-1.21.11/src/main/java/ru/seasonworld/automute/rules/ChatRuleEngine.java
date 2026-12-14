package ru.seasonworld.automute.rules;

import ru.seasonworld.automute.config.ModConfig;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class ChatRuleEngine {
    private static final Pattern URL_PATTERN = Pattern.compile(
            "(?i)\b((?:https?://|www\.)\S+|[a-z0-9-]+\.(?:ru|com|net|org|gg|me|xyz|fun|su|ua|io|tk|pw)(?:/\S*)?)\b"
    );
    private static final Pattern IP_PATTERN = Pattern.compile(
            "\b(?:\d{1,3}\.){3}\d{1,3}(?::\d{1,5})?\b"
    );

    private final Map<String, Deque<TimestampedMessage>> playerHistory = new ConcurrentHashMap<>();
    private final Set<String> tradeWarnedPlayers = ConcurrentHashMap.newKeySet();

    private record TimestampedMessage(long timestampMs, String normalizedText) {}

    public Optional<RuleViolation> evaluate(
            String player,
            String rawMessage,
            boolean isPrivateMessage,
            boolean isBcChannel,
            ModConfig config,
            WordDictionary dict
    ) {
        String lowerRaw = rawMessage.toLowerCase(Locale.ROOT).trim();
        String normalized = normalizeLeetSpeak(lowerRaw);
        List<String> tokens = tokenize(normalized);

        String cleanedForInsults = removeExceptions(normalized, dict.rule1_2_exceptions);
        List<String> insultTokens = tokenize(cleanedForInsults);

        if (config.checkRule1_4_ProjectInsults) {
            boolean mentionsProject = containsAnyPhrase(normalized, tokens, dict.rule1_4_projectTargets);
            boolean hasInsult = findMatch(cleanedForInsults, insultTokens, dict.rule1_2_insults) != null
                    || normalized.contains("помойка") || normalized.contains("параша") || normalized.contains("хуйня");
            if (mentionsProject && hasInsult) {
                return Optional.of(new RuleViolation("1.4", "Публичное оскорбление проекта", "24h", "оск. проекта", false));
            }
        }

        if (config.checkRule1_8_ServerAds) {
            String serverMatch = findMatch(lowerRaw, tokenize(lowerRaw), dict.rule1_8_otherServers);
            if (serverMatch != null) {
                return Optional.of(new RuleViolation("1.8", "Реклама/Упоминание др. серверов", "12h", serverMatch, false));
            }
            Matcher ipMatcher = IP_PATTERN.matcher(lowerRaw);
            if (ipMatcher.find()) {
                return Optional.of(new RuleViolation("1.8", "Реклама IP сервера", "12h", ipMatcher.group(), false));
            }
        }

        if (config.checkRule1_6_RealLifeThreats) {
            String threatMatch = findMatch(normalized, tokens, dict.rule1_6_threats);
            if (threatMatch != null) {
                return Optional.of(new RuleViolation("1.6", "Угрозы расправой в реале", "6h", threatMatch, false));
            }
        }

        if (config.checkRule1_11_Discrimination) {
            String discMatch = findMatch(normalized, tokens, dict.rule1_11_discrimination);
            if (discMatch != null) {
                return Optional.of(new RuleViolation("1.11", "Дискриминация", "4h", discMatch, false));
            }
        }

        if (config.checkRule1_5_FamilyInsults) {
            String familyMatch = findMatch(normalized, tokens, dict.rule1_5_familyKeywords);
            if (familyMatch != null) {
                return Optional.of(new RuleViolation("1.5", "Оскорбление/Упоминание родных", "3h", familyMatch, false));
            }
            List<String> relatives = Arrays.asList("мать", "мама", "мамку", "отец", "батя", "дед", "бабка", "бабушка", "отчим", "сын", "дочь");
            String rel = findMatch(normalized, tokens, relatives);
            String ins = findMatch(cleanedForInsults, insultTokens, dict.rule1_2_insults);
            if (rel != null && ins != null) {
                return Optional.of(new RuleViolation("1.5", "Оскорбление/Упоминание родных", "3h", rel + " + " + ins, false));
            }
        }

        if (config.checkRule1_3_StaffInsults) {
            String staffTarget = findMatch(normalized, tokens, dict.rule1_3_staffTargets);
            String insult = findMatch(cleanedForInsults, insultTokens, dict.rule1_2_insults);
            if (staffTarget != null && insult != null) {
                return Optional.of(new RuleViolation("1.3", "Оскорбление Администрации/Состава", "3h", staffTarget + " + " + insult, false));
            }
        }

        if (config.checkRule1_7_RacismNazism) {
            String racismMatch = findMatch(normalized, tokens, dict.rule1_7_racismNazism);
            if (racismMatch != null) {
                return Optional.of(new RuleViolation("1.7", "Расизм/Нацизм/Символика", "3h", racismMatch, false));
            }
        }

        if (config.checkRule1_12_ThirdPartyLinks) {
            Matcher urlMatcher = URL_PATTERN.matcher(lowerRaw);
            while (urlMatcher.find()) {
                String url = urlMatcher.group(1);
                boolean allowed = config.allowedDomains.stream().anyMatch(url::contains);
                if (!allowed) {
                    return Optional.of(new RuleViolation("1.12", "Реклама сторонних ресурсов", "3h", url, false));
                }
            }
        }

        if (config.checkRule1_13_CheatsMention) {
            String cheatMatch = findMatch(normalized, tokens, dict.rule1_13_cheats);
            if (cheatMatch != null) {
                return Optional.of(new RuleViolation("1.13", "Упоминание запрещённого ПО/читов", "3h", cheatMatch, false));
            }
        }

        if (config.checkRule1_2_Insults) {
            String singlePhrase = findMatch(cleanedForInsults, insultTokens, dict.rule1_2_singlePunishmentPhrases);
            if (singlePhrase != null) {
                return Optional.of(new RuleViolation("1.2", "Оскорбление/Унижение игроков", "1h", singlePhrase, false));
            }
            String insultMatch = findMatch(cleanedForInsults, insultTokens, dict.rule1_2_insults);
            if (insultMatch != null) {
                return Optional.of(new RuleViolation("1.2", "Оскорбление/Унижение игроков", "1h", insultMatch, false));
            }
        }

        if (config.checkRule1_9_ExcessiveProfanity) {
            int profanityHits = countMatches(normalized, tokens, dict.rule1_9_profanity);
            if (profanityHits >= config.excessiveProfanityCount) {
                return Optional.of(new RuleViolation("1.9", "Чрезмерный мат", "1h", "мат x" + profanityHits, false));
            }
        }

        if (config.checkRule1_10_FloodOrganizing) {
            String orgMatch = findMatch(normalized, tokens, dict.rule1_10_floodOrganizing);
            if (orgMatch != null) {
                return Optional.of(new RuleViolation("1.10", "Организация флуда", "1h", orgMatch, false));
            }
        }

        if (config.checkRule1_14_TradeAds && !isBcChannel && !isPrivateMessage) {
            boolean isTrade = containsAnyPhrase(normalized, tokens, dict.rule1_14_tradeKeywords);
            if (isTrade && rawMessage.length() >= config.tradeAdMinLength) {
                boolean alreadyWarned = !tradeWarnedPlayers.add(player.toLowerCase(Locale.ROOT));
                if (alreadyWarned) {
                    return Optional.of(new RuleViolation("1.14", "Крупные объявления вне /bc", "1h", "торг > " + config.tradeAdMinLength + " симв.", false));
                } else {
                    return Optional.of(new RuleViolation("1.14", "Крупные объявления вне /bc (варн)", "1h", "торг > " + config.tradeAdMinLength + " симв.", true));
                }
            }
        }

        if (isPrivateMessage && config.checkRule1_1_1_PmSpam) {
            if (isFlooding(player + "_pm", normalized, config)) {
                return Optional.of(new RuleViolation("1.1.1", "Спам в личные сообщения", "30m", "повтор ЛС", false));
            }
        }

        if (!isPrivateMessage && config.checkRule1_1_CapsAndFlood) {
            if (isExcessiveCaps(rawMessage, config)) {
                return Optional.of(new RuleViolation("1.1", "Капс/Спам/Флуд в чате", "30m", "КАПС", false));
            }
            if (hasRepeatedChars(lowerRaw, config.repeatCharThreshold)) {
                return Optional.of(new RuleViolation("1.1", "Капс/Спам/Флуд в чате", "30m", "повтор символов", false));
            }
            if (isFlooding(player, normalized, config)) {
                return Optional.of(new RuleViolation("1.1", "Капс/Спам/Флуд в чате", "30m", "флуд", false));
            }
        }

        return Optional.empty();
    }

    private boolean isExcessiveCaps(String msg, ModConfig config) {
        int letters = 0;
        int upper = 0;
        for (int i = 0; i < msg.length(); i++) {
            char c = msg.charAt(i);
            if (Character.isLetter(c)) {
                letters++;
                if (Character.isUpperCase(c)) {
                    upper++;
                }
            }
        }
        if (letters < config.capsMinLength) return false;
        double percent = (upper * 100.0) / letters;
        return percent >= config.capsThresholdPercent;
    }

    private boolean hasRepeatedChars(String msg, int threshold) {
        int streak = 1;
        for (int i = 1; i < msg.length(); i++) {
            char prev = msg.charAt(i - 1);
            char curr = msg.charAt(i);
            if (curr == prev && !Character.isWhitespace(curr)) {
                streak++;
                if (streak >= threshold) return true;
            } else {
                streak = 1;
            }
        }
        return false;
    }

    private boolean isFlooding(String key, String normalizedMsg, ModConfig config) {
        long now = System.currentTimeMillis();
        long windowMs = config.floodWindowSeconds * 1000L;
        Deque<TimestampedMessage> history = playerHistory.computeIfAbsent(key.toLowerCase(Locale.ROOT), k -> new ArrayDeque<>());

        synchronized (history) {
            while (!history.isEmpty() && (now - history.peekFirst().timestampMs) > windowMs) {
                history.pollFirst();
            }
            history.addLast(new TimestampedMessage(now, normalizedMsg));

            int identicalCount = 0;
            for (TimestampedMessage entry : history) {
                if (entry.normalizedText.equals(normalizedMsg)) {
                    identicalCount++;
                }
            }
            return identicalCount >= config.floodMaxIdenticalMessages;
        }
    }

    public static String normalizeLeetSpeak(String input) {
        StringBuilder sb = new StringBuilder(input.length());
        for (int i = 0; i < input.length(); i++) {
            char c = input.charAt(i);
            sb.append(switch (c) {
                case 'a', '@' -> 'а';
                case 'b', '6' -> 'б';
                case 'c' -> 'с';
                case 'e' -> 'е';
                case 'k' -> 'к';
                case 'm' -> 'м';
                case 'h' -> 'н';
                case 'o', '0' -> 'о';
                case 'p' -> 'р';
                case 't' -> 'т';
                case 'y', 'u' -> 'у';
                case 'x' -> 'х';
                case '3' -> 'з';
                case '4' -> 'ч';
                default -> c;
            });
        }
        return sb.toString().replaceAll("\s+", " ").trim();
    }

    private static List<String> tokenize(String text) {
        String cleaned = text.replaceAll("[^а-яёa-z0-9\s]", " ");
        String[] parts = cleaned.trim().split("\s+");
        if (parts.length == 1 && parts[0].isEmpty()) return Collections.emptyList();
        return Arrays.asList(parts);
    }

    private static String removeExceptions(String text, List<String> exceptions) {
        String result = " " + text + " ";
        for (String exc : exceptions) {
            String normExc = normalizeLeetSpeak(exc.toLowerCase(Locale.ROOT)).trim();
            if (!normExc.isEmpty()) {
                result = result.replaceAll("(?<=[^а-яёa-z0-9])" + Pattern.quote(normExc) + "(?=[^а-яёa-z0-9])", " ");
            }
        }
        return result.trim();
    }

    private static String findMatch(String text, List<String> tokens, List<String> dictionary) {
        for (String entry : dictionary) {
            String normEntry = normalizeLeetSpeak(entry.toLowerCase(Locale.ROOT)).trim();
            if (normEntry.isEmpty()) continue;

            if (normEntry.contains(" ")) {
                if (text.contains(normEntry)) {
                    return entry;
                }
            } else {
                for (String token : tokens) {
                    if (token.equals(normEntry)) {
                        return entry;
                    }
                }
            }
        }
        return null;
    }

    private static boolean containsAnyPhrase(String text, List<String> tokens, List<String> phrases) {
        return findMatch(text, tokens, phrases) != null;
    }

    private static int countMatches(String text, List<String> tokens, List<String> dictionary) {
        int count = 0;
        for (String token : tokens) {
            for (String entry : dictionary) {
                String normEntry = normalizeLeetSpeak(entry.toLowerCase(Locale.ROOT)).trim();
                if (token.equals(normEntry)) {
                    count++;
                    break;
                }
            }
        }
        return count;
    }
}
