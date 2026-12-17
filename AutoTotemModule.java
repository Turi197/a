package com.zerox.client.module.modules.combat;

import com.zerox.client.bypass.AntiCheatBypassManager;
import com.zerox.client.module.Category;
import com.zerox.client.module.Module;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.screen.slot.SlotActionType;

public class AutoTotemModule extends Module {
    private final AntiCheatBypassManager bypassManager;
    private final ModuleSetting minHealth = addAndReturn(ModuleSetting.number("MinHP", 22.0, 2.0, 22.0, 1.0));
    private final ModuleSetting delayTicks = addAndReturn(ModuleSetting.number("Delay", 0.0, 0.0, 10.0, 1.0));
    private final ModuleSetting fallSafety = addAndReturn(ModuleSetting.bool("FallSafety", true));

    private int waitTicks = 0;

    public AutoTotemModule(AntiCheatBypassManager bypassManager) {
        super("AutoTotem", "Swaps Totem of Undying into offhand when health or fall risk warrants", Category.COMBAT);
        this.bypassManager = bypassManager;
    }

    private ModuleSetting addAndReturn(ModuleSetting setting) {
        addSetting(setting);
        return setting;
    }

    @Override
    protected void onTick() {
        if (waitTicks > 0) {
            waitTicks--;
            return;
        }

        MinecraftClient client = MinecraftClient.getInstance();
        ClientPlayerEntity player = client.player;
        if (player == null || client.interactionManager == null || player.playerScreenHandler == null) {
            return;
        }

        ItemStack offhand = player.getOffHandStack();
        if (offhand.isOf(Items.TOTEM_OF_UNDYING)) {
            return;
        }

        boolean lowHealth = player.getHealth() <= minHealth.getNumberValue();
        boolean highFall = fallSafety.isEnabled() && player.fallDistance > 4.5f && !player.isOnGround();
        if (!lowHealth && !highFall) {
            return;
        }

        int totemSlot = findTotemSlot(player);
        if (totemSlot == -1) {
            return;
        }

        int syncId = player.playerScreenHandler.syncId;
        int handlerSlot = totemSlot < 9 ? totemSlot + 36 : totemSlot;

        client.interactionManager.clickSlot(syncId, handlerSlot, 0, SlotActionType.PICKUP, player);
        client.interactionManager.clickSlot(syncId, 45, 0, SlotActionType.PICKUP, player);

        if (!player.currentScreenHandler.getCursorStack().isEmpty()) {
            client.interactionManager.clickSlot(syncId, handlerSlot, 0, SlotActionType.PICKUP, player);
        }

        int configuredDelay = (int) Math.round(delayTicks.getNumberValue());
        int acCooldown = bypassManager != null ? bypassManager.getActiveProfile().getPacketBurstCooldownTicks() : 0;
        waitTicks = Math.max(configuredDelay, Math.min(2, acCooldown));
        if (bypassManager != null) {
            bypassManager.markActionDispatched();
        }
    }

    private int findTotemSlot(ClientPlayerEntity player) {
        for (int i = 0; i < player.getInventory().size(); i++) {
            if (i == 40) {
                continue;
            }
            ItemStack stack = player.getInventory().getStack(i);
            if (stack.isOf(Items.TOTEM_OF_UNDYING)) {
                return i;
            }
        }
        return -1;
    }
}
