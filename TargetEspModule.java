package com.zerox.client.module.modules.render;

import com.zerox.client.gui.MaterialTheme;
import com.zerox.client.gui.RenderUtils;
import com.zerox.client.module.Category;
import com.zerox.client.module.Module;
import com.zerox.client.module.modules.combat.KillAuraModule;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;
import org.joml.Vector4f;

public class TargetEspModule extends Module {
    private final KillAuraModule killAuraModule;
    private final ModuleSetting radius = addAndReturn(ModuleSetting.number("Radius", 14.0, 6.0, 28.0, 1.0));

    public TargetEspModule(KillAuraModule killAuraModule) {
        super("TargetESP", "Renders an animated shimmering diamond indicator around current target", Category.RENDER);
        this.killAuraModule = killAuraModule;
    }

    private ModuleSetting addAndReturn(ModuleSetting setting) {
        addSetting(setting);
        return setting;
    }

    public LivingEntity resolveTarget(MinecraftClient client) {
        if (killAuraModule != null && killAuraModule.isEnabled() && killAuraModule.getCurrentTarget() != null) {
            return killAuraModule.getCurrentTarget();
        }
        if (client.player == null || client.world == null) {
            return null;
        }
        LivingEntity nearest = null;
        double bestDistSq = 36.0;
        for (Entity entity : client.world.getEntities()) {
            if (entity instanceof PlayerEntity playerEntity && playerEntity != client.player && playerEntity.isAlive()) {
                double dSq = client.player.squaredDistanceTo(playerEntity);
                if (dSq < bestDistSq) {
                    bestDistSq = dSq;
                    nearest = playerEntity;
                }
            }
        }
        return nearest;
    }

    public void renderOverlay(DrawContext context, Matrix4f viewProjection, int screenWidth, int screenHeight, float tickDelta) {
        if (!isEnabled()) {
            return;
        }
        MinecraftClient client = MinecraftClient.getInstance();
        LivingEntity target = resolveTarget(client);
        if (target == null) {
            return;
        }

        double ix = MathHelper.lerp(tickDelta, target.lastRenderX, target.getX());
        double iy = MathHelper.lerp(tickDelta, target.lastRenderY, target.getY()) + target.getHeight() * 0.5;
        double iz = MathHelper.lerp(tickDelta, target.lastRenderZ, target.getZ());

        Vec3d camPos = client.gameRenderer.getCamera().getPos();
        Vec3d rel = new Vec3d(ix, iy, iz).subtract(camPos);
        Vector4f clip = new Vector4f((float) rel.x, (float) rel.y, (float) rel.z, 1.0f).mul(viewProjection);
        if (clip.w <= 0.001f) {
            return;
        }

        int cx = Math.round(((clip.x / clip.w) * 0.5f + 0.5f) * screenWidth);
        int cy = Math.round((0.5f - (clip.y / clip.w) * 0.5f) * screenHeight);

        double timeSec = System.nanoTime() / 1_000_000_000.0;
        float shimmer = 0.5f + 0.5f * (float) Math.sin(timeSec * 4.2);
        int color = MaterialTheme.lerpColor(MaterialTheme.PRIMARY_BLUE, MaterialTheme.CRYSTAL_WHITE, shimmer);

        float r = (float) radius.getNumberValue() + 2.0f * (float) Math.sin(timeSec * 6.0);
        RenderUtils.fillDiamond(context, cx, cy, r * 0.45f, r, MaterialTheme.withAlpha(color, 0.28f));
        RenderUtils.fillDiamond(context, cx, cy, r * 0.22f, r * 0.5f, color);
    }
}
