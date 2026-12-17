package com.zerox.client.module.modules.render;

import com.zerox.client.gui.MaterialTheme;
import com.zerox.client.module.Category;
import com.zerox.client.module.Module;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;
import org.joml.Vector4f;

public class EspModule extends Module {
    private final ModuleSetting glow = addAndReturn(ModuleSetting.bool("Glow", true));
    private final ModuleSetting box2d = addAndReturn(ModuleSetting.bool("2D", true));
    private final ModuleSetting box3d = addAndReturn(ModuleSetting.bool("Box3D", true));
    private final ModuleSetting playersOnly = addAndReturn(ModuleSetting.bool("PlayersOnly", true));

    public EspModule() {
        super("ESP", "Highlights entities via Glow, 2D screen box & 3D wireframe box", Category.RENDER);
    }

    private ModuleSetting addAndReturn(ModuleSetting setting) {
        addSetting(setting);
        return setting;
    }

    public boolean isGlowEnabled() {
        return isEnabled() && glow.isEnabled();
    }

    public boolean shouldTrackEntity(Entity entity, LivingEntity self) {
        if (!(entity instanceof LivingEntity living) || living == self || !living.isAlive()) {
            return false;
        }
        return !playersOnly.isEnabled() || (living instanceof PlayerEntity);
    }

    @Override
    protected void onTick() {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.world == null || client.player == null) {
            return;
        }
        if (glow.isEnabled()) {
            for (Entity entity : client.world.getEntities()) {
                if (shouldTrackEntity(entity, client.player)) {
                    entity.setGlowing(true);
                }
            }
        }
    }

    @Override
    protected void onDisable() {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.world != null) {
            for (Entity entity : client.world.getEntities()) {
                if (entity.isGlowing()) {
                    entity.setGlowing(false);
                }
            }
        }
    }

    public void renderOverlay(DrawContext context, TextRenderer textRenderer, Matrix4f viewProjection, int screenWidth, int screenHeight, float tickDelta) {
        if (!isEnabled() || (!box2d.isEnabled() && !box3d.isEnabled())) {
            return;
        }
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.world == null || client.player == null) {
            return;
        }

        Vec3d camPos = client.gameRenderer.getCamera().getPos();
        for (Entity entity : client.world.getEntities()) {
            if (!shouldTrackEntity(entity, client.player)) {
                continue;
            }
            Box b = entity.getBoundingBox();
            double ix = net.minecraft.util.math.MathHelper.lerp(tickDelta, entity.lastRenderX, entity.getX()) - entity.getX();
            double iy = net.minecraft.util.math.MathHelper.lerp(tickDelta, entity.lastRenderY, entity.getY()) - entity.getY();
            double iz = net.minecraft.util.math.MathHelper.lerp(tickDelta, entity.lastRenderZ, entity.getZ()) - entity.getZ();
            Box interp = b.offset(ix, iy, iz);

            Vec3d[] corners = {
                    new Vec3d(interp.minX, interp.minY, interp.minZ),
                    new Vec3d(interp.maxX, interp.minY, interp.minZ),
                    new Vec3d(interp.minX, interp.maxY, interp.minZ),
                    new Vec3d(interp.maxX, interp.maxY, interp.minZ),
                    new Vec3d(interp.minX, interp.minY, interp.maxZ),
                    new Vec3d(interp.maxX, interp.minY, interp.maxZ),
                    new Vec3d(interp.minX, interp.maxY, interp.maxZ),
                    new Vec3d(interp.maxX, interp.maxY, interp.maxZ)
            };

            float minX = Float.MAX_VALUE;
            float minY = Float.MAX_VALUE;
            float maxX = -Float.MAX_VALUE;
            float maxY = -Float.MAX_VALUE;
            int[] sx = new int[8];
            int[] sy = new int[8];
            boolean anyVisible = false;

            for (int i = 0; i < 8; i++) {
                Vec3d rel = corners[i].subtract(camPos);
                Vector4f clip = new Vector4f((float) rel.x, (float) rel.y, (float) rel.z, 1.0f).mul(viewProjection);
                if (clip.w > 0.001f) {
                    anyVisible = true;
                    float ndcX = clip.x / clip.w;
                    float ndcY = clip.y / clip.w;
                    int px = Math.round((ndcX * 0.5f + 0.5f) * screenWidth);
                    int py = Math.round((0.5f - ndcY * 0.5f) * screenHeight);
                    sx[i] = px;
                    sy[i] = py;
                    minX = Math.min(minX, px);
                    minY = Math.min(minY, py);
                    maxX = Math.max(maxX, px);
                    maxY = Math.max(maxY, py);
                } else {
                    sx[i] = Integer.MIN_VALUE;
                    sy[i] = Integer.MIN_VALUE;
                }
            }

            if (!anyVisible) {
                continue;
            }

            int color = MaterialTheme.PRIMARY_BLUE;

            if (box3d.isEnabled()) {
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
                        drawLine(context, x0, y0, x1, y1, color);
                    }
                }
            }

            if (box2d.isEnabled() && maxX > minX && maxY > minY) {
                int left = Math.max(0, Math.round(minX));
                int top = Math.max(0, Math.round(minY));
                int right = Math.min(screenWidth, Math.round(maxX));
                int bottom = Math.min(screenHeight, Math.round(maxY));
                if (right > left && bottom > top) {
                    context.fill(left, top, right, top + 1, color);
                    context.fill(left, bottom - 1, right, bottom, color);
                    context.fill(left, top, left + 1, bottom, color);
                    context.fill(right - 1, top, right, bottom, color);

                    String tag = entity.getName().getString() + " [" + String.format(java.util.Locale.ROOT, "%.1fm", client.player.distanceTo(entity)) + "]";
                    context.drawTextWithShadow(textRenderer, tag, left, Math.max(2, top - 11), MaterialTheme.CRYSTAL_WHITE);
                }
            }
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
