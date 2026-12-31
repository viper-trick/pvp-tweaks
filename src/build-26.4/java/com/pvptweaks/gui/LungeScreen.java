package com.pvptweaks.gui;

import com.mojang.blaze3d.platform.InputConstants;
import com.pvptweaks.config.PvpTweaksConfig;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;

public class LungeScreen extends Screen {
    private final Screen parent;
    private static final int PANEL_W = 220;

    public LungeScreen(Screen parent) {
        super(Component.literal("Lunge Counter"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        PvpTweaksConfig cfg = PvpTweaksConfig.get();
        int x = this.width - PANEL_W + 20;
        int y = 45;

        addRenderableWidget(new ModernButtonWidget(x, y, 180, 20,
                Component.literal("Lunge Counter: " + (cfg.lungeCounterEnabled ? "ON" : "OFF")), () -> {
                    cfg.lungeCounterEnabled = !cfg.lungeCounterEnabled;
                    refresh();
                }));
        y += 26;

        addRenderableWidget(new ModernButtonWidget(x, y, 180, 20,
                Component.literal("⛯ Move / Resize"), () -> {
                    minecraft.setScreenAndShow(new LungeAdjusterScreen(this));
                }));

        addRenderableWidget(new ModernButtonWidget(x, height - 35, 60, 20,
                Component.literal("Done"), this::onClose));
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
        ctx.text(font, Component.literal("§lLUNGE COUNTER"), width - PANEL_W + 20, 15, UiStyle.highlight());
        super.extractRenderState(ctx);
    }

    @Override
    public boolean keyPressed(KeyEvent input) {
        if (input.key() == InputConstants.KEY_H) {
            onClose();
            return true;
        }
        return super.keyPressed(input);
    }

    @Override
    public void onClose() {
        PvpTweaksConfig.save();
        minecraft.setScreenAndShow(parent);
    }

    @Override
    public boolean isPauseScreen() { return false; }
}
