package com.zerox.client.module.modules.player;

import com.zerox.client.module.Category;
import com.zerox.client.module.Module;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.effect.StatusEffects;

public class RemovalsModule extends Module {
    private final ModuleSetting blindness = addAndReturn(ModuleSetting.bool("Blindness", true));
    private final ModuleSetting darkness = addAndReturn(ModuleSetting.bool("Darkness", true));
    private final ModuleSetting nausea = addAndReturn(ModuleSetting.bool("Nausea", true));
    private final ModuleSetting slowFalling = addAndReturn(ModuleSetting.bool("SlowFalling", false));

    public RemovalsModule() {
        super("Removals", "Clears unwanted visual/movement status effects client-side", Category.PLAYER);
    }

    private ModuleSetting addAndReturn(ModuleSetting setting) {
        addSetting(setting);
        return setting;
    }

    @Override
    protected void onTick() {
        ClientPlayerEntity player = MinecraftClient.getInstance().player;
        if (player == null) {
            return;
        }
        if (blindness.isEnabled() && player.hasStatusEffect(StatusEffects.BLINDNESS)) {
            player.removeStatusEffect(StatusEffects.BLINDNESS);
        }
        if (darkness.isEnabled() && player.hasStatusEffect(StatusEffects.DARKNESS)) {
            player.removeStatusEffect(StatusEffects.DARKNESS);
        }
        if (nausea.isEnabled() && player.hasStatusEffect(StatusEffects.NAUSEA)) {
            player.removeStatusEffect(StatusEffects.NAUSEA);
        }
        if (slowFalling.isEnabled() && player.hasStatusEffect(StatusEffects.SLOW_FALLING)) {
            player.removeStatusEffect(StatusEffects.SLOW_FALLING);
        }
    }
}
