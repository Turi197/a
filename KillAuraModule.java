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
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

public class KillAuraModule extends Module {
    private final AntiCheatBypassManager bypassManager;
    private final ModuleSetting range = addAndReturn(ModuleSetting.number("Range", 3.6, 2.0, 6.0, 0.1));
    private final ModuleSetting fov = addAndReturn(ModuleSetting.number("FOV", 180.0, 30.0, 360.0, 10.0));
    private final ModuleSetting rotationMode = addAndReturn(ModuleSetting.mode("Rotate", "Silent", "Smooth", "None"));
    private final ModuleSetting playersOnly = addAndReturn(ModuleSetting.bool("PlayersOnly", true));

    private LivingEntity currentTarget;

    public KillAuraModule(AntiCheatBypassManager bypassManager) {
        super("KillAura", "Attacks targets in range respecting AC rotation & cadence", Category.COMBAT);
        this.bypassManager = bypassManager;
    }

    private ModuleSetting addAndReturn(ModuleSetting setting) {
        addSetting(setting);
        return setting;
    }

    public LivingEntity getCurrentTarget() {
        return currentTarget;
    }

    @Override
    protected void onDisable() {
        currentTarget = null;
    }

    @Override
    protected void onTick() {
        MinecraftClient client = MinecraftClient.getInstance();
        ClientPlayerEntity player = client.player;
        if (player == null || client.world == null || client.interactionManager == null) {
            currentTarget = null;
            return;
        }

        double maxDist = range.getNumberValue();
        double maxDistSq = maxDist * maxDist;
        LivingEntity best = null;
        double bestDistSq = Double.MAX_VALUE;

        for (Entity entity : client.world.getEntities()) {
            if (!(entity instanceof LivingEntity living) || living == player || !living.isAlive()) {
                continue;
            }
            if (playersOnly.isEnabled() && !(living instanceof PlayerEntity)) {
                continue;
            }
            double distSq = player.squaredDistanceTo(living);
            if (distSq <= maxDistSq && isWithinFov(player, living, fov.getNumberValue()) && distSq < bestDistSq) {
                bestDistSq = distSq;
                best = living;
            }
        }

        this.currentTarget = best;
        if (best == null) {
            return;
        }

        float[] angles = computeAnglesTo(player, best);
        String mode = rotationMode.getModeValue();
        if ("Smooth".equals(mode)) {
            float yaw = bypassManager != null ? bypassManager.smoothYaw(player.getYaw(), angles[0]) : angles[0];
            float pitch = bypassManager != null ? bypassManager.smoothPitch(player.getPitch(), angles[1]) : angles[1];
            player.setYaw(yaw);
            player.setPitch(pitch);
        } else if ("Silent".equals(mode)) {
            float yaw = bypassManager != null ? bypassManager.smoothYaw(player.getYaw(), angles[0]) : angles[0];
            float pitch = bypassManager != null ? bypassManager.smoothPitch(player.getPitch(), angles[1]) : angles[1];
            player.setYaw(yaw);
            player.setPitch(pitch);
        }

        float cooldownProgress = player.getAttackCooldownProgress(0.5f);
        boolean acReady = bypassManager == null || bypassManager.canDispatchAction();
        if (cooldownProgress >= 0.92f && acReady) {
            client.interactionManager.attackEntity(player, best);
            player.swingHand(Hand.MAIN_HAND);
            if (bypassManager != null) {
                bypassManager.markActionDispatched();
            }
        }
    }

    private boolean isWithinFov(ClientPlayerEntity player, Entity target, double maxFov) {
        if (maxFov >= 360.0) {
            return true;
        }
        float[] desired = computeAnglesTo(player, target);
        float yawDiff = Math.abs(MathHelper.wrapDegrees(desired[0] - player.getYaw()));
        return yawDiff <= maxFov * 0.5;
    }

    private float[] computeAnglesTo(ClientPlayerEntity player, Entity target) {
        Vec3d eyePos = player.getEyePos();
        Vec3d targetCenter = target.getPos().add(0.0, target.getHeight() * 0.55, 0.0);
        double dx = targetCenter.x - eyePos.x;
        double dy = targetCenter.y - eyePos.y;
        double dz = targetCenter.z - eyePos.z;
        double horizDist = Math.sqrt(dx * dx + dz * dz);
        float yaw = (float) (Math.toDegrees(Math.atan2(dz, dx)) - 90.0);
        float pitch = (float) (-Math.toDegrees(Math.atan2(dy, horizDist)));
        return new float[]{yaw, MathHelper.clamp(pitch, -90.0f, 90.0f)};
    }
}
