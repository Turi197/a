package com.zerox.client;

import com.zerox.client.bypass.AntiCheatBypassManager;
import com.zerox.client.config.ConfigManager;
import com.zerox.client.gui.MaterialClickGuiScreen;
import com.zerox.client.module.ModuleManager;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import org.lwjgl.glfw.GLFW;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class ZeroXClient implements ClientModInitializer {
    public static final String MOD_ID = "zerox";
    public static final String MOD_NAME = "ZERO X";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    private static ModuleManager moduleManager;
    private static KeyBinding clickGuiKey;
    private static boolean configInitialized = false;

    @Override
    public void onInitializeClient() {
        LOGGER.info("Initializing {} client for Minecraft 1.21.4", MOD_NAME);

        moduleManager = new ModuleManager();

        clickGuiKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.zerox.clickgui",
                InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_RIGHT_SHIFT,
                "category.zerox.main"
        ));

        ClientLifecycleEvents.CLIENT_STARTED.register(client -> {
            if (!configInitialized && client != null && client.runDirectory != null) {
                moduleManager.initConfigManager(client.runDirectory.toPath());
                configInitialized = true;
            }
        });

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (client == null || client.player == null) {
                return;
            }
            if (!configInitialized && client.runDirectory != null) {
                moduleManager.initConfigManager(client.runDirectory.toPath());
                configInitialized = true;
            }
            moduleManager.onTick();
            while (clickGuiKey.wasPressed()) {
                if (!(client.currentScreen instanceof MaterialClickGuiScreen)) {
                    client.setScreen(new MaterialClickGuiScreen(moduleManager));
                }
            }
        });
    }

    public static ModuleManager getModuleManager() {
        return moduleManager;
    }

    public static AntiCheatBypassManager getBypassManager() {
        return moduleManager != null ? moduleManager.getBypassManager() : null;
    }

    public static ConfigManager getConfigManager() {
        return moduleManager != null ? moduleManager.getConfigManager() : null;
    }
}
