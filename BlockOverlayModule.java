package com.zerox.client.module.modules.render;

import com.zerox.client.gui.MaterialTheme;
import com.zerox.client.module.Category;
import com.zerox.client.module.Module;
import net.minecraft.block.BlockState;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.shape.VoxelShape;
import org.joml.Matrix4f;
import org.joml.Vector4f;

public class BlockOverlayModule extends Module {
    private final ModuleSetting outline3d = addAndReturn(ModuleSetting.bool("Box3D", true));
    private final ModuleSetting card2d = addAndReturn(ModuleSetting.bool("InfoCard", true));
    private final ModuleSetting shimmerAccent = addAndReturn(ModuleSetting.bool("Shimmer", true));

    public BlockOverlayModule() {
        super("BlockOverlay", "Highlights targeted block outline and displays block info card", Category.RENDER);
    }

    private ModuleSetting addAndReturn(ModuleSetting setting) {
        addSetting(setting);
        return setting;
    }

    public void renderOverlay(DrawContext context, TextRenderer textRenderer, Matrix4f viewProjection, int screenWidth, int screenHeight) {
        if (!isEnabled()) {
            return;
        }
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player == null || client.world == null || client.crosshairTarget == null) {
            return;
        }
        if (client.crosshairTarget.getType() != HitResult.Type.BLOCK) {
            return;
        }

        BlockHitResult hit = (BlockHitResult) client.crosshairTarget;
        BlockPos pos = hit.getBlockPos();
        BlockState state = client.world.getBlockState(pos);
        if (state.isAir()) {
            return;
        }

        double timeSec = System.nanoTime() / 1_000_000_000.0;
        float wave = 0.5f + 0.5f * (float) Math.sin(timeSec * 3.6);
        int accent = shimmerAccent.isEnabled()
                ? MaterialTheme.lerpColor(MaterialTheme.PRIMARY_BLUE, MaterialTheme.CRYSTAL_WHITE, wave)
                : MaterialTheme.PRIMARY_BLUE;

        Vec3d camPos = client.gameRenderer.getCamera().getPos();
        VoxelShape shape = state.getOutlineShape(client.world, pos);
        Box box = shape.isEmpty()
                ? new Box(pos)
                : shape.getBoundingBox().offset(pos);

        if (outline3d.isEnabled()) {
            Vec3d[] corners = {
                    new Vec3d(box.minX, box.minY, box.minZ),
                    new Vec3d(box.maxX, box.minY, box.minZ),
                    new Vec3d(box.minX, box.maxY, box.minZ),
                    new Vec3d(box.maxX, box.maxY, box.minZ),
                    new Vec3d(box.minX, box.minY, box.maxZ),
                    new Vec3d(box.maxX, box.minY, box.maxZ),
                    new Vec3d(box.minX, box.maxY, box.maxZ),
                    new Vec3d(box.maxX, box.maxY, box.maxZ)
            };

            int[] sx = new int[8];
            int[] sy = new int[8];
            for (int i = 0; i < 8; i++) {
                Vec3d rel = corners[i].subtract(camPos);
                Vector4f clip = new Vector4f((float) rel.x, (float) rel.y, (float) rel.z, 1.0f).mul(viewProjection);
                if (clip.w > 0.001f) {
                    sx[i] = Math.round(((clip.x / clip.w) * 0.5f + 0.5f) * screenWidth);
                    sy[i] = Math.round((0.5f - (clip.y / clip.w) * 0.5f) * screenHeight);
                } else {
                    sx[i] = Integer.MIN_VALUE;
                    sy[i] = Integer.MIN_VALUE;
                }
            }

            int[][] edges = {
                    {0, 1}, {1, 3}, {3, 2}, {2, 0},
                    {4, 5}, {5, 7}, {7, 6}, {6, 4},
                    {0, 4}, {1, 5}, {2, 6}, {3, 7}
            };
            for (int[] edge : edges) {
                int x0 = sx[edge[0]];
                int y0 = sy[edge[0]];
                int x1 = sx[edge[1]];
                int y1 = sy[edge[1]];
                if (x0 != Integer.MIN_VALUE && x1 != Integer.MIN_VALUE) {
                    drawLine(context, x0, y0, x1, y1, accent);
                }
            }
        }

        if (card2d.isEnabled() && textRenderer != null) {
            String blockName = state.getBlock().getName().getString();
            String coords = pos.getX() + ", " + pos.getY() + ", " + pos.getZ();
            int cx = screenWidth / 2 + 12;
            int cy = screenHeight / 2 - 14;
            int w = Math.max(textRenderer.getWidth(blockName), textRenderer.getWidth(coords)) + 12;
            context.fill(cx, cy, cx + w, cy + 22, MaterialTheme.SURFACE_CONTAINER_LOW);
            context.fill(cx, cy, cx + w, cy + 1, accent);
            context.drawTextWithShadow(textRenderer, blockName, cx + 6, cy + 4, MaterialTheme.ON_SURFACE);
            context.drawText(textRenderer, coords, cx + 6, cy + 13, MaterialTheme.ON_SURFACE_VARIANT, false);
        }
    }

    private void drawLine(DrawContext context, int x0, int y0, int x1, int y1, int color) {
        int steps = Math.max(1, Math.max(Math.abs(x1 - x0), Math.abs(y1 - y0)));
        for (int i = 0; i <= steps; i++) {
            float t = (float) i / steps;
            int px = Math.round(x0 + (x1 - x0) * t);
            int py = Math.round(y0 + (y1 - y0) * t);
            context.fill(px, py, px + 1, py + 1, color);
        }
    }
}
