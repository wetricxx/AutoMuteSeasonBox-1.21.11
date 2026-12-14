package ru.seasonworld.automute.rules;

import java.util.List;

public record RulePreset(String code, String title, String duration) {
    public static final List<RulePreset> ALL_PRESETS = List.of(
            new RulePreset("1.1", "Капс/Спам/Флуд в чате", "30m"),
            new RulePreset("1.1.1", "Спам в личные сообщения", "30m"),
            new RulePreset("1.2", "Оскорбление/Унижение игроков", "1h"),
            new RulePreset("1.3", "Оскорбление Администрации/Состава", "3h"),
            new RulePreset("1.4", "Публичное оскорбление проекта", "24h"),
            new RulePreset("1.5", "Оскорбление/Упоминание родных", "3h"),
            new RulePreset("1.6", "Угрозы расправой в реале", "6h"),
            new RulePreset("1.7", "Расизм/Нацизм/Символика", "3h"),
            new RulePreset("1.8", "Реклама/Упоминание др. серверов", "12h"),
            new RulePreset("1.9", "Чрезмерный мат", "1h"),
            new RulePreset("1.10", "Организация флуда", "1h"),
            new RulePreset("1.11", "Дискриминация", "4h"),
            new RulePreset("1.12", "Реклама сторонних ресурсов", "3h"),
            new RulePreset("1.13", "Упоминание запрещённого ПО/читов", "3h"),
            new RulePreset("1.14", "Крупные объявления вне /bc", "1h")
    );

    public String displayLabel() {
        return "Причина: " + code + " - " + title + " (" + duration + ")";
    }
}
