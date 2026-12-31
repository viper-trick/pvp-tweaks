package com.pvptweaks.gui;

import com.pvptweaks.config.PvpTweaksConfig;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public class UiSettingsScreen extends Screen {
    private final Screen parent;
    private float fit = 1;

    public UiSettingsScreen(Screen parent) {
        super(Component.literal("UI Settings"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        UiStyle.Options o = UiStyle.options;
        int x = width / 2 - 205;
        int y = 34;
        int step = 21;

        row(x, y, "Style: " + UiStyle.label(), UiStyle::cycle);
        reset(x, y, !UiStyle.isMc(), () -> UiStyle.current = UiStyle.MC);
        y += step;
        row(x, y, "Accent color: " + (o.accentCustom ? "Custom" : "Auto"), () -> o.accentCustom = !o.accentCustom);
        reset(x, y, o.accentCustom, () -> o.accentCustom = false);
        y += step;
        addRenderableWidget(new ModernButtonWidget(x, y, 176, 20, Component.literal("Pick custom accent..."),
                () -> minecraft.setScreenAndShow(new ColorPickerScreen(this, o.accentColor, false, color -> {
                    o.accentColor = color | 0xFF000000;
                    o.accentCustom = true;
                    PvpTweaksConfig.save();
                }))));
        reset(x, y, o.accentColor != DEFAULTS.accentColor, () -> o.accentColor = DEFAULTS.accentColor);
        y += step;
        row(x, y, "Text color: " + UiStyle.textLabel(), UiStyle::cycleText);
        reset(x, y, !DEFAULTS.textColor.equals(o.textColor), () -> o.textColor = DEFAULTS.textColor);
        y += step;
        ModernButtonWidget[] backgroundReset = new ModernButtonWidget[1];
        addRenderableWidget(new CustomSliderWidget(x, y, 176, 20, "Background", o.background, 0, 100, true, v -> {
            o.background = v.intValue();
            backgroundReset[0].active = o.background != DEFAULTS.background;
        }));
        backgroundReset[0] = reset(x, y, o.background != DEFAULTS.background, () -> o.background = DEFAULTS.background);
        y += step;
        row(x, y, "Sidebar icons: " + (o.icons ? "ON" : "OFF"), () -> o.icons = !o.icons);
        reset(x, y, !o.icons, () -> o.icons = true);
        y += step;
        row(x, y, "Spacing: " + UiStyle.spacingLabel(), UiStyle::cycleSpacing);
        reset(x, y, !DEFAULTS.spacing.equals(o.spacing), () -> o.spacing = DEFAULTS.spacing);
        y += step;
        // vanilla buttons draw their own frame
        var borders = row(x, y, "Button borders: " + (o.borders ? "ON" : "OFF"), () -> o.borders = !o.borders);
        borders.active = !UiStyle.isMc();
        reset(x, y, !o.borders && !UiStyle.isMc(), () -> o.borders = true);
        y += step;
        row(x, y, "Reset all", () -> {
            UiStyle.options = new UiStyle.Options();
            UiStyle.current = UiStyle.MC;
        });

        // live preview: ordinary widgets, so they follow every setting
        int px = width / 2 + 10;
        addRenderableWidget(new ModernButtonWidget(px, 56, 180, 20, Component.literal("Particles..."), () -> {}));
        addRenderableWidget(new CustomSliderWidget(px, 80, 180, 20, "Fire Overlay", 100, 0, 200, true, v -> {}));
        addRenderableWidget(
                new ModernButtonWidget(px, 104, 180, 20, Component.literal("Pumpkin Blur: HIDDEN"), () -> {}));

        addRenderableWidget(new ModernButtonWidget(width - 65, 8, 55, 20, Component.literal("Done"), this::onClose));
        fit = UiFit.narrow(this);
    }

    private static final UiStyle.Options DEFAULTS = new UiStyle.Options();

    /** Restores one setting; greyed out while it already has its default. */
    private ModernButtonWidget reset(int x, int y, boolean changed, Runnable restore) {
        ModernButtonWidget button = addRenderableWidget(
                new ModernButtonWidget(x + 180, y, 20, 20, Component.literal("↺"), () -> {
                    restore.run();
                    PvpTweaksConfig.save();
                    rebuildWidgets();
                }));
        button.active = changed;
        return button;
    }

    private ModernButtonWidget row(int x, int y, String label, Runnable change) {
        return addRenderableWidget(new ModernButtonWidget(x, y, 176, 20, Component.literal(label), () -> {
            change.run();
            PvpTweaksConfig.save();
            rebuildWidgets();
        }));
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor ctx) {
        int mx = ctx.mouseX();
        int my = ctx.mouseY();
        float delta = ctx.partialTicks();
        RenderUtils.drawGradientRect(ctx, 0, 0, width, height, UiPalette.GRADIENT_START, UiPalette.GRADIENT_END);
        ctx.centeredText(font, Component.literal("§lUI SETTINGS"), width / 2, 14, UiStyle.highlight());
        ctx.centeredText(font, Component.literal("Live preview"), width / 2 + (int) (100 * fit), 40,
                UiPalette.TEXT_SECONDARY);
        super.extractRenderState(ctx);
    }

    @Override
    public void onClose() {
        PvpTweaksConfig.save();
        minecraft.setScreenAndShow(parent);
    }
}
