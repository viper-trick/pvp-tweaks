package com.pvptweaks.gui;

import com.mojang.blaze3d.platform.InputConstants;
import com.pvptweaks.config.PvpTweaksConfig;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/** Drag the counter to move it (arrow keys nudge it by one pixel); the slider and the mouse wheel change its size. */
public class LungeAdjusterScreen extends Screen {
    private static final String SAMPLE = "5";

    private final Screen parent;
    private final PvpTweaksConfig config;
    private final boolean oldCustomPos;
    private final float oldX;
    private final float oldY;
    private final int oldScale;
    private boolean dragging = false;
    private double dragOffsetX, dragOffsetY;

    public LungeAdjusterScreen(Screen parent) {
        super(Component.literal("Lunge Counter Adjuster"));
        this.parent = parent;
        this.config = PvpTweaksConfig.get();
        this.oldCustomPos = config.lungeCounterCustomPos;
        this.oldX = config.lungeCounterX;
        this.oldY = config.lungeCounterY;
        this.oldScale = config.lungeCounterScalePct;
    }

    @Override
    protected void init() {
        addRenderableWidget(new CustomSliderWidget(width / 2 - 90, 40, 180, 20, "Size %",
                config.lungeCounterScalePct, 50, 300, true, v -> config.lungeCounterScalePct = v.intValue()));

        int btnY = 66;
        addRenderableWidget(new ModernButtonWidget(width / 2 - 125, btnY, 80, 20, Component.literal("Reset"), () -> {
            config.lungeCounterCustomPos = false;
            config.lungeCounterScalePct = 100;
            clearWidgets();
            init();
        }));
        addRenderableWidget(new ModernButtonWidget(width / 2 - 40, btnY, 80, 20, Component.literal("Save"), () -> {
            PvpTweaksConfig.save();
            minecraft.setScreenAndShow(parent);
        }));
        addRenderableWidget(
                new ModernButtonWidget(width / 2 + 45, btnY, 80, 20, Component.literal("Cancel"), this::onClose));
    }

    private LungeHudRenderer.Box box() { return LungeHudRenderer.box(minecraft, config, SAMPLE, false); }

    @Override
    public void extractRenderState(GuiGraphicsExtractor context) {
        int mouseX = context.mouseX();
        int mouseY = context.mouseY();
        float delta = context.partialTicks();
        context.centeredText(font, Component.literal("§lLUNGE COUNTER ADJUSTER"), width / 2, 10, UiStyle.highlight());
        context.centeredText(font, Component.literal("Drag to move, scroll to resize, arrows to nudge"), width / 2, 24,
                UiPalette.TEXT_SECONDARY);
        LungeHudRenderer.Box box = box();
        LungeHudRenderer.draw(context, minecraft, config, box, LungeHudRenderer.sampleIcon(), SAMPLE, 0xFF55FF55);
        RenderUtils.drawOutline(context, box.x() - 2, box.y() - 2, box.width() + 4, box.height() + 4, 1,
                UiStyle.highlight());
        super.extractRenderState(context);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent click, boolean doubled) {
        // Widgets first, so the counter can never block the buttons.
        if (super.mouseClicked(click, doubled)) return true;
        LungeHudRenderer.Box box = box();
        if (click.x() >= box.x() - 4 && click.x() <= box.x() + box.width() + 4
                && click.y() >= box.y() - 4 && click.y() <= box.y() + box.height() + 4) {
            dragging = true;
            dragOffsetX = click.x() - box.x();
            dragOffsetY = click.y() - box.y();
            return true;
        }
        return false;
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent click, double deltaX, double deltaY) {
        if (dragging) {
            config.lungeCounterCustomPos = true;
            config.lungeCounterX = (float) (Math.max(0, click.x() - dragOffsetX) * 100.0 / width);
            config.lungeCounterY = (float) (Math.max(0, click.y() - dragOffsetY) * 100.0 / height);
            return true;
        }
        return super.mouseDragged(click, deltaX, deltaY);
    }

    @Override
    public boolean keyPressed(KeyEvent input) {
        return switch (input.key()) {
            case InputConstants.KEY_UP -> nudge(0, -1);
            case InputConstants.KEY_DOWN -> nudge(0, 1);
            case InputConstants.KEY_LEFT -> nudge(-1, 0);
            case InputConstants.KEY_RIGHT -> nudge(1, 0);
            default -> super.keyPressed(input);
        };
    }

    /** Moves from where the counter is drawn now, so the default spot and screen edges don't cause jumps. */
    private boolean nudge(int dx, int dy) {
        LungeHudRenderer.Box box = box();
        config.lungeCounterCustomPos = true;
        config.lungeCounterX = (float) (Math.max(0, box.x() + dx) * 100.0 / width);
        config.lungeCounterY = (float) (Math.max(0, box.y() + dy) * 100.0 / height);
        return true;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontal, double vertical) {
        if (vertical == 0) return false;
        config.lungeCounterScalePct = Math.clamp(config.lungeCounterScalePct + (vertical > 0 ? 10 : -10), 50, 300);
        clearWidgets(); // the slider shows the new size
        init();
        return true;
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent click) {
        dragging = false;
        return super.mouseReleased(click);
    }

    /** Cancel and Escape: put everything back. */
    @Override
    public void onClose() {
        config.lungeCounterCustomPos = oldCustomPos;
        config.lungeCounterX = oldX;
        config.lungeCounterY = oldY;
        config.lungeCounterScalePct = oldScale;
        minecraft.setScreenAndShow(parent);
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor context) {
        // No blur, so the HUD can be placed against the game view.
    }

    @Override
    public boolean isPauseScreen() { return false; }
}
