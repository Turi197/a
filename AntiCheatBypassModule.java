package com.zerox.client.module.modules;

import com.zerox.client.bypass.AntiCheatBypassManager;
import com.zerox.client.bypass.AntiCheatMode;
import com.zerox.client.module.Category;
import com.zerox.client.module.Module;
import net.minecraft.client.MinecraftClient;

public class AntiCheatBypassModule extends Module {
    private final AntiCheatBypassManager bypassManager;

    public AntiCheatBypassModule(AntiCheatBypassManager bypassManager) {
        super(
                "AntiCheatBypass",
                "Profiles movement, rotation & cadence for Grim, Matrix, Vulcan, Polar",
                Category.MISC
        );
        this.bypassManager = bypassManager;
        setEnabled(true);
    }

    public AntiCheatMode getMode() {
        return bypassManager.getActiveMode();
    }

    public void setMode(AntiCheatMode mode) {
        bypassManager.setActiveMode(mode);
    }

    public AntiCheatMode cycleMode() {
        return bypassManager.cycleNextMode();
    }

    @Override
    protected void onTick() {
        bypassManager.applyMovementSafety(MinecraftClient.getInstance());
    }
}
