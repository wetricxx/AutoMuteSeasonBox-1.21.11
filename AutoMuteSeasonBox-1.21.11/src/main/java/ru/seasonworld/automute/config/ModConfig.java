package ru.seasonworld.automute.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;
import ru.seasonworld.automute.AutoMuteClient;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;

public class ModConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();
    private static final Path CONFIG_DIR = FabricLoader.getInstance().getConfigDir().resolve("AutoMuteSeasonBox");
    private static final Path CONFIG_FILE = CONFIG_DIR.resolve("config.json");

    public enum ActionMode {
        AUTO,
        CLICK,
        ALERT_ONLY
    }

    public boolean enabled = true;
    public ActionMode actionMode = ActionMode.CLICK;
    public String commandTemplate = "/tempmute {player} {time} {reason}";
    public String warnCommandTemplate = "/msg {player} Крупные объявления о продажах разрешены только в /bc (п. 1.14). Далее — мут 1ч.";
    public int maxQueuedWarnings = 25;
    public int autoSendCooldownMs = 1500;
    public boolean ignoreStaffPrefixes = true;
    public List<String> staffPrefixes = Arrays.asList("HELPER", "MODER", "ST.MODER", "ADMIN", "OWNER", "Хелпер", "Модер", "Админ");
    public List<String> whitelistedPlayers = new ArrayList<>();

    public boolean checkRule1_1_CapsAndFlood = true;
    public int capsMinLength = 6;
    public double capsThresholdPercent = 70.0;
    public int repeatCharThreshold = 5;
    public int floodWindowSeconds = 15;
    public int floodMaxIdenticalMessages = 3;

    public boolean checkRule1_1_1_PmSpam = true;
    public boolean checkRule1_2_Insults = true;
    public boolean checkRule1_3_StaffInsults = true;
    public boolean checkRule1_4_ProjectInsults = true;
    public boolean checkRule1_5_FamilyInsults = true;
    public boolean checkRule1_6_RealLifeThreats = true;
    public boolean checkRule1_7_RacismNazism = true;
    public boolean checkRule1_8_ServerAds = true;
    public boolean checkRule1_9_ExcessiveProfanity = true;
    public int excessiveProfanityCount = 3;
    public boolean checkRule1_10_FloodOrganizing = true;
    public boolean checkRule1_11_Discrimination = true;
    public boolean checkRule1_12_ThirdPartyLinks = true;
    public boolean checkRule1_13_CheatsMention = true;
    public boolean checkRule1_14_TradeAds = true;
    public int tradeAdMinLength = 45;

    public List<String> allowedDomains = Arrays.asList(
            "seasonworld", "vk.com/seasonworld", "t.me/seasonworld", "discord.gg/seasonworld"
    );

    public List<String> chatRegexPatterns = Arrays.asList(
            "^(?:\\[)?(?:ЛС|PM|MSG)\\s*\\|?\\s*([A-Za-z0-9_]{3,16})\\s*(?:->|»|:)\\s*(?:Я|Вы|You|me)\\]?:?\\s*(.+)$",
            "^(?:[^A-Za-z0-9_\\[\\]]*\\s*)?(?:\\[[^\\]]+\\]\\s*)*([A-Za-z0-9_]{3,16})\\s*(?::|»|▸|->|>)\\s*(.+)$",
            "^<([A-Za-z0-9_]{3,16})>\\s*(.+)$"
    );

    public List<String> bcChannelMarkers = Arrays.asList(
            "[BC]", "[Торг]", "[Реклама]", "[Объявление]", "Ⓑ"
    );

    public static ModConfig load() {
        try {
            Files.createDirectories(CONFIG_DIR);
            if (Files.exists(CONFIG_FILE)) {
                String json = Files.readString(CONFIG_FILE, StandardCharsets.UTF_8);
                ModConfig loaded = GSON.fromJson(json, ModConfig.class);
                if (loaded != null) {
                    loaded.save();
                    return loaded;
                }
            }
        } catch (Exception e) {
            AutoMuteClient.LOGGER.error("Ошибка загрузки config.json: ", e);
        }
        ModConfig defaultConfig = new ModConfig();
        defaultConfig.save();
        return defaultConfig;
    }

    public void save() {
        try {
            Files.createDirectories(CONFIG_DIR);
            Files.writeString(CONFIG_FILE, GSON.toJson(this), StandardCharsets.UTF_8);
        } catch (IOException e) {
            AutoMuteClient.LOGGER.error("Ошибка сохранения config.json: ", e);
        }
    }
}
