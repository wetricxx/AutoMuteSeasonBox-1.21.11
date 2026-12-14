package ru.seasonworld.automute.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import ru.seasonworld.automute.AutoMuteClient;
import ru.seasonworld.automute.config.ModConfig;
import ru.seasonworld.automute.gui.MuteWarningsScreen;
import ru.seasonworld.automute.rules.WordDictionary;

import java.util.Locale;

public class AutoMuteCommand {
    public static void register(CommandDispatcher<FabricClientCommandSource> dispatcher) {
        dispatcher.register(ClientCommandManager.literal("automute")
                .executes(ctx -> {
                    ModConfig cfg = AutoMuteClient.CONFIG;
                    ctx.getSource().sendFeedback(Text.literal("=== AutoMuteSeasonBox 1.21.11 ===").formatted(Formatting.GOLD, Formatting.BOLD));
                    ctx.getSource().sendFeedback(Text.literal("Статус: " + (cfg.enabled ? "ВКЛЮЧЕН" : "ВЫКЛЮЧЕН"))
                            .formatted(cfg.enabled ? Formatting.GREEN : Formatting.RED));
                    ctx.getSource().sendFeedback(Text.literal("Режим: " + cfg.actionMode.name() + " | Варнингов в очереди: " + AutoMuteClient.WARNING_MANAGER.count())
                            .formatted(Formatting.AQUA));
                    ctx.getSource().sendFeedback(Text.literal("Команды: /automute gui | clear | toggle | mode <auto|click|alert> | reload | addword <слово> | addexc <слово>")
                            .formatted(Formatting.YELLOW));
                    return 1;
                })
                .then(ClientCommandManager.literal("gui")
                        .executes(ctx -> {
                            ctx.getSource().getClient().send(() ->
                                    ctx.getSource().getClient().setScreen(new MuteWarningsScreen())
                            );
                            return 1;
                        }))
                .then(ClientCommandManager.literal("clear")
                        .executes(ctx -> {
                            AutoMuteClient.WARNING_MANAGER.clearAll();
                            ctx.getSource().sendFeedback(Text.literal("[AutoMute] Очередь варнингов очищена.").formatted(Formatting.GREEN));
                            return 1;
                        }))
                .then(ClientCommandManager.literal("toggle")
                        .executes(ctx -> {
                            AutoMuteClient.CONFIG.enabled = !AutoMuteClient.CONFIG.enabled;
                            AutoMuteClient.CONFIG.save();
                            boolean state = AutoMuteClient.CONFIG.enabled;
                            ctx.getSource().sendFeedback(
                                    Text.literal("[AutoMute] Мод " + (state ? "включен" : "выключен"))
                                            .formatted(state ? Formatting.GREEN : Formatting.RED)
                            );
                            return 1;
                        }))
                .then(ClientCommandManager.literal("mode")
                        .then(ClientCommandManager.literal("auto").executes(ctx -> setMode(ctx.getSource(), ModConfig.ActionMode.AUTO)))
                        .then(ClientCommandManager.literal("click").executes(ctx -> setMode(ctx.getSource(), ModConfig.ActionMode.CLICK)))
                        .then(ClientCommandManager.literal("alert").executes(ctx -> setMode(ctx.getSource(), ModConfig.ActionMode.ALERT_ONLY)))
                )
                .then(ClientCommandManager.literal("reload")
                        .executes(ctx -> {
                            AutoMuteClient.CONFIG = ModConfig.load();
                            AutoMuteClient.DICTIONARY = WordDictionary.load();
                            ctx.getSource().sendFeedback(Text.literal("[AutoMute] Конфиг и база слов перезагружены!").formatted(Formatting.GREEN));
                            return 1;
                        }))
                .then(ClientCommandManager.literal("addword")
                        .then(ClientCommandManager.argument("word", StringArgumentType.greedyString())
                                .executes(ctx -> {
                                    String word = StringArgumentType.getString(ctx, "word").toLowerCase(Locale.ROOT).trim();
                                    if (!AutoMuteClient.DICTIONARY.rule1_2_insults.contains(word)) {
                                        AutoMuteClient.DICTIONARY.rule1_2_insults.add(word);
                                        AutoMuteClient.DICTIONARY.save();
                                    }
                                    ctx.getSource().sendFeedback(Text.literal("[AutoMute] Добавлено в базу 1.2: " + word).formatted(Formatting.GREEN));
                                    return 1;
                                })))
                .then(ClientCommandManager.literal("addexc")
                        .then(ClientCommandManager.argument("word", StringArgumentType.greedyString())
                                .executes(ctx -> {
                                    String word = StringArgumentType.getString(ctx, "word").toLowerCase(Locale.ROOT).trim();
                                    if (!AutoMuteClient.DICTIONARY.rule1_2_exceptions.contains(word)) {
                                        AutoMuteClient.DICTIONARY.rule1_2_exceptions.add(word);
                                        AutoMuteClient.DICTIONARY.save();
                                    }
                                    ctx.getSource().sendFeedback(Text.literal("[AutoMute] Добавлено в исключения 1.2: " + word).formatted(Formatting.AQUA));
                                    return 1;
                                })))
        );
    }

    private static int setMode(FabricClientCommandSource source, ModConfig.ActionMode mode) {
        AutoMuteClient.CONFIG.actionMode = mode;
        AutoMuteClient.CONFIG.save();
        source.sendFeedback(Text.literal("[AutoMute] Режим изменён на: " + mode.name()).formatted(Formatting.GREEN));
        return 1;
    }
}
