package com.zerox.client.bypass;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

public class AntiCheatBypassManager {
    private AntiCheatMode activeMode = AntiCheatMode.GRIM;
    private BypassProfile activeProfile = BypassProfile.forMode(AntiCheatMode.GRIM);
    private int tickCounter = 0;
    private int lastActionTick = -100;

    public AntiCheatMode getActiveMode() {
        return activeMode;
    }

    public BypassProfile getActiveProfile() {
        return activeProfile;
    }

    public void setActiveMode(AntiCheatMode mode) {
        if (mode == null) {
            return;
        }
        this.activeMode = mode;
        this.activeProfile = BypassProfile.forMode(mode);
    }

    public AntiCheatMode cycleNextMode() {
        AntiCheatMode[] values = AntiCheatMode.values();
        int nextIndex = (activeMode.ordinal() + 1) % values.length;
        setActiveMode(values[nextIndex]);
        return activeMode;
    }

    public void onTick() {
        tickCounter++;
    }

    public boolean canDispatchAction() {
        return (tickCounter - lastActionTick) >= activeProfile.getPacketBurstCooldownTicks();
    }

    public void markActionDispatched() {
        this.lastActionTick = this.tickCounter;
    }

    /**
     * Clamps horizontal displacement per tick to stay within conservative
     * movement simulation thresholds for the active anti-cheat profile.
     */
    public Vec3d clampHorizontalVelocity(Vec3d velocity) {
        if (velocity == null || activeMode == AntiCheatMode.VANILLA) {
            return velocity;
        }
        double horizSq = velocity.x * velocity.x + velocity.z * velocity.z;
        double maxStep = activeProfile.getMaxHorizontalStep();
        if (horizSq <= maxStep * maxStep || horizSq == 0.0) {
            return new Vec3d(velocity.x, velocity.y * activeProfile.getVerticalVelocityScale(), velocity.z);
        }
        double scale = maxStep / Math.sqrt(horizSq);
        return new Vec3d(
                velocity.x * scale,
                velocity.y * activeProfile.getVerticalVelocityScale(),
                velocity.z * scale
        );
    }

    /**
     * Smooths angular deltas between ticks to avoid snapping rotation flags.
     */
    public float smoothYaw(float currentYaw, float targetYaw) {
        if (activeMode == AntiCheatMode.VANILLA) {
            return targetYaw;
        }
        float delta = MathHelper.wrapDegrees(targetYaw - currentYaw);
        float limit = activeProfile.getYawJitterLimit();
        float clamped = MathHelper.clamp(delta, -limit, limit);
        return currentYaw + clamped;
    }

    public float smoothPitch(float currentPitch, float targetPitch) {
        if (activeMode == AntiCheatMode.VANILLA) {
            return targetPitch;
        }
        float delta = MathHelper.wrapDegrees(targetPitch - currentPitch);
        float limit = activeProfile.getPitchJitterLimit();
        float clamped = MathHelper.clamp(delta, -limit, limit);
        return MathHelper.clamp(currentPitch + clamped, -90.0f, 90.0f);
    }

    public void applyMovementSafety(MinecraftClient client) {
        if (client == null || activeMode == AntiCheatMode.VANILLA) {
            return;
        }
        ClientPlayerEntity player = client.player;
        if (player == null) {
            return;
        }
        Vec3d current = player.getVelocity();
        Vec3d adjusted = clampHorizontalVelocity(current);
        if (!adjusted.equals(current)) {
            player.setVelocity(adjusted);
        }
    }
}
