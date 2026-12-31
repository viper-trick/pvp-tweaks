package com.pvptweaks.gui;

import com.mojang.blaze3d.platform.InputConstants;
import com.pvptweaks.config.PvpTweaksConfig;
import java.util.function.Consumer;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;

public class ParticlesScreen extends Screen {
    private final Screen parent;
    private static final int PANEL_W = 220;

    public ParticlesScreen(Screen parent) {
        super(Component.literal("Particles"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        PvpTweaksConfig cfg = PvpTweaksConfig.get();
        int x = this.width - PANEL_W + 20;
        boolean compact = this.height < 340;
        int y = compact ? 28 : 45;
        int spacing = compact ? 19 : 26;

        addRenderableWidget(new ModernButtonWidget(x, y, 180, compact ? 18 : 20,
                Component.literal("Crit Particles: " + (cfg.showHitParticles ? "ON" : "OFF")), () -> {
                    cfg.showHitParticles = !cfg.showHitParticles;
                    refresh();
                }));
        y += spacing;

        addSlider(x, y, "totem", "Totem Particles", cfg.totemPopScalePct, 0, 200, 100,
                v -> cfg.totemPopScalePct = v.intValue());
        y += spacing;

        addSlider(x, y, "endRod", "End Rod Particles", cfg.crystalParticlePct, 0, 200, 100,
                v -> cfg.crystalParticlePct = v.intValue());
        y += spacing;

        addSlider(x, y, "crystal", "Crystal Particles", cfg.enderExplosionParticlePct, 0, 200, 100,
                v -> cfg.enderExplosionParticlePct = v.intValue());
        y += spacing;

        addSlider(x, y, "anchor", "Anchor Particles", cfg.anchorExplosionParticlePct, 0, 200, 100,
                v -> cfg.anchorExplosionParticlePct = v.intValue());
        y += spacing;

        addSlider(x, y, "tnt", "TNT Particles", cfg.tntExplosionParticlePct, 0, 200, 100,
                v -> cfg.tntExplosionParticlePct = v.intValue());
        y += spacing;

        addSlider(x, y, "creeper", "Creeper Particles", cfg.creeperExplosionParticlePct, 0, 200, 100,
                v -> cfg.creeperExplosionParticlePct = v.intValue());
        y += spacing;

        addSlider(x, y, "bed", "Bed Particles", cfg.bedExplosionParticlePct, 0, 200, 100,
                v -> cfg.bedExplosionParticlePct = v.intValue());
        y += spacing;

        addSlider(x, y, "ghast", "Ghast Particles", cfg.ghastExplosionParticlePct, 0, 200, 100,
                v -> cfg.ghastExplosionParticlePct = v.intValue());
        y += spacing;

        addSlider(x, y, "wind_charge", "Wind Particles", cfg.windChargeParticlePct, 0, 200, 100,
                v -> cfg.windChargeParticlePct = v.intValue());
        y += spacing;

        addRenderableWidget(new ModernButtonWidget(this.width - PANEL_W + 20, height - (compact ? 22 : 35), 60, 20,
                Component.literal("Done"), () -> {
                    PvpTweaksConfig.save();
                    minecraft.setScreenAndShow(parent);
                }));
    }

    private void addSlider(int x, int y, String kind, String label, double val, double min, double max, double defVal,
            Consumer<Double> setter) {
        var slider = addRenderableWidget(
                new CustomSliderWidget(x, y, 155, this.height < 340 ? 18 : 20, label, val, min, max, true, setter));
        slider.sample = SliderPreview.particles(kind);
        addRenderableWidget(
                new ModernButtonWidget(x + 160, y, 20, this.height < 340 ? 18 : 20, Component.literal("↺"), () -> {
                    setter.accept(defVal);
                    refresh();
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
        ctx.text(font, Component.literal("§lPARTICLES"), width - PANEL_W + 20, 15, UiStyle.highlight());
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
