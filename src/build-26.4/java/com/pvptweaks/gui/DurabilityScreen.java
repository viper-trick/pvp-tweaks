package com.pvptweaks.gui;

import com.pvptweaks.config.PvpTweaksConfig;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.client.input.KeyEvent;
import com.mojang.blaze3d.platform.InputConstants;

public class DurabilityScreen extends Screen {
    private final Screen parent;
    private static final int PANEL_W = 220;

    public DurabilityScreen(Screen parent) {
        super(Component.literal("Durability HUD"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        PvpTweaksConfig cfg = PvpTweaksConfig.get();
        int x = this.width - PANEL_W + 20;
        int y = 45;

        addRenderableWidget(new ModernButtonWidget(x, y, 180, 20,
            Component.literal("Durability HUD: " + (cfg.durabilityHudEnabled ? "ON" : "OFF")), () -> {
            cfg.durabilityHudEnabled = !cfg.durabilityHudEnabled;
            refresh();
        })); y += 26;

        addRenderableWidget(new ModernButtonWidget(x, y, 180, 20,
            Component.literal("Alert Sound Once: " + (cfg.durabilityAlertSoundOnce ? "ON" : "OFF")), () -> {
            cfg.durabilityAlertSoundOnce = !cfg.durabilityAlertSoundOnce;
            refresh();
        })); y += 26;

        addRenderableWidget(new ModernButtonWidget(x, y, 180, 20,
            Component.literal("\u26E8 Move Durability"), () -> {
            minecraft.setScreenAndShow(new DurabilityAdjusterScreen(this));
        })); y += 26;

        addRenderableWidget(new ModernButtonWidget(x, y, 180, 20,
            Component.literal("\ud83d\udd14 Alert Sound..."), () -> {
            minecraft.setScreenAndShow(new ModernSoundPickerScreen(this, cfg.soundDurabilityLow, "Durability Low", PvpTweaksConfig::save));
        })); y += 26;

        toggle(x, y, "Armor", cfg.durabilityHudShowArmor, on -> cfg.durabilityHudShowArmor = on);
        toggle(x + 92, y, "Main Hand", cfg.durabilityHudShowMainHand, on -> cfg.durabilityHudShowMainHand = on); y += 26;
        toggle(x, y, "Off Hand", cfg.durabilityHudShowOffHand, on -> cfg.durabilityHudShowOffHand = on);
        toggle(x + 92, y, "Low Alert", cfg.durabilityHudLowAlert, on -> cfg.durabilityHudLowAlert = on);

        addRenderableWidget(new ModernButtonWidget(this.width - PANEL_W + 20, height - 35, 60, 20,
            Component.literal("Done"), () -> {
            PvpTweaksConfig.save();
            minecraft.setScreenAndShow(parent);
        }));
    }

    /** Half a row wide: two of these share a row. */
    private void toggle(int x, int y, String label, boolean on, java.util.function.Consumer<Boolean> set) {
        addRenderableWidget(new ModernButtonWidget(x, y, 88, 20, Component.literal(label + ": " + (on ? "ON" : "OFF")), () -> {
            set.accept(!on);
            refresh();
        }));
    }

    private void refresh() {
        this.clearWidgets();
        this.init();
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor context) {
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor ctx) {
        int mx = ctx.mouseX();
        int my = ctx.mouseY();
        float delta = ctx.partialTicks();
        RenderUtils.drawGradientRect(ctx, width - PANEL_W, 0, PANEL_W, height, UiPalette.BACKGROUND, 0xCC050505);
        RenderUtils.drawOutline(ctx, width - PANEL_W - 1, 0, 1, height, 1, UiPalette.BORDER);
        ctx.text(font, Component.literal("\u00a7lDURABILITY HUD"), width - PANEL_W + 20, 15, UiStyle.highlight());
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

    @Override public boolean isPauseScreen() { return false; }
}
