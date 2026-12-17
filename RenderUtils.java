package com.zerox.client.gui;

import net.minecraft.client.gui.DrawContext;

public final class RenderUtils {
    private RenderUtils() {
    }

    /**
     * Draws an approximated rounded rectangle using layered horizontal spans.
     * Works directly with DrawContext.fill without requiring custom shaders.
     */
    public static void fillRoundedRect(DrawContext context, int x, int y, int width, int height, int radius, int color) {
        if (width <= 0 || height <= 0) {
            return;
        }
        int r = Math.max(0, Math.min(radius, Math.min(width / 2, height / 2)));
        if (r == 0) {
            context.fill(x, y, x + width, y + height, color);
            return;
        }

        // Core middle block without top/bottom corner caps
        context.fill(x, y + r, x + width, y + height - r, color);

        // Top and bottom rounded caps row-by-row
        for (int dy = 0; dy < r; dy++) {
            float normY = (r - dy - 0.5f) / r;
            float span = r * (float) Math.sqrt(Math.max(0.0f, 1.0f - normY * normY));
            int inset = Math.max(0, Math.min(r, r - Math.round(span)));
            int rowLeft = x + inset;
            int rowRight = x + width - inset;
            if (rowRight > rowLeft) {
                context.fill(rowLeft, y + dy, rowRight, y + dy + 1, color);
                context.fill(rowLeft, y + height - 1 - dy, rowRight, y + height - dy, color);
            }
        }
    }

    /**
     * Draws a crisp rounded outline frame around a rounded bounds box.
     */
    public static void drawRoundedOutline(DrawContext context, int x, int y, int width, int height, int radius, int thickness, int color) {
        if (width <= 0 || height <= 0 || thickness <= 0) {
            return;
        }
        int r = Math.max(0, Math.min(radius, Math.min(width / 2, height / 2)));
        int t = Math.min(thickness, Math.min(width / 2, height / 2));

        // Top and bottom border bars inside corner inset
        context.fill(x + r, y, x + width - r, y + t, color);
        context.fill(x + r, y + height - t, x + width - r, y + height, color);

        // Left and right border bars between top and bottom corner caps
        if (height - 2 * r > 0) {
            context.fill(x, y + r, x + t, y + height - r, color);
            context.fill(x + width - t, y + r, x + width, y + height - r, color);
        }

        // Corner arc segments
        for (int dy = 0; dy < r; dy++) {
            float outerNorm = (r - dy - 0.5f) / r;
            float outerSpan = r * (float) Math.sqrt(Math.max(0.0f, 1.0f - outerNorm * outerNorm));
            int outerInset = Math.max(0, Math.min(r, r - Math.round(outerSpan)));

            int innerRadius = Math.max(0, r - t);
            int innerInset;
            if (dy < t || dy >= r - innerRadius) {
                innerInset = r;
            } else {
                int innerDy = dy - t;
                float innerNorm = (innerRadius - innerDy - 0.5f) / (float) innerRadius;
                float innerSpan = innerRadius * (float) Math.sqrt(Math.max(0.0f, 1.0f - innerNorm * innerNorm));
                innerInset = t + Math.max(0, Math.min(innerRadius, innerRadius - Math.round(innerSpan)));
            }

            if (innerInset > outerInset) {
                // Top-left & bottom-left
                context.fill(x + outerInset, y + dy, x + innerInset, y + dy + 1, color);
                context.fill(x + outerInset, y + height - 1 - dy, x + innerInset, y + height - dy, color);

                // Top-right & bottom-right
                context.fill(x + width - innerInset, y + dy, x + width - outerInset, y + dy + 1, color);
                context.fill(x + width - innerInset, y + height - 1 - dy, x + width - outerInset, y + height - dy, color);
            }
        }
    }

    /**
     * Draws a faceted 4-point diamond/crystal polygon using horizontal scanlines.
     */
    public static void fillDiamond(DrawContext context, float cx, float cy, float halfWidth, float halfHeight, int color) {
        int minY = Math.round(cy - halfHeight);
        int maxY = Math.round(cy + halfHeight);
        if (maxY <= minY || halfWidth <= 0.2f || halfHeight <= 0.2f) {
            return;
        }

        for (int py = minY; py <= maxY; py++) {
            float dy = Math.abs((py + 0.5f) - cy);
            float ratio = 1.0f - Math.min(1.0f, dy / halfHeight);
            float span = halfWidth * ratio;
            int x0 = Math.round(cx - span);
            int x1 = Math.round(cx + span);
            if (x1 > x0) {
                context.fill(x0, py, x1, py + 1, color);
            }
        }
    }
}
