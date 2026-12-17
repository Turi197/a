package com.zerox.client.gui;

public final class MaterialTheme {
    // Pure obsidian backdrop & Material 3 dark surface hierarchy
    public static final int PURE_BLACK = 0xFF000000;
    public static final int SURFACE_CONTAINER_LOWEST = 0xFF090B10;
    public static final int SURFACE_CONTAINER_LOW = 0xFF10131C;
    public static final int SURFACE_CONTAINER = 0xFF161A26;
    public static final int SURFACE_CONTAINER_HIGH = 0xFF1E2333;
    public static final int SURFACE_CONTAINER_HIGHEST = 0xFF272D40;

    // Material 3 blue/ice primary & secondary accents
    public static final int PRIMARY_BLUE = 0xFF64B5F6;
    public static final int PRIMARY_CONTAINER = 0xFF153454;
    public static final int ON_PRIMARY_CONTAINER = 0xFFD6EAFF;
    public static final int SECONDARY_ICE = 0xFF90CAF9;
    public static final int OUTLINE_VARIANT = 0xFF333B52;
    public static final int OUTLINE_ACTIVE = 0xFF7CC4FA;

    // Typography tokens
    public static final int ON_SURFACE = 0xFFEAF0F8;
    public static final int ON_SURFACE_VARIANT = 0xFF9AA6B8;
    public static final int CRYSTAL_WHITE = 0xFFFFFFFF;

    private MaterialTheme() {
    }

    public static int lerpColor(int colorA, int colorB, float t) {
        float clamped = Math.max(0.0f, Math.min(1.0f, t));
        int aA = (colorA >>> 24) & 0xFF;
        int rA = (colorA >>> 16) & 0xFF;
        int gA = (colorA >>> 8) & 0xFF;
        int bA = colorA & 0xFF;

        int aB = (colorB >>> 24) & 0xFF;
        int rB = (colorB >>> 16) & 0xFF;
        int gB = (colorB >>> 8) & 0xFF;
        int bB = colorB & 0xFF;

        int a = Math.round(aA + (aB - aA) * clamped);
        int r = Math.round(rA + (rB - rA) * clamped);
        int g = Math.round(gA + (gB - gA) * clamped);
        int b = Math.round(bA + (bB - bA) * clamped);

        return (a << 24) | (r << 16) | (g << 8) | b;
    }

    public static int withAlpha(int color, float alphaMultiplier) {
        int baseAlpha = (color >>> 24) & 0xFF;
        int newAlpha = Math.max(0, Math.min(255, Math.round(baseAlpha * alphaMultiplier)));
        return (newAlpha << 24) | (color & 0x00FFFFFF);
    }
}
