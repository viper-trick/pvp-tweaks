package com.pvptweaks.gui;

import com.mojang.blaze3d.platform.InputConstants;
import com.pvptweaks.config.PvpTweaksConfig;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;

public class CpsScreen extends Screen {
    private final Screen parent;
    private static final int PANEL_W = 220;

    public CpsScreen(Screen parent) {
        super(Component.literal("CPS HUD"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        PvpTweaksConfig cfg = PvpTweaksConfig.get();
        int x = this.width - PANEL_W + 20;
        int y = 45;

        addRenderableWidget(new ModernButtonWidget(x, y, 180, 20,
                Component.literal("CPS HUD: " + (cfg.cpsEnabled ? "ON" : "OFF")), () -> {
                    cfg.cpsEnabled = !cfg.cpsEnabled;
                    refresh();
                }));
        y += 26;

        addRenderableWidget(new ModernButtonWidget(x, y, 180, 20,
                Component.literal("⛯ Move CPS"), () -> {
                    minecraft.setScreenAndShow(new CpsAdjusterScreen(this));
                }));
        y += 26;

        addRenderableWidget(new ModernButtonWidget(x, y, 180, 20,
                Component.literal("Labels: " + (cfg.cpsShowLabel ? "ON" : "OFF")), () -> {
                    cfg.cpsShowLabel = !cfg.cpsShowLabel;
                    refresh();
                }));
        y += 26;

        addRenderableWidget(new ModernButtonWidget(x, y, 180, 20,
                Component.literal("Shadow: " + (cfg.cpsShadow ? "ON" : "OFF")), () -> {
                    cfg.cpsShadow = !cfg.cpsShadow;
                    refresh();
                }));
        y += 26;

        addRenderableWidget(new ModernButtonWidget(x, y, 180, 20,
                Component.literal("Rainbow: " + (cfg.cpsRainbow ? "ON" : "OFF")), () -> {
                    cfg.cpsRainbow = !cfg.cpsRainbow;
                    refresh();
                }));
        y += 26;

        addRenderableWidget(new ModernButtonWidget(x, y, 180, 20, Component.literal("Color..."),
                () -> minecraft.setScreenAndShow(new ColorPickerScreen(this, cfg.cpsColor,
                        color -> cfg.cpsColor = color)))).active = !cfg.cpsRainbow;

        addRenderableWidget(new ModernButtonWidget(this.width - PANEL_W + 20, height - 35, 60, 20,
                Component.literal("Done"), () -> {
                    PvpTweaksConfig.save();
                    minecraft.setScreenAndShow(parent);
                }));
    }

    private void refresh() {
        this.clearWidgets();
        this.init();
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor context) {}

    @Override
    public void extractRenderState(GuiGraphicsExtractor ctx) {
        int mx = ctx.mouseX();
        int my = ctx.mouseY();
        float delta = ctx.partialTicks();
        RenderUtils.drawGradientRect(ctx, width - PANEL_W, 0, PANEL_W, height, UiPalette.BACKGROUND, 0xCC050505);
        RenderUtils.drawOutline(ctx, width - PANEL_W - 1, 0, 1, height, 1, UiPalette.BORDER);
        ctx.text(font, Component.literal("§lCPS HUD"), width - PANEL_W + 20, 15, UiStyle.highlight());
        super.extractRenderState(ctx);
    }

    @Override
    public boolean keyPressed(KeyEvent input) {
        if (input.key() == InputConstants.KEY_H || input.key() == InputConstants.KEY_ESCAPE) {
            PvpTweaksConfig.save();
            minecraft.setScreenAndShow(parent);
            return true;
        }
        return super.keyPressed(input);
    }

    @Override
    public boolean isPauseScreen() { return false; }
}
