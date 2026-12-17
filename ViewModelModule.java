package com.zerox.client.module.modules.render;

import com.zerox.client.module.Category;
import com.zerox.client.module.Module;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Arm;

public class ViewModelModule extends Module {
    private final ModuleSetting scale = addAndReturn(ModuleSetting.number("Scale", 1.0, 0.5, 1.8, 0.05));
    private final ModuleSetting offsetX = addAndReturn(ModuleSetting.number("PosX", 0.0, -0.5, 0.5, 0.02));
    private final ModuleSetting offsetY = addAndReturn(ModuleSetting.number("PosY", 0.0, -0.5, 0.5, 0.02));
    private final ModuleSetting offsetZ = addAndReturn(ModuleSetting.number("PosZ", 0.0, -0.5, 0.5, 0.02));

    public ViewModelModule() {
        super("ViewModel", "Adjusts first-person held item position and scale", Category.RENDER);
    }

    private ModuleSetting addAndReturn(ModuleSetting setting) {
        addSetting(setting);
        return setting;
    }

    public void applyTransform(MatrixStack matrices, Arm arm) {
        if (!isEnabled() || matrices == null) {
            return;
        }
        double sideSign = (arm == Arm.RIGHT) ? 1.0 : -1.0;
        matrices.translate(offsetX.getNumberValue() * sideSign, offsetY.getNumberValue(), offsetZ.getNumberValue());
        float s = (float) scale.getNumberValue();
        matrices.scale(s, s, s);
    }
}
