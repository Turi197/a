package com.zerox.client.bypass;

public class BypassProfile {
    private final AntiCheatMode mode;
    private final double maxHorizontalStep;
    private final double verticalVelocityScale;
    private final float yawJitterLimit;
    private final float pitchJitterLimit;
    private final int timerMinIntervalTicks;
    private final int packetBurstCooldownTicks;

    public BypassProfile(
            AntiCheatMode mode,
            double maxHorizontalStep,
            double verticalVelocityScale,
            float yawJitterLimit,
            float pitchJitterLimit,
            int timerMinIntervalTicks,
            int packetBurstCooldownTicks
    ) {
        this.mode = mode;
        this.maxHorizontalStep = maxHorizontalStep;
        this.verticalVelocityScale = verticalVelocityScale;
        this.yawJitterLimit = yawJitterLimit;
        this.pitchJitterLimit = pitchJitterLimit;
        this.timerMinIntervalTicks = Math.max(1, timerMinIntervalTicks);
        this.packetBurstCooldownTicks = Math.max(0, packetBurstCooldownTicks);
    }

    public AntiCheatMode getMode() {
        return mode;
    }

    public double getMaxHorizontalStep() {
        return maxHorizontalStep;
    }

    public double getVerticalVelocityScale() {
        return verticalVelocityScale;
    }

    public float getYawJitterLimit() {
        return yawJitterLimit;
    }

    public float getPitchJitterLimit() {
        return pitchJitterLimit;
    }

    public int getTimerMinIntervalTicks() {
        return timerMinIntervalTicks;
    }

    public int getPacketBurstCooldownTicks() {
        return packetBurstCooldownTicks;
    }

    public static BypassProfile forMode(AntiCheatMode mode) {
        return switch (mode) {
            case GRIM -> new BypassProfile(
                    AntiCheatMode.GRIM,
                    0.2873,
                    0.96,
                    18.0f,
                    9.0f,
                    1,
                    2
            );
            case MATRIX -> new BypassProfile(
                    AntiCheatMode.MATRIX,
                    0.265,
                    0.92,
                    14.0f,
                    7.5f,
                    1,
                    3
            );
            case VULCAN -> new BypassProfile(
                    AntiCheatMode.VULCAN,
                    0.255,
                    0.90,
                    12.0f,
                    6.5f,
                    2,
                    4
            );
            case POLAR -> new BypassProfile(
                    AntiCheatMode.POLAR,
                    0.245,
                    0.88,
                    10.0f,
                    5.5f,
                    2,
                    4
            );
            case VANILLA -> new BypassProfile(
                    AntiCheatMode.VANILLA,
                    1.0,
                    1.0,
                    180.0f,
                    90.0f,
                    1,
                    0
            );
        };
    }
}
