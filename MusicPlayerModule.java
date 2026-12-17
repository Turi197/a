package com.zerox.client.module.modules.render;

import com.zerox.client.audio.MusicPlayerManager;
import com.zerox.client.module.Category;
import com.zerox.client.module.Module;

public class MusicPlayerModule extends Module {
    private final MusicPlayerManager playerManager;
    private final ModuleSetting volumeSetting = addAndReturn(ModuleSetting.number("Volume", 50.0, 0.0, 100.0, 5.0));
    private final ModuleSetting loopSetting = addAndReturn(ModuleSetting.bool("Loop", true));
    private final ModuleSetting autoPlayOnEnable = addAndReturn(ModuleSetting.bool("AutoPlay", true));

    private double lastSyncedVolume = 50.0;
    private boolean lastSyncedLoop = true;

    public MusicPlayerModule(MusicPlayerManager playerManager) {
        super("MusicPlayer", "Plays local audio tracks (.wav/.aiff) anytime in-game", Category.RENDER);
        this.playerManager = playerManager;
    }

    private ModuleSetting addAndReturn(ModuleSetting setting) {
        addSetting(setting);
        return setting;
    }

    public MusicPlayerManager getPlayerManager() {
        return playerManager;
    }

    @Override
    protected void onEnable() {
        if (playerManager == null) {
            return;
        }
        playerManager.setVolume((float) (volumeSetting.getNumberValue() / 100.0));
        if (playerManager.isLoopEnabled() != loopSetting.isEnabled()) {
            playerManager.toggleLoop();
        }
        lastSyncedVolume = volumeSetting.getNumberValue();
        lastSyncedLoop = loopSetting.isEnabled();
        if (autoPlayOnEnable.isEnabled()) {
            playerManager.playCurrentOrFirst();
        }
    }

    @Override
    protected void onDisable() {
        if (playerManager != null) {
            playerManager.pause();
        }
    }

    @Override
    protected void onTick() {
        if (!isEnabled() || playerManager == null) {
            return;
        }
        double currentVol = volumeSetting.getNumberValue();
        if (Math.abs(currentVol - lastSyncedVolume) > 0.01) {
            lastSyncedVolume = currentVol;
            playerManager.setVolume((float) (currentVol / 100.0));
        }
        boolean currentLoop = loopSetting.isEnabled();
        if (currentLoop != lastSyncedLoop) {
            lastSyncedLoop = currentLoop;
            if (playerManager.isLoopEnabled() != currentLoop) {
                playerManager.toggleLoop();
            }
        }
    }
}
