package com.zerox.client.module.modules.movement;

import com.zerox.client.bypass.AntiCheatBypassManager;
import com.zerox.client.module.Category;
import com.zerox.client.module.Module;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.util.math.Vec3d;

public class VelocityModule extends Module {
    private final AntiCheatBypassManager bypassManager;
    private final ModuleSetting horizontalFactor = addAndReturn(ModuleSetting.number("Horizontal", 0.0, 0.0, 1.0, 0.05));
    private final ModuleSetting verticalFactor = addAndReturn(ModuleSetting.number("Vertical", 0.0, 0.0, 1.0, 0.05));

    private Vec3d previousVelocity = Vec3d.ZERO;

    public VelocityModule(AntiCheatBypassManager bypassManager) {
        super("Velocity", "Dampens knockback impulses while respecting AC profile", Category.MOVEMENT);
        this.bypassManager = bypassManager;
    }

    private ModuleSetting addAndReturn(ModuleSetting setting) {
        addSetting(setting);
        return setting;
    }

    @Override
    protected void onTick() {
        ClientPlayerEntity player = MinecraftClient.getInstance().player;
        if (player == null) {
            return;
        }

        Vec3d current = player.getVelocity();
        Vec3d delta = current.subtract(previousVelocity);

        // Detect sudden horizontal/vertical impulse (e.g., knockback)
        if (delta.horizontalLengthSquared() > 0.08 && !player.isOnGround()) {
            double hScale = horizontalFactor.getNumberValue();
            double vScale = verticalFactor.getNumberValue();
            if (bypassManager != null) {
                switch (bypassManager.getActiveMode()) {
                    case GRIM -> {
                        hScale = Math.max(hScale, 0.65);
                        vScale = Math.max(vScale, 0.85);
                    }
                    case MATRIX, VULCAN, POLAR -> {
                        hScale = Math.max(hScale, 0.50);
                        vScale = Math.max(vScale, 0.75);
                    }
                    case VANILLA -> {
                    }
                }
            }
            Vec3d dampened = new Vec3d(
                    previousVelocity.x + delta.x * hScale,
                    previousVelocity.y + delta.y * vScale,
                    previousVelocity.z + delta.z * hScale
            );
            player.setVelocity(dampened);
            current = player.getVelocity();
        }

        previousVelocity = current;
    }
}
