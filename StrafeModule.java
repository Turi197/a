package com.zerox.client.module.modules.movement;

import com.zerox.client.bypass.AntiCheatBypassManager;
import com.zerox.client.module.Category;
import com.zerox.client.module.Module;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.util.math.Vec3d;

public class StrafeModule extends Module {
    private final AntiCheatBypassManager bypassManager;
    private final ModuleSetting speedScale = addAndReturn(ModuleSetting.number("Speed", 0.2873, 0.15, 0.45, 0.01));
    private final ModuleSetting airStrafe = addAndReturn(ModuleSetting.bool("AirStrafe", false));

    public StrafeModule(AntiCheatBypassManager bypassManager) {
        super("Strafe", "Aligns horizontal movement vector with input & yaw", Category.MOVEMENT);
        this.bypassManager = bypassManager;
    }

    private ModuleSetting addAndReturn(ModuleSetting setting) {
        addSetting(setting);
        return setting;
    }

    @Override
    protected void onTick() {
        ClientPlayerEntity player = MinecraftClient.getInstance().player;
        if (player == null || player.isSneaking() || player.isUsingItem()) {
            return;
        }
        if (!player.isOnGround() && !airStrafe.isEnabled()) {
            return;
        }

        float forward = player.input.movementForward;
        float sideways = player.input.movementSideways;
        if (Math.abs(forward) < 0.01f && Math.abs(sideways) < 0.01f) {
            return;
        }

        double yawRad = Math.toRadians(player.getYaw());
        double sin = Math.sin(yawRad);
        double cos = Math.cos(yawRad);

        double moveX = sideways * cos - forward * sin;
        double moveZ = forward * cos + sideways * sin;
        double len = Math.sqrt(moveX * moveX + moveZ * moveZ);
        if (len < 1e-5) {
            return;
        }
        moveX /= len;
        moveZ /= len;

        double targetSpeed = speedScale.getNumberValue();
        if (bypassManager != null) {
            targetSpeed = Math.min(targetSpeed, bypassManager.getActiveProfile().getMaxHorizontalStep());
        }

        Vec3d vel = player.getVelocity();
        Vec3d nextVel = new Vec3d(moveX * targetSpeed, vel.y, moveZ * targetSpeed);
        if (bypassManager != null) {
            nextVel = bypassManager.clampHorizontalVelocity(nextVel);
        }
        player.setVelocity(nextVel);
    }
}
