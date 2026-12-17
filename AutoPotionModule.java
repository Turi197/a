package com.zerox.client.module.modules.combat;

import com.zerox.client.bypass.AntiCheatBypassManager;
import com.zerox.client.module.Category;
import com.zerox.client.module.Module;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.PotionContentsComponent;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.item.ItemStack;
import net.minecraft.item.SplashPotionItem;
import net.minecraft.util.Hand;

public class AutoPotionModule extends Module {
    private final AntiCheatBypassManager bypassManager;
    private final ModuleSetting healthThreshold = addAndReturn(ModuleSetting.number("MinHP", 12.0, 2.0, 19.0, 1.0));
    private final ModuleSetting autoSwitch = addAndReturn(ModuleSetting.bool("AutoSwitch", true));

    private int cooldownTicks = 0;

    public AutoPotionModule(AntiCheatBypassManager bypassManager) {
        super("AutoPotion", "Throws healing splash potions from hotbar when health is low", Category.COMBAT);
        this.bypassManager = bypassManager;
    }

    private ModuleSetting addAndReturn(ModuleSetting setting) {
        addSetting(setting);
        return setting;
    }

    @Override
    protected void onTick() {
        if (cooldownTicks > 0) {
            cooldownTicks--;
            return;
        }

        MinecraftClient client = MinecraftClient.getInstance();
        ClientPlayerEntity player = client.player;
        if (player == null || client.interactionManager == null || !player.isAlive()) {
            return;
        }

        if (player.getHealth() > healthThreshold.getNumberValue()) {
            return;
        }

        if (player.hasStatusEffect(StatusEffects.INSTANT_HEALTH) || player.hasStatusEffect(StatusEffects.REGENERATION)) {
            return;
        }

        int potSlot = findHealingSplashSlot(player);
        if (potSlot == -1) {
            return;
        }

        int previousSlot = player.getInventory().selectedSlot;
        if (potSlot != previousSlot) {
            if (!autoSwitch.isEnabled()) {
                return;
            }
            player.getInventory().selectedSlot = potSlot;
        }

        float prevPitch = player.getPitch();
        float targetPitch = bypassManager != null ? bypassManager.smoothPitch(prevPitch, 85.0f) : 85.0f;
        player.setPitch(targetPitch);

        client.interactionManager.interactItem(player, Hand.MAIN_HAND);
        player.swingHand(Hand.MAIN_HAND);
        player.setPitch(prevPitch);

        if (potSlot != previousSlot) {
            player.getInventory().selectedSlot = previousSlot;
        }

        cooldownTicks = 12;
        if (bypassManager != null) {
            bypassManager.markActionDispatched();
        }
    }

    private int findHealingSplashSlot(ClientPlayerEntity player) {
        for (int i = 0; i < 9; i++) {
            ItemStack stack = player.getInventory().getStack(i);
            if (stack.isEmpty() || !(stack.getItem() instanceof SplashPotionItem)) {
                continue;
            }
            PotionContentsComponent contents = stack.get(DataComponentTypes.POTION_CONTENTS);
            if (contents != null) {
                for (var effect : contents.getEffects()) {
                    if (effect.getEffectType().equals(StatusEffects.INSTANT_HEALTH)
                            || effect.getEffectType().equals(StatusEffects.REGENERATION)) {
                        return i;
                    }
                }
            }
        }
        return -1;
    }
}
