package com.zerox.client.gui;

import com.zerox.client.ZeroXClient;
import com.zerox.client.audio.MusicPlayerManager;
import com.zerox.client.bypass.AntiCheatBypassManager;
import com.zerox.client.config.ConfigManager;
import com.zerox.client.module.Category;
import com.zerox.client.module.Module;
import com.zerox.client.module.Module.ModuleSetting;
import com.zerox.client.module.ModuleManager;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;
import java.util.List;

public class MaterialClickGuiScreen extends Screen {
    private static final int FRAME_RADIUS = 18;
    private static final int CARD_RADIUS = 12;
    private static final int PILL_RADIUS = 14;
    private static final String[] PRESET_PROFILES = {"default", "legit", "rage", "crystal"};

    private final ModuleManager moduleManager;
    private final CrystalBackground crystalBackground = new CrystalBackground();

    private Category selectedCategory = Category.COMBAT;
    private Module expandedModule = null;
    private int presetIndex = 0;
    private String statusMessage = "";
    private long lastFrameNanos = System.nanoTime();

    private int frameX;
    private int frameY;
    private int frameW;
    private int frameH;

    private int bypassBadgeX;
    private int bypassBadgeY;
    private int bypassBadgeW;
    private int bypassBadgeH;

    private int saveBtnX, saveBtnY, saveBtnW, saveBtnH;
    private int playBtnX, playBtnY, playBtnW, playBtnH;
    private int nextBtnX, nextBtnY, nextBtnW, nextBtnH;
    private int scanBtnX, scanBtnY, scanBtnW, scanBtnH;
    private int loadBtnX, loadBtnY, loadBtnW, loadBtnH;
    private int presetBtnX, presetBtnY, presetBtnW, presetBtnH;

    public MaterialClickGuiScreen(ModuleManager moduleManager) {
        super(Text.literal(ZeroXClient.MOD_NAME + " ClickGUI"));
        this.moduleManager = moduleManager;
        ConfigManager cm = moduleManager != null ? moduleManager.getConfigManager() : null;
        if (cm != null && cm.getActiveConfigName() != null) {
            for (int i = 0; i < PRESET_PROFILES.length; i++) {
                if (PRESET_PROFILES[i].equalsIgnoreCase(cm.getActiveConfigName())) {
                    this.presetIndex = i;
                    break;
                }
            }
        }
    }

    @Override
    public boolean shouldPause() {
        return false;
    }

