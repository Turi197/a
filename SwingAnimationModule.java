package com.zerox.client.module.modules.render;

import com.zerox.client.module.Category;
import com.zerox.client.module.Module;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.RotationAxis;

public class SwingAnimationModule extends Module {
    private final ModuleSetting mode = addAndReturn(ModuleSetting.mode("Style", "Smooth", "Spin", "Dip"));
    private final ModuleSetting swingSpeed = addAndReturn(ModuleSetting.number("Speed", 1.0, 0.4, 2.5, 0.1));

    public SwingAnimationModule() {
        super("SwingAnimation", "Customizes first-person hand swing motion and speed", Category.RENDER);
    }

    private ModuleSetting addAndReturn(ModuleSetting setting) {
        addSetting(setting);
        return setting;
    }

    public float getSpeedMultiplier() {
        return isEnabled() ? (float) swingSpeed.getNumberValue() : 1.0f;
    }

    public void applySwing(MatrixStack matrices, float swingProgress) {
        if (!isEnabled() || matrices == null || swingProgress <= 0.0f) {
            return;
        }
        String style = mode.getModeValue();
        switch (style) {
            case "Spin" -> matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(-swingProgress * 360.0f));
            case "Dip" -> {
                float dip = (float) Math.sin(swingProgress * Math.PI) * 0.22f;
                matrices.translate(0.0f, -dip, -dip * 0.5f);
            }
            default -> {
                float arc = (float) Math.sin(swingProgress * Math.PI);
                matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(arc * 24.0f));
            }
        }
    }
}
