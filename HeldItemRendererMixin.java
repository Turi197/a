package com.zerox.client.mixin;

import com.zerox.client.ZeroXClient;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.item.HeldItemRenderer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Arm;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(HeldItemRenderer.class)
public class HeldItemRendererMixin {
    @Inject(
            method = "renderFirstPersonItem",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/render/item/HeldItemRenderer;applySwingOffset(Lnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/util/Arm;F)V"
            )
    )
    private void zerox$onFirstPersonItem(
            net.minecraft.client.network.AbstractClientPlayerEntity player,
            float tickDelta,
            float pitch,
            net.minecraft.util.Hand hand,
            float swingProgress,
            ItemStack item,
            float equipProgress,
            MatrixStack matrices,
            VertexConsumerProvider vertexConsumers,
            int light,
            CallbackInfo ci
    ) {
        var mm = ZeroXClient.getModuleManager();
        if (mm == null) {
            return;
        }
        Arm arm = (hand == net.minecraft.util.Hand.MAIN_HAND) ? player.getMainArm() : player.getMainArm().getOpposite();
        if (mm.getViewModelModule() != null) {
            mm.getViewModelModule().applyTransform(matrices, arm);
        }
        if (mm.getSwingAnimationModule() != null) {
            mm.getSwingAnimationModule().applySwing(matrices, swingProgress);
        }
    }
}
