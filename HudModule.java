package com.zerox.client.module.modules.render;

import com.zerox.client.ZeroXClient;
import com.zerox.client.bypass.AntiCheatBypassManager;
import com.zerox.client.gui.MaterialTheme;
import com.zerox.client.gui.RenderUtils;
import com.zerox.client.module.Category;
import com.zerox.client.module.Module;
import com.zerox.client.module.ModuleManager;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import java.util.ArrayList;
import java.util.List;

public class HudModule extends Module {
    private final ModuleManager moduleManager;
    private final AntiCheatBypassManager bypassManager;
    private final ModuleSetting showArrayList = addAndReturn(ModuleSetting.bool("ArrayList", true));

    public HudModule(ModuleManager moduleManager, AntiCheatBypassManager bypassManager) {
        super("HUD", "Displays Material 3 watermark, active AC mode & enabled modules list", Category.RENDER);
        this.moduleManager = moduleManager;
        this.bypassManager = bypassManager;
        setEnabled(true);
    }

    private ModuleSetting addAndReturn(ModuleSetting setting) {
        addSetting(setting);
        return setting;
    }

    public void renderHud(DrawContext context, TextRenderer textRenderer) {
        if (!isEnabled()) {
            return;
        }
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player == null) {
            return;
        }

        String acName = bypassManager != null ? bypassManager.getActiveMode().getLabel() : "Vanilla";
        String watermark = ZeroXClient.MOD_NAME + "  |  AC: " + acName + "  |  FPS: " + client.getCurrentFps();
        int wmW = textRenderer.getWidth(watermark) + 16;

        RenderUtils.fillRoundedRect(context, 8, 8, wmW, 20, 8, MaterialTheme.SURFACE_CONTAINER_LOW);
        RenderUtils.drawRoundedOutline(context, 8, 8, wmW, 20, 8, 1, MaterialTheme.OUTLINE_ACTIVE);
        context.drawTextWithShadow(textRenderer, watermark, 16, 14, MaterialTheme.ON_SURFACE);

        if (showArrayList.isEnabled() && moduleManager != null) {
            List<Module> active = new ArrayList<>();
            for (Module m : moduleManager.getModules()) {
                if (m.isEnabled() && m != this) {
                    active.add(m);
                }
            }
            active.sort((a, b) -> Integer.compare(textRenderer.getWidth(b.getName()), textRenderer.getWidth(a.getName())));

            int screenW = client.getWindow().getScaledWidth();
            int y = 8;
            for (Module m : active) {
                String label = m.getName();
                int w = textRenderer.getWidth(label) + 12;
                int x = screenW - w - 8;
                RenderUtils.fillRoundedRect(context, x, y, w, 16, 6, MaterialTheme.SURFACE_CONTAINER_LOW);
                context.drawTextWithShadow(textRenderer, label, x + 6, y + 4, MaterialTheme.PRIMARY_BLUE);
                y += 18;
            }
        }
    }
}
