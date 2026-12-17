package com.zerox.client.module;

import com.zerox.client.audio.MusicPlayerManager;
import com.zerox.client.bypass.AntiCheatBypassManager;
import com.zerox.client.config.ConfigManager;
import java.nio.file.Path;
import com.zerox.client.module.modules.AntiCheatBypassModule;
import com.zerox.client.module.modules.combat.AimAssistModule;
import com.zerox.client.module.modules.combat.AutoPotionModule;
import com.zerox.client.module.modules.combat.AutoTotemModule;
import com.zerox.client.module.modules.combat.CrystalAuraModule;
import com.zerox.client.module.modules.combat.KillAuraModule;
import com.zerox.client.module.modules.combat.TriggerbotModule;
import com.zerox.client.module.modules.movement.AutoSprintModule;
import com.zerox.client.module.modules.movement.StrafeModule;
import com.zerox.client.module.modules.movement.VelocityModule;
import com.zerox.client.module.modules.player.RemovalsModule;
import com.zerox.client.module.modules.render.AmbienceModule;
import com.zerox.client.module.modules.render.BlockOverlayModule;
import com.zerox.client.module.modules.render.EspModule;
import com.zerox.client.module.modules.render.HudModule;
import com.zerox.client.module.modules.render.MusicPlayerModule;
import com.zerox.client.module.modules.render.SwingAnimationModule;
import com.zerox.client.module.modules.render.TargetEspModule;
import com.zerox.client.module.modules.render.ViewModelModule;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class ModuleManager {
    private final List<Module> modules = new ArrayList<>();
    private final AntiCheatBypassManager bypassManager;
    private MusicPlayerManager musicPlayerManager;
    private ConfigManager configManager;
    private final AntiCheatBypassModule bypassModule;

    private final KillAuraModule killAuraModule;
    private final AutoPotionModule autoPotionModule;
    private final AutoTotemModule autoTotemModule;
    private final CrystalAuraModule crystalAuraModule;
    private final AimAssistModule aimAssistModule;
    private final TriggerbotModule triggerbotModule;

    private final AutoSprintModule autoSprintModule;
    private final VelocityModule velocityModule;
    private final StrafeModule strafeModule;

    private final EspModule espModule;
    private final TargetEspModule targetEspModule;
    private final BlockOverlayModule blockOverlayModule;
    private final AmbienceModule ambienceModule;
    private final HudModule hudModule;
    private final MusicPlayerModule musicPlayerModule;
    private final ViewModelModule viewModelModule;
    private final SwingAnimationModule swingAnimationModule;

    private final RemovalsModule removalsModule;

    public ModuleManager() {
        this.bypassManager = new AntiCheatBypassManager();
        this.bypassModule = new AntiCheatBypassModule(this.bypassManager);

        this.killAuraModule = new KillAuraModule(this.bypassManager);
        this.autoPotionModule = new AutoPotionModule(this.bypassManager);
        this.autoTotemModule = new AutoTotemModule(this.bypassManager);
        this.crystalAuraModule = new CrystalAuraModule(this.bypassManager);
        this.aimAssistModule = new AimAssistModule(this.bypassManager);
        this.triggerbotModule = new TriggerbotModule(this.bypassManager);

        this.autoSprintModule = new AutoSprintModule();
        this.velocityModule = new VelocityModule(this.bypassManager);
        this.strafeModule = new StrafeModule(this.bypassManager);

        this.espModule = new EspModule();
        this.targetEspModule = new TargetEspModule(this.killAuraModule);
        this.blockOverlayModule = new BlockOverlayModule();
        this.ambienceModule = new AmbienceModule();
        this.musicPlayerManager = new MusicPlayerManager(Path.of("."));
        this.hudModule = new HudModule(this, this.bypassManager);
        this.musicPlayerModule = new MusicPlayerModule(this.musicPlayerManager);
        this.viewModelModule = new ViewModelModule();
        this.swingAnimationModule = new SwingAnimationModule();

        this.removalsModule = new RemovalsModule();

        register(this.killAuraModule);
        register(this.crystalAuraModule);
        register(this.aimAssistModule);
        register(this.triggerbotModule);
        register(this.autoPotionModule);
        register(this.autoTotemModule);

        register(this.autoSprintModule);
        register(this.velocityModule);
        register(this.strafeModule);

        register(this.espModule);
        register(this.targetEspModule);
        register(this.blockOverlayModule);
        register(this.ambienceModule);
        register(this.hudModule);
        register(this.musicPlayerModule);
        register(this.viewModelModule);
        register(this.swingAnimationModule);

        register(this.removalsModule);
        register(this.bypassModule);
        this.configManager = new ConfigManager(Path.of("."), this, this.bypassManager);
    }

    public void initConfigManager(Path gameDir) {
        this.configManager = new ConfigManager(gameDir, this, this.bypassManager);
        this.musicPlayerManager = new MusicPlayerManager(gameDir);
        if (this.configManager.exists("default")) {
            this.configManager.load("default");
        }
    }

    public ConfigManager getConfigManager() {
        return configManager;
    }

    public AntiCheatBypassManager getBypassManager() {
        return bypassManager;
    }

    public AntiCheatBypassModule getBypassModule() {
        return bypassModule;
    }

    public KillAuraModule getKillAuraModule() {
        return killAuraModule;
    }

    public AutoTotemModule getAutoTotemModule() {
        return autoTotemModule;
    }

    public CrystalAuraModule getCrystalAuraModule() {
        return crystalAuraModule;
    }

    public EspModule getEspModule() {
        return espModule;
    }

    public TargetEspModule getTargetEspModule() {
        return targetEspModule;
    }

    public BlockOverlayModule getBlockOverlayModule() {
        return blockOverlayModule;
    }

    public AmbienceModule getAmbienceModule() {
        return ambienceModule;
    }

    public HudModule getHudModule() {
        return hudModule;
    }

    public MusicPlayerModule getMusicPlayerModule() {
        return musicPlayerModule;
    }

    public MusicPlayerManager getMusicPlayerManager() {
        return musicPlayerManager;
    }

    public ViewModelModule getViewModelModule() {
        return viewModelModule;
    }

    public SwingAnimationModule getSwingAnimationModule() {
        return swingAnimationModule;
    }

    public void register(Module module) {
        if (module != null && !modules.contains(module)) {
            modules.add(module);
        }
    }

    public List<Module> getModules() {
        return Collections.unmodifiableList(modules);
    }

    public List<Module> getByCategory(Category category) {
        List<Module> result = new ArrayList<>();
        for (Module module : modules) {
            if (module.getCategory() == category) {
                result.add(module);
            }
        }
        return result;
    }

    public void onTick() {
        bypassManager.onTick();
        for (Module module : modules) {
            if (module.isEnabled()) {
                module.onTick();
            }
        }
    }
}
