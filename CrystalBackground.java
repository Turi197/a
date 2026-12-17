package com.zerox.client.gui;

import net.minecraft.client.gui.DrawContext;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public class CrystalBackground {
    private final List<CrystalParticle> crystals = new ArrayList<>();
    private final Random random = new Random(0x5A3E19L);
    private int lastWidth = -1;
    private int lastHeight = -1;
    private final long startTimeNanos = System.nanoTime();

    public void ensureInitialized(int width, int height) {
        if (width <= 0 || height <= 0) {
            return;
        }
        if (crystals.isEmpty() || lastWidth != width || lastHeight != height) {
            lastWidth = width;
            lastHeight = height;
            crystals.clear();

            int targetCount = Math.max(24, Math.min(72, (width * height) / 7500));
            for (int i = 0; i < targetCount; i++) {
                float px = random.nextFloat() * width;
                float py = random.nextFloat() * height;
                float shardWidth = 5.0f + random.nextFloat() * 7.5f;
                float shardHeight = shardWidth * (1.35f + random.nextFloat() * 0.75f);
                float vx = (random.nextFloat() - 0.5f) * 10.0f;
                float vy = -4.0f - random.nextFloat() * 11.0f;
                float phase = random.nextFloat() * (float) (Math.PI * 2.0);
                float speed = 1.4f + random.nextFloat() * 2.1f;
                crystals.add(new CrystalParticle(px, py, shardWidth, shardHeight, vx, vy, phase, speed));
            }
        }
    }

    public void render(DrawContext context, int width, int height, float deltaSeconds) {
        ensureInitialized(width, height);

        // Solid black background required by specification
        context.fill(0, 0, width, height, MaterialTheme.PURE_BLACK);

        double elapsedSeconds = (System.nanoTime() - startTimeNanos) / 1_000_000_000.0;
        for (CrystalParticle crystal : crystals) {
            crystal.update(deltaSeconds, width, height);
            crystal.render(context, elapsedSeconds);
        }
    }
}
