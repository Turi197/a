package com.zerox.client.gui;

import net.minecraft.client.gui.DrawContext;

public class CrystalParticle {
    private float x;
    private float y;
    private float vx;
    private float vy;
    private float width;
    private float height;
    private float phaseOffset;
    private float shimmerSpeed;
    private float driftAngle;
    private float rotationSpeed;

    public CrystalParticle(float x, float y, float width, float height, float vx, float vy, float phaseOffset, float shimmerSpeed) {
        this.x = x;
        this.y = y;
        this.width = width;
        this.height = height;
        this.vx = vx;
        this.vy = vy;
        this.phaseOffset = phaseOffset;
        this.shimmerSpeed = shimmerSpeed;
        this.driftAngle = phaseOffset;
        this.rotationSpeed = (shimmerSpeed * 0.45f) * ((phaseOffset % 2.0f) > 1.0f ? 1.0f : -1.0f);
    }

    public void update(float deltaSeconds, int screenWidth, int screenHeight) {
        driftAngle += rotationSpeed * deltaSeconds;
        float swayX = (float) Math.cos(driftAngle) * 4.5f * deltaSeconds;
        x += (vx + swayX) * deltaSeconds;
        y += vy * deltaSeconds;

        float margin = Math.max(width, height) + 12.0f;
        if (x < -margin) {
            x = screenWidth + margin;
        } else if (x > screenWidth + margin) {
            x = -margin;
        }

        if (y < -margin) {
            y = screenHeight + margin;
        } else if (y > screenHeight + margin) {
            y = -margin;
        }
    }

    public void render(DrawContext context, double elapsedSeconds) {
        // Smooth oscillation between 0.0 (blue) and 1.0 (white) and back
        double wave = 0.5 + 0.5 * Math.sin(elapsedSeconds * shimmerSpeed + phaseOffset);
        float shimmerFactor = (float) wave;

        // Base crystal body shimmers between vivid sky/ice blue and pure white
        int bodyColor = MaterialTheme.lerpColor(0xFF3FA9F5, MaterialTheme.CRYSTAL_WHITE, shimmerFactor);
        // Inner facet core stays brighter white-blue for crystalline depth
        int coreColor = MaterialTheme.lerpColor(0xFFA8DCFF, MaterialTheme.CRYSTAL_WHITE, Math.min(1.0f, shimmerFactor * 0.75f + 0.25f));
        // Subtle outer aura that intensifies slightly as crystal brightens toward white
        int auraColor = MaterialTheme.withAlpha(bodyColor, 0.14f + 0.12f * shimmerFactor);

        float halfW = width * 0.5f;
        float halfH = height * 0.5f;

        // Outer soft halo
        RenderUtils.fillDiamond(context, x, y, halfW * 1.45f, halfH * 1.45f, auraColor);
        // Main crystal shard
        RenderUtils.fillDiamond(context, x, y, halfW, halfH, bodyColor);
        // Inner bright specular core shifted slightly up-left for facet illusion
        RenderUtils.fillDiamond(context, x - halfW * 0.14f, y - halfH * 0.14f, halfW * 0.45f, halfH * 0.45f, coreColor);
    }
}
