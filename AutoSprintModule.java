package com.zerox.client.module.modules.movement;

import com.zerox.client.module.Category;
import com.zerox.client.module.Module;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;

public class AutoSprintModule extends Module {
    private final ModuleSetting omniSprint = addAndReturn(ModuleSetting.bool("OmniDirection", false));

    public AutoSprintModule() {
        super("AutoSprint", "Automatically maintains sprinting while moving forward", Category.MOVEMENT);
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
        boolean canSprint = !player.horizontalCollision
                && player.getHungerManager().getFoodLevel() > 6
                && !player.isSneaking()
                && !player.isUsingItem();

        boolean moving = omniSprint.isEnabled()
                ? (Math.abs(player.input.movementForward) > 0.05f || Math.abs(player.input.movementSideways) > 0.05f)
                : (player.input.movementForward > 0.05f);

        if (canSprint && moving) {
            player.setSprinting(true);
        }
    }
}
