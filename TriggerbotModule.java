package com.zerox.client.module.modules.combat;

import com.zerox.client.bypass.AntiCheatBypassManager;
import com.zerox.client.module.Category;
import com.zerox.client.module.Module;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.hit.HitResult;

public class TriggerbotModule extends Module {
    private final AntiCheatBypassManager bypassManager;
    private final ModuleSetting playersOnly = addAndReturn(ModuleSetting.bool("PlayersOnly", true));
    private final ModuleSetting minCooldown = addAndReturn(ModuleSetting.number("Cooldown", 0.92, 0.5, 1.0, 0.04));

    public TriggerbotModule(AntiCheatBypassManager bypassManager) {
        super("Triggerbot", "Attacks entity under crosshair when attack cooldown is ready", Category.COMBAT);
        this.bypassManager = bypassManager;
    }

    private ModuleSetting addAndReturn(ModuleSetting setting) {
        addSetting(setting);
        return setting;
    }

    @Override
    protected void onTick() {
        MinecraftClient client = MinecraftClient.getInstance();
        ClientPlayerEntity player = client.player;
        if (player == null || client.interactionManager == null || client.crosshairTarget == null) {
            return;
        }
        if (client.crosshairTarget.getType() != HitResult.Type.ENTITY) {
            return;
        }

        Entity target = ((EntityHitResult) client.crosshairTarget).getEntity();
        if (!(target instanceof LivingEntity living) || living == player || !living.isAlive()) {
            return;
        }
        if (playersOnly.isEnabled() && !(living instanceof PlayerEntity)) {
            return;
        }

        if (player.getAttackCooldownProgress(0.5f) >= minCooldown.getNumberValue()) {
            if (bypassManager == null || bypassManager.canDispatchAction()) {
                client.interactionManager.attackEntity(player, living);
                player.swingHand(Hand.MAIN_HAND);
                if (bypassManager != null) {
                    bypassManager.markActionDispatched();
                }
            }
        }
    }
}
