package com.pvptweaks.gui;

import com.mojang.blaze3d.platform.InputConstants;
import com.pvptweaks.config.PvpTweaksConfig;
import java.util.function.Consumer;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

public class ShieldConfigScreen extends Screen {
    private final Screen parent;
    private static final int PANEL_W = 220;
    private static final double DISTANCE = 0.85;
    private boolean dragging = false;
    private double dragX, dragY;
    private int startX, startY;

    public ShieldConfigScreen(Screen parent) {
        super(Component.literal("Shield Adjuster"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        PvpTweaksConfig.adjusterOpen = true;
        PvpTweaksConfig cfg = PvpTweaksConfig.get();
        int x = this.width - PANEL_W + 20;
        boolean compact = this.height < 310;
        int y = compact ? 38 : 45;
        int spacing = compact ? 20 : 26;

        addSlider(x, y, "Offset X", cfg.shieldOffsetX, -100, 100, 0, v -> cfg.shieldOffsetX = v.intValue());
        y += spacing;
        addSlider(x, y, "Offset Y", cfg.shieldOffsetY, -100, 100, 0, v -> cfg.shieldOffsetY = v.intValue());
        y += spacing;
        addSlider(x, y, "Offset Z", cfg.shieldOffsetZ, -100, 100, 0, v -> cfg.shieldOffsetZ = v.intValue());
        y += spacing * 1.35;

        addSlider(x, y, "Rot X", cfg.shieldRotX, -180, 180, 0, v -> cfg.shieldRotX = v.intValue());
        y += spacing;
        addSlider(x, y, "Rot Y", cfg.shieldRotY, -180, 180, 0, v -> cfg.shieldRotY = v.intValue());
        y += spacing;
        addSlider(x, y, "Rot Z", cfg.shieldRotZ, -180, 180, 0, v -> cfg.shieldRotZ = v.intValue());
        y += spacing * 1.35;

        addSlider(x, y, "Scale", cfg.shieldScalePct, 25, 300, 100, v -> cfg.shieldScalePct = v.intValue());

        y += spacing;
        addRenderableWidget(new ModernButtonWidget(x, y, compact ? 88 : 180, compact ? 18 : 20,
                Component.literal(
                        (compact ? "Sample: " : "Show Sample Shield: ") + (cfg.shieldSampleShield ? "ON" : "OFF")),
                () -> {
                    cfg.shieldSampleShield = !cfg.shieldSampleShield;
                    clearWidgets();
                    init();
                }));

        if (!compact) y += spacing;
        addRenderableWidget(new ModernButtonWidget(compact ? x + 92 : x, y, compact ? 88 : 180, compact ? 18 : 20,
                Component.literal((compact ? "Pose: " : "Active Pose: ") + (cfg.shieldSampleActive ? "ON" : "OFF")),
                () -> {
                    cfg.shieldSampleActive = !cfg.shieldSampleActive;
                    clearWidgets();
                    init();
                }));

        addRenderableWidget(new ModernButtonWidget(this.width - PANEL_W + 20, height - (compact ? 22 : 35), 50, 20,
                Component.literal("Vanilla"), () -> {
                    cfg.shieldOffsetX = 0;
                    cfg.shieldOffsetY = 0;
                    cfg.shieldOffsetZ = 0;
                    cfg.shieldRotX = 0;
                    cfg.shieldRotY = 0;
                    cfg.shieldRotZ = 0;
                    cfg.shieldScalePct = 100;
                    refresh();
                }));

        addRenderableWidget(new ModernButtonWidget(this.width - PANEL_W + 75, height - (compact ? 22 : 35), 60, 20,
                Component.literal("Profile"), () -> {
                    cfg.shieldOffsetX = -55;
                    cfg.shieldOffsetY = -1;
                    cfg.shieldOffsetZ = 10;
                    cfg.shieldRotX = 0;
                    cfg.shieldRotY = 0;
                    cfg.shieldRotZ = 0;
                    cfg.shieldScalePct = 70;
                    refresh();
                }));

        addRenderableWidget(new ModernButtonWidget(this.width - PANEL_W + 140, height - (compact ? 22 : 35), 60, 20,
                Component.literal("Done"), () -> {
                    PvpTweaksConfig.save();
                    minecraft.setScreenAndShow(parent);
                }));
    }

    private void addSlider(int x, int y, String label, double val, double min, double max, double defVal,
            Consumer<Double> setter) {
        var slider = addRenderableWidget(
                new CustomSliderWidget(x, y, 115, this.height < 310 ? 18 : 20, label, val, min, max, true, setter));
        slider.sample = SliderPreview.group("shield");
        addRenderableWidget(
                new ModernButtonWidget(x + 120, y, 20, this.height < 310 ? 18 : 20, Component.literal("↺"), () -> {
                    setter.accept(defVal);
                    refresh();
                }));
    }

    private void refresh() {
        this.clearWidgets();
        this.init();
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor context) {
        // No blur and no shading, so the game view stays clear
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor ctx) {
        int mx = ctx.mouseX();
        int my = ctx.mouseY();
        float delta = ctx.partialTicks();
        RenderUtils.drawGradientRect(ctx, width - PANEL_W, 0, PANEL_W, height, UiPalette.BACKGROUND, 0xCC050505);
        RenderUtils.drawOutline(ctx, width - PANEL_W - 1, 0, 1, height, 1, UiPalette.BORDER);
        ctx.text(font, Component.literal("§lSHIELD ADJUSTER"), width - PANEL_W + 20, 15, UiStyle.highlight());
        ctx.text(font, Component.literal("Drag to move, scroll to resize"), width - PANEL_W + 20, 27,
                UiPalette.TEXT_SECONDARY);

        super.extractRenderState(ctx);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent click, boolean doubled) {
        if (super.mouseClicked(click, doubled)) return true;
        if (click.x() >= width - PANEL_W) return false;
        PvpTweaksConfig cfg = PvpTweaksConfig.get();
        dragging = true;
        dragX = click.x();
        dragY = click.y();
        startX = cfg.shieldOffsetX;
        startY = cfg.shieldOffsetY;
        return true;
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent click, double deltaX, double deltaY) {
        if (!dragging) return super.mouseDragged(click, deltaX, deltaY);
        PvpTweaksConfig cfg = PvpTweaksConfig.get();
        // Offset per screen height at the shield's distance from the camera, so it stays under the cursor.
        double perPixel = 140.0 * Math.max(0.2, DISTANCE - cfg.shieldOffsetZ / 100.0) / height;
        cfg.shieldOffsetX = Math.clamp(startX + Math.round((click.x() - dragX) * perPixel), -100, 100);
        cfg.shieldOffsetY = Math.clamp(startY - Math.round((click.y() - dragY) * perPixel), -100, 100);
        refresh();
        return true;
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent click) {
        dragging = false;
        return super.mouseReleased(click);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontal, double vertical) {
        if (vertical == 0) return false;
        PvpTweaksConfig cfg = PvpTweaksConfig.get();
        cfg.shieldScalePct = Math.clamp(cfg.shieldScalePct + (vertical > 0 ? 5 : -5), 25, 300);
        refresh();
        return true;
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

    @Override
    public void removed() {
        PvpTweaksConfig.adjusterOpen = false;
        super.removed();
    }
}
