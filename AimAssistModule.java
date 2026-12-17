package com.zerox.client.module.modules.combat;

import com.zerox.client.bypass.AntiCheatBypassManager;
import com.zerox.client.module.Category;
import com.zerox.client.module.Module;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

public class AimAssistModule extends Module {
    private final AntiCheatBypassManager bypassManager;
    private final ModuleSetting range = addAndReturn(ModuleSetting.number("Range", 4.5, 2.0, 8.0, 0.25));
    private final ModuleSetting strength = addAndReturn(ModuleSetting.number("Strength", 0.35, 0.05, 1.0, 0.05));
    private final ModuleSetting playersOnly = addAndReturn(ModuleSetting.bool("PlayersOnly", true));

    public AimAssistModule(AntiCheatBypassManager bypassManager) {
        super("AimAssist", "Gently pulls crosshair toward nearby targets", Category.COMBAT);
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
        if (player == null || client.world == null || client.currentScreen != null) {
            return;
        }

        double maxDistSq = range.getNumberValue() * range.getNumberValue();
        LivingEntity best = null;
        float bestAngleDelta = 55.0f;

        for (Entity entity : client.world.getEntities()) {
            if (!(entity instanceof LivingEntity living) || living == player || !living.isAlive()) {
                continue;
            }
            if (playersOnly.isEnabled() && !(living instanceof PlayerEntity)) {
                continue;
            }
            if (player.squaredDistanceTo(living) > maxDistSq) {
                continue;
            }
            float[] desired = computeAngles(player, living);
            float yawDiff = Math.abs(MathHelper.wrapDegrees(desired[0] - player.getYaw()));
            if (yawDiff < bestAngleDelta) {
                bestAngleDelta = yawDiff;
                best = living;
            }
        }

        if (best == null) {
            return;
        }

        float[] desired = computeAngles(player, best);
        float blend = (float) strength.getNumberValue();
        float yawDelta = MathHelper.wrapDegrees(desired[0] - player.getYaw()) * blend;
        float pitchDelta = (desired[1] - player.getPitch()) * blend * 0.65f;

        float nextYaw = player.getYaw() + yawDelta;
        float nextPitch = MathHelper.clamp(player.getPitch() + pitchDelta, -90.0f, 90.0f);

        if (bypassManager != null) {
            nextYaw = bypassManager.smoothYaw(player.getYaw(), nextYaw);
            nextPitch = bypassManager.smoothPitch(player.getPitch(), nextPitch);
        }

        player.setYaw(nextYaw);
        player.setPitch(nextPitch);
    }

    private float[] computeAngles(ClientPlayerEntity player, Entity target) {
        Vec3d eye = player.getEyePos();
        Vec3d aim = target.getPos().add(0.0, target.getHeight() * 0.6, 0.0);
        double dx = aim.x - eye.x;
        double dy = aim.y - eye.y;
        double dz = aim.z - eye.z;
        double horiz = Math.sqrt(dx * dx + dz * dz);
        float yaw = (float) (Math.toDegrees(Math.atan2(dz, dx)) - 90.0);
        float pitch = (float) (-Math.toDegrees(Math.atan2(dy, horiz)));
        return new float[]{yaw, MathHelper.clamp(pitch, -90.0f, 90.0f)};
    }
}
