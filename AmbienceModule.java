package com.zerox.client.module.modules.render;

import com.zerox.client.gui.MaterialTheme;
import com.zerox.client.module.Category;
import com.zerox.client.module.Module;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.world.World;

public class AmbienceModule extends Module {
    private final ModuleSetting customTime = addAndReturn(ModuleSetting.bool("CustomTime", true));
    private final ModuleSetting timeOfDay = addAndReturn(ModuleSetting.number("Time", 13000.0, 0.0, 24000.0, 1000.0));
    private final ModuleSetting clearWeather = addAndReturn(ModuleSetting.bool("ClearWeather", true));
    private final ModuleSetting tintOverlay = addAndReturn(ModuleSetting.bool("MoodTint", false));
    private final ModuleSetting tintStrength = addAndReturn(ModuleSetting.number("TintAlpha", 0.08, 0.02, 0.25, 0.02));

    public AmbienceModule() {
        super("Ambience", "Controls world time, clear weather & atmospheric mood tint", Category.RENDER);
    }

    private ModuleSetting addAndReturn(ModuleSetting setting) {
        addSetting(setting);
        return setting;
    }

    @Override
    protected void onTick() {
        if (!isEnabled()) {
            return;
        }
        MinecraftClient client = MinecraftClient.getInstance();
        World world = client.world;
        if (world == null) {
            return;
        }

        if (customTime.isEnabled()) {
            long targetTime = Math.round(timeOfDay.getNumberValue()) % 24000L;
            world.setTimeOfDay(targetTime);
        }

        if (clearWeather.isEnabled()) {
            world.setRainGradient(0.0f);
            world.setThunderGradient(0.0f);
        }
    }

    public void renderMoodTint(DrawContext context, int screenWidth, int screenHeight) {
        if (!isEnabled() || !tintOverlay.isEnabled()) {
            return;
        }
        double timeSec = System.nanoTime() / 1_000_000_000.0;
        float shimmer = 0.5f + 0.5f * (float) Math.sin(timeSec * 1.4);
        int baseTint = MaterialTheme.lerpColor(MaterialTheme.PRIMARY_CONTAINER, MaterialTheme.PRIMARY_BLUE, shimmer * 0.45f);
        int tinted = MaterialTheme.withAlpha(baseTint, (float) tintStrength.getNumberValue());
        context.fill(0, 0, screenWidth, screenHeight, tinted);
    }
}
