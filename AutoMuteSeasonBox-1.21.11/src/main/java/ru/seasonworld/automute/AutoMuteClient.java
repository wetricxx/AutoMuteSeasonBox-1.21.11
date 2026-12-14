package ru.seasonworld.automute;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import org.lwjgl.glfw.GLFW;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import ru.seasonworld.automute.chat.ChatMessageHandler;
import ru.seasonworld.automute.command.AutoMuteCommand;
import ru.seasonworld.automute.config.ModConfig;
import ru.seasonworld.automute.gui.HudNotificationRenderer;
import ru.seasonworld.automute.gui.MuteWarningsScreen;
import ru.seasonworld.automute.rules.WordDictionary;
import ru.seasonworld.automute.warning.WarningManager;

public class AutoMuteClient implements ClientModInitializer {
    public static final String MOD_ID = "automuteseasonbox";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    public static ModConfig CONFIG;
    public static WordDictionary DICTIONARY;
    public static ChatMessageHandler CHAT_HANDLER;
    public static WarningManager WARNING_MANAGER;
    public static KeyBinding OPEN_GUI_KEY;

    @Override
    public void onInitializeClient() {
        CONFIG = ModConfig.load();
        DICTIONARY = WordDictionary.load();
        CHAT_HANDLER = new ChatMessageHandler();
        WARNING_MANAGER = new WarningManager();

        OPEN_GUI_KEY = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.automuteseasonbox.open_gui",
                InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_K,
                "category.automuteseasonbox.main"
        ));

        HudRenderCallback.EVENT.register(HudNotificationRenderer::render);

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (OPEN_GUI_KEY.wasPressed()) {
                if (client.player != null && !(client.currentScreen instanceof MuteWarningsScreen)) {
                    client.setScreen(new MuteWarningsScreen());
                }
            }
        });

        ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
            if (!overlay) {
                CHAT_HANDLER.onChatMessage(message);
            }
        });

        ClientReceiveMessageEvents.CHAT.register((message, signedMessage, sender, params, receptionTimestamp) -> {
            CHAT_HANDLER.onChatMessage(message);
        });

        ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) -> {
            AutoMuteCommand.register(dispatcher);
        });

        LOGGER.info("AutoMuteSeasonBox (HUD + GUI + Bind) для 1.21.11 загружен!");
    }

    public static String getBoundKeyShortName() {
        if (OPEN_GUI_KEY == null) return "K";
        String keyName = OPEN_GUI_KEY.getBoundKeyLocalizedText().getString().trim();
        return keyName.isEmpty() ? "K" : keyName.toUpperCase();
    }
}
