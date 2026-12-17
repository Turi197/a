package com.zerox.client.mixin;

import com.zerox.client.ZeroXClient;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.GameRenderer;
import net.minecraft.client.render.RenderTickCounter;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GameRenderer.class)
public class GameRendererMixin {
    @Inject(method = "render", at = @At("RETURN"))
    private void zerox$onRenderOverlays(RenderTickCounter tickCounter, boolean tick, CallbackInfo ci) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client == null || client.player == null || client.world == null || client.currentScreen != null) {
            return;
        }
        var mm = ZeroXClient.getModuleManager();
        if (mm == null) {
            return;
        }
        int w = client.getWindow().getScaledWidth();
        int h = client.getWindow().getScaledHeight();
        float delta = tickCounter.getTickDelta(true);
        Matrix4f identity = new Matrix4f();
        DrawContext drawContext = new DrawContext(client, client.getBufferBuilders().getEntityVertexConsumers());

        if (mm.getAmbienceModule() != null) {
            mm.getAmbienceModule().renderMoodTint(drawContext, w, h);
        }
        if (mm.getEspModule() != null) {
            mm.getEspModule().renderOverlay(drawContext, client.textRenderer, identity, w, h, delta);
        }
        if (mm.getTargetEspModule() != null) {
            mm.getTargetEspModule().renderOverlay(drawContext, identity, w, h, delta);
        }
        if (mm.getBlockOverlayModule() != null) {
            mm.getBlockOverlayModule().renderOverlay(drawContext, client.textRenderer, identity, w, h);
        }
        drawContext.draw();
    }
}