    @Override
    public void renderBackground(DrawContext context, int mouseX, int mouseY, float delta) {
        long now = System.nanoTime();
        float deltaSeconds = Math.max(0.001f, Math.min(0.1f, (now - lastFrameNanos) / 1_000_000_000.0f));
        lastFrameNanos = now;

        crystalBackground.render(context, this.width, this.height, deltaSeconds);
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        this.renderBackground(context, mouseX, mouseY, delta);

        this.frameW = Math.min(660, Math.max(390, this.width - 52));
        this.frameH = Math.min(440, Math.max(270, this.height - 48));
        this.frameX = (this.width - this.frameW) / 2;
        this.frameY = (this.height - this.frameH) / 2;

        RenderUtils.fillRoundedRect(context, frameX, frameY, frameW, frameH, FRAME_RADIUS, MaterialTheme.SURFACE_CONTAINER_LOW);
        RenderUtils.drawRoundedOutline(context, frameX, frameY, frameW, frameH, FRAME_RADIUS, 1, MaterialTheme.OUTLINE_VARIANT);

        int headerHeight = 46;
        int headerX = frameX + 14;
        int headerY = frameY + 12;
        int headerW = frameW - 28;

        RenderUtils.fillRoundedRect(context, headerX, headerY, headerW, headerHeight, CARD_RADIUS, MaterialTheme.SURFACE_CONTAINER);
        context.drawTextWithShadow(this.textRenderer, ZeroXClient.MOD_NAME, headerX + 14, headerY + 11, MaterialTheme.ON_SURFACE);
        String subText = statusMessage.isEmpty() ? "LMB: Toggle • RMB: Settings" : statusMessage;
        context.drawText(this.textRenderer, subText, headerX + 14, headerY + 25, MaterialTheme.ON_SURFACE_VARIANT, false);

        AntiCheatBypassManager bypassManager = moduleManager.getBypassManager();
        String bypassLabel = "AC: " + bypassManager.getActiveMode().getLabel();
        this.bypassBadgeW = this.textRenderer.getWidth(bypassLabel) + 18;
        this.bypassBadgeH = 22;
        this.bypassBadgeY = headerY + 12;
        this.bypassBadgeX = headerX + headerW - this.bypassBadgeW - 10;

        boolean badgeHovered = isInside(mouseX, mouseY, bypassBadgeX, bypassBadgeY, bypassBadgeW, bypassBadgeH);
        int badgeColor = badgeHovered ? MaterialTheme.SURFACE_CONTAINER_HIGHEST : MaterialTheme.PRIMARY_CONTAINER;
        RenderUtils.fillRoundedRect(context, bypassBadgeX, bypassBadgeY, bypassBadgeW, bypassBadgeH, PILL_RADIUS, badgeColor);
        RenderUtils.drawRoundedOutline(context, bypassBadgeX, bypassBadgeY, bypassBadgeW, bypassBadgeH, PILL_RADIUS, 1, MaterialTheme.OUTLINE_ACTIVE);
        context.drawText(this.textRenderer, bypassLabel, bypassBadgeX + 9, bypassBadgeY + 7, MaterialTheme.ON_PRIMARY_CONTAINER, false);

        String countBadge = "Mods: " + moduleManager.getModules().size();
        int countW = this.textRenderer.getWidth(countBadge) + 16;
        int countX = bypassBadgeX - countW - 8;
        RenderUtils.fillRoundedRect(context, countX, bypassBadgeY, countW, bypassBadgeH, PILL_RADIUS, MaterialTheme.SURFACE_CONTAINER_HIGH);
        context.drawText(this.textRenderer, countBadge, countX + 8, bypassBadgeY + 7, MaterialTheme.ON_SURFACE_VARIANT, false);

        int railX = frameX + 14;
        int railY = headerY + headerHeight + 12;
        int railW = 138;
        int railH = frameY + frameH - railY - 14;

        RenderUtils.fillRoundedRect(context, railX, railY, railW, railH, CARD_RADIUS, MaterialTheme.SURFACE_CONTAINER);
        RenderUtils.drawRoundedOutline(context, railX, railY, railW, railH, CARD_RADIUS, 1, MaterialTheme.OUTLINE_VARIANT);

        Category[] categories = Category.values();
        int pillY = railY + 10;
        int pillH = 28;
        int pillGap = 5;
        for (Category category : categories) {
            int pillX = railX + 8;
            int pillW = railW - 16;
            boolean active = category == selectedCategory;
            boolean hovered = isInside(mouseX, mouseY, pillX, pillY, pillW, pillH);

            int bgColor = active
                    ? MaterialTheme.PRIMARY_CONTAINER
                    : (hovered ? MaterialTheme.SURFACE_CONTAINER_HIGH : MaterialTheme.SURFACE_CONTAINER);
            int textColor = active
                    ? MaterialTheme.ON_PRIMARY_CONTAINER
                    : (hovered ? MaterialTheme.ON_SURFACE : MaterialTheme.ON_SURFACE_VARIANT);

            RenderUtils.fillRoundedRect(context, pillX, pillY, pillW, pillH, PILL_RADIUS, bgColor);
            if (active) {
                RenderUtils.drawRoundedOutline(context, pillX, pillY, pillW, pillH, PILL_RADIUS, 1, MaterialTheme.OUTLINE_ACTIVE);
            }
            context.drawText(this.textRenderer, category.getLabel(), pillX + 12, pillY + 10, textColor, false);
            pillY += pillH + pillGap;
        }

        // Compact Music + Config controls block inside left navigation rail
        int cfgBlockY = railY + railH - 104;
        if (cfgBlockY > pillY + 6) {
            MusicPlayerManager mpm = moduleManager.getMusicPlayerManager();
            String trackShort = mpm != null ? mpm.getCurrentTrackName() : "No Track";
            if (trackShort.length() > 16) {
                trackShort = trackShort.substring(0, 15) + "…";
            }
            context.drawText(this.textRenderer, "♪ " + trackShort, railX + 10, cfgBlockY, MaterialTheme.SECONDARY_ICE, false);

            int thirdW = (railW - 24) / 3;
            this.playBtnX = railX + 8;
            this.playBtnY = cfgBlockY + 11;
            this.playBtnW = thirdW;
            this.playBtnH = 16;

            this.nextBtnX = playBtnX + thirdW + 4;
            this.nextBtnY = playBtnY;
            this.nextBtnW = thirdW;
            this.nextBtnH = 16;

            this.scanBtnX = nextBtnX + thirdW + 4;
            this.scanBtnY = playBtnY;
            this.scanBtnW = thirdW;
            this.scanBtnH = 16;

            boolean playingNow = mpm != null && mpm.isPlaying();
            RenderUtils.fillRoundedRect(context, playBtnX, playBtnY, playBtnW, playBtnH, 6,
                    playingNow ? MaterialTheme.PRIMARY_BLUE : MaterialTheme.SURFACE_CONTAINER_HIGH);
            context.drawText(this.textRenderer, playingNow ? "||" : ">", playBtnX + 8, playBtnY + 4, MaterialTheme.ON_SURFACE, false);

            RenderUtils.fillRoundedRect(context, nextBtnX, nextBtnY, nextBtnW, nextBtnH, 6, MaterialTheme.SURFACE_CONTAINER_HIGH);
            context.drawText(this.textRenderer, ">>", nextBtnX + 6, nextBtnY + 4, MaterialTheme.ON_SURFACE, false);

            RenderUtils.fillRoundedRect(context, scanBtnX, scanBtnY, scanBtnW, scanBtnH, 6, MaterialTheme.SURFACE_CONTAINER_HIGH);
            context.drawText(this.textRenderer, "R", scanBtnX + 9, scanBtnY + 4, MaterialTheme.ON_SURFACE, false);

            cfgBlockY = playBtnY + 20;
            String cfgName = PRESET_PROFILES[presetIndex];
            context.drawText(this.textRenderer, "CFG: " + cfgName, railX + 10, cfgBlockY, MaterialTheme.SECONDARY_ICE, false);

            this.presetBtnX = railX + 8;
            this.presetBtnY = cfgBlockY + 12;
            this.presetBtnW = railW - 16;
            this.presetBtnH = 18;
            boolean pHover = isInside(mouseX, mouseY, presetBtnX, presetBtnY, presetBtnW, presetBtnH);
            RenderUtils.fillRoundedRect(context, presetBtnX, presetBtnY, presetBtnW, presetBtnH, 8,
                    pHover ? MaterialTheme.SURFACE_CONTAINER_HIGHEST : MaterialTheme.SURFACE_CONTAINER_HIGH);
            context.drawText(this.textRenderer, "Slot: " + cfgName, presetBtnX + 8, presetBtnY + 5, MaterialTheme.ON_SURFACE, false);

            int halfW = (railW - 20) / 2;
            this.saveBtnX = railX + 8;
            this.saveBtnY = presetBtnY + 22;
            this.saveBtnW = halfW;
            this.saveBtnH = 20;

            this.loadBtnX = saveBtnX + halfW + 4;
            this.loadBtnY = saveBtnY;
            this.loadBtnW = halfW;
            this.loadBtnH = 20;

            boolean sHover = isInside(mouseX, mouseY, saveBtnX, saveBtnY, saveBtnW, saveBtnH);
            boolean lHover = isInside(mouseX, mouseY, loadBtnX, loadBtnY, loadBtnW, loadBtnH);

            RenderUtils.fillRoundedRect(context, saveBtnX, saveBtnY, saveBtnW, saveBtnH, 8,
                    sHover ? MaterialTheme.PRIMARY_BLUE : MaterialTheme.PRIMARY_CONTAINER);
            context.drawText(this.textRenderer, "Save", saveBtnX + 10, saveBtnY + 6, MaterialTheme.ON_PRIMARY_CONTAINER, false);

            RenderUtils.fillRoundedRect(context, loadBtnX, loadBtnY, loadBtnW, loadBtnH, 8,
                    lHover ? MaterialTheme.SURFACE_CONTAINER_HIGHEST : MaterialTheme.SURFACE_CONTAINER_HIGH);
            context.drawText(this.textRenderer, "Load", loadBtnX + 10, loadBtnY + 6, MaterialTheme.ON_SURFACE, false);
        }

        int paneX = railX + railW + 12;
        int paneY = railY;
        int paneW = frameX + frameW - paneX - 14;
        int paneH = railH;

        RenderUtils.fillRoundedRect(context, paneX, paneY, paneW, paneH, CARD_RADIUS, MaterialTheme.SURFACE_CONTAINER);
        RenderUtils.drawRoundedOutline(context, paneX, paneY, paneW, paneH, CARD_RADIUS, 1, MaterialTheme.OUTLINE_VARIANT);

        context.drawTextWithShadow(this.textRenderer, selectedCategory.getLabel(), paneX + 14, paneY + 12, MaterialTheme.ON_SURFACE);
        context.fill(paneX + 12, paneY + 28, paneX + paneW - 12, paneY + 29, MaterialTheme.OUTLINE_VARIANT);

        List<Module> categoryModules = moduleManager.getByCategory(selectedCategory);
        int itemY = paneY + 38;
        int itemH = 34;
        for (Module module : categoryModules) {
            if (itemY + itemH > paneY + paneH - 8) {
                break;
            }
            int itemX = paneX + 14;
            int itemW = paneW - 28;
            boolean hovered = isInside(mouseX, mouseY, itemX, itemY, itemW, itemH);
            int cardColor = module.isEnabled()
                    ? MaterialTheme.PRIMARY_CONTAINER
                    : (hovered ? MaterialTheme.SURFACE_CONTAINER_HIGHEST : MaterialTheme.SURFACE_CONTAINER_HIGH);

            RenderUtils.fillRoundedRect(context, itemX, itemY, itemW, itemH, CARD_RADIUS, cardColor);
            if (module.isEnabled()) {
                RenderUtils.drawRoundedOutline(context, itemX, itemY, itemW, itemH, CARD_RADIUS, 1, MaterialTheme.OUTLINE_ACTIVE);
            }
            context.drawTextWithShadow(this.textRenderer, module.getName(), itemX + 12, itemY + 7, MaterialTheme.ON_SURFACE);
            context.drawText(this.textRenderer, module.getDescription(), itemX + 12, itemY + 20, MaterialTheme.ON_SURFACE_VARIANT, false);

            String stateLabel = module.isEnabled() ? "ON" : "OFF";
            int stW = this.textRenderer.getWidth(stateLabel) + 12;
            context.drawText(this.textRenderer, stateLabel, itemX + itemW - stW - 8, itemY + 13,
                    module.isEnabled() ? MaterialTheme.ON_PRIMARY_CONTAINER : MaterialTheme.ON_SURFACE_VARIANT, false);
            itemY += itemH + 6;

            if (module == expandedModule && !module.getSettings().isEmpty()) {
                for (ModuleSetting setting : module.getSettings()) {
                    if (itemY + 20 > paneY + paneH - 8) {
                        break;
                    }
                    int sX = itemX + 10;
                    int sW = itemW - 10;
                    boolean sHover = isInside(mouseX, mouseY, sX, itemY, sW, 18);
                    RenderUtils.fillRoundedRect(context, sX, itemY, sW, 18, 8,
                            sHover ? MaterialTheme.SURFACE_CONTAINER_HIGHEST : MaterialTheme.SURFACE_CONTAINER_LOWEST);
                    context.drawText(this.textRenderer, setting.getName(), sX + 8, itemY + 5, MaterialTheme.ON_SURFACE_VARIANT, false);
                    String valStr = setting.formatCompact();
                    int valW = this.textRenderer.getWidth(valStr);
                    context.drawText(this.textRenderer, valStr, sX + sW - valW - 8, itemY + 5, MaterialTheme.PRIMARY_BLUE, false);
                    itemY += 20;
                }
            }
        }

        super.render(context, mouseX, mouseY, delta);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (isInside(mouseX, mouseY, bypassBadgeX, bypassBadgeY, bypassBadgeW, bypassBadgeH)) {
            if (button == 0) {
                moduleManager.getBypassManager().cycleNextMode();
                return true;
            }
        }

        if (button == 0) {
            MusicPlayerManager mpm = moduleManager.getMusicPlayerManager();
            if (mpm != null) {
                if (isInside(mouseX, mouseY, playBtnX, playBtnY, playBtnW, playBtnH)) {
                    mpm.togglePlayPause();
                    statusMessage = mpm.getStatusText();
                    return true;
                }
                if (isInside(mouseX, mouseY, nextBtnX, nextBtnY, nextBtnW, nextBtnH)) {
                    mpm.nextTrack();
                    statusMessage = mpm.getStatusText();
                    return true;
                }
                if (isInside(mouseX, mouseY, scanBtnX, scanBtnY, scanBtnW, scanBtnH)) {
                    int count = mpm.refreshTracks().size();
                    statusMessage = "Music tracks: " + count + " (config/zerox/music)";
                    return true;
                }
            }
            ConfigManager cm = moduleManager.getConfigManager();
            String slot = PRESET_PROFILES[presetIndex];
            if (isInside(mouseX, mouseY, presetBtnX, presetBtnY, presetBtnW, presetBtnH)) {
                presetIndex = (presetIndex + 1) % PRESET_PROFILES.length;
                statusMessage = "Selected slot: " + PRESET_PROFILES[presetIndex];
                return true;
            }
            if (cm != null && isInside(mouseX, mouseY, saveBtnX, saveBtnY, saveBtnW, saveBtnH)) {
                boolean ok = cm.save(slot);
                statusMessage = ok ? ("Saved config: " + slot) : ("Save failed: " + slot);
                return true;
            }
            if (cm != null && isInside(mouseX, mouseY, loadBtnX, loadBtnY, loadBtnW, loadBtnH)) {
                boolean ok = cm.load(slot);
                statusMessage = ok ? ("Loaded config: " + slot) : ("Not found: " + slot);
                return true;
            }
        }

        int headerHeight = 46;
        int headerY = frameY + 12;
        int railX = frameX + 14;
        int railY = headerY + headerHeight + 12;
        int railW = 138;

        if (button == 0) {
            Category[] categories = Category.values();
            int pillY = railY + 10;
            int pillH = 28;
            int pillGap = 5;
            for (Category category : categories) {
                int pillX = railX + 8;
                int pillW = railW - 16;
                if (isInside(mouseX, mouseY, pillX, pillY, pillW, pillH)) {
                    this.selectedCategory = category;
                    this.expandedModule = null;
                    return true;
                }
                pillY += pillH + pillGap;
            }
        }

        int paneX = railX + railW + 12;
        int paneY = railY;
        int paneW = frameX + frameW - paneX - 14;
        int paneH = frameY + frameH - paneY - 14;
        List<Module> categoryModules = moduleManager.getByCategory(selectedCategory);

        int itemY = paneY + 38;
        int itemH = 34;
        for (Module module : categoryModules) {
            if (itemY + itemH > paneY + paneH - 8) {
                break;
            }
            int itemX = paneX + 14;
            int itemW = paneW - 28;
            if (isInside(mouseX, mouseY, itemX, itemY, itemW, itemH)) {
                if (button == 0) {
                    module.toggle();
                    return true;
                } else if (button == 1) {
                    this.expandedModule = (this.expandedModule == module) ? null : module;
                    return true;
                }
            }
            itemY += itemH + 6;

            if (module == expandedModule && !module.getSettings().isEmpty()) {
                for (ModuleSetting setting : module.getSettings()) {
                    if (itemY + 20 > paneY + paneH - 8) {
                        break;
                    }
                    int sX = itemX + 10;
                    int sW = itemW - 10;
                    if (isInside(mouseX, mouseY, sX, itemY, sW, 18)) {
                        if (button == 0) {
                            switch (setting.getType()) {
                                case BOOLEAN -> setting.toggleBool();
                                case NUMBER -> setting.stepNumber(1);
                                case MODE -> setting.cycleMode();
                            }
                            return true;
                        } else if (button == 1 && setting.getType() == Module.SettingType.NUMBER) {
                            setting.stepNumber(-1);
                            return true;
                        }
                    }
                    itemY += 20;
                }
            }
        }

        return super.mouseClicked(mouseX, mouseY, button);
    }

    private boolean isInside(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx <= x + w && my >= y && my <= y + h;
    }
}
