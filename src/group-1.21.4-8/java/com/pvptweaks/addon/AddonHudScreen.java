package com.pvptweaks.addon;

import com.mojang.blaze3d.platform.InputConstants;
import com.pvptweaks.config.PvpTweaksConfig;
import com.pvptweaks.gui.ModernButtonWidget;
import com.pvptweaks.gui.RenderUtils;
import com.pvptweaks.gui.UiPalette;
import com.pvptweaks.gui.UiStyle;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/**
 * Move / Resize for addon HUD elements: drag an element to move it, scroll over it to resize it,
 * arrow keys nudge the selected one by a pixel. Cancel and Escape undo everything.
 */
public class AddonHudScreen extends Screen {
    private final Screen parent;
    private final List<HudElementImpl> elements = new ArrayList<>();
    private final Map<String, Map<String, String>> before;
    private HudElementImpl selected;
    private boolean dragging;
    private double dragX, dragY;

    /** {@code addon} null means the elements of every addon. */
    public AddonHudScreen(Screen parent, AddonEntry addon) {
        super(Component.literal("Move HUD elements"));
        this.parent = parent;
        for (HudElementImpl element : addon == null ? AddonManager.hudElements() : addon.huds()) {
            if (element.isEnabled() && !element.failed) elements.add(element);
        }
        this.before = AddonManager.snapshot();
        if (!elements.isEmpty()) selected = elements.get(0);
    }

    /** Opens with the element that is shown at this place picked, or null if there is none. */
    public static AddonHudScreen at(Screen parent, double x, double y, int width, int height) {
        List<HudElementImpl> shown = AddonManager.drawnElements();
        for (int i = shown.size() - 1; i >= 0; i--) { // the last one is on top
            HudElementImpl element = shown.get(i);
            if (element.failed || !element.isEnabled() || !element.visibleNow()
                    || !element.box(width, height).contains(x, y))
                continue;
            AddonHudScreen screen = new AddonHudScreen(parent, element.owner());
            screen.selected = element;
            return screen;
        }
        return null;
    }

    @Override
    protected void init() {
        int y = 40;
        addRenderableWidget(new ModernButtonWidget(width / 2 - 125, y, 80, 20, Component.literal("Reset"), () -> {
            if (selected != null) selected.resetPlacement();
        }));
        addRenderableWidget(new ModernButtonWidget(width / 2 - 40, y, 80, 20, Component.literal("Save"), () -> {
            PvpTweaksConfig.save();
            minecraft.setScreen(parent);
        }));
        addRenderableWidget(
                new ModernButtonWidget(width / 2 + 45, y, 80, 20, Component.literal("Cancel"), this::onClose));
    }

    private HudElementImpl.Box box(HudElementImpl element) { return element.box(width, height); }

    @Override
    public void render(GuiGraphics ctx, int mx, int my, float delta) {
        ctx.drawCenteredString(font, Component.literal("§lMOVE HUD ELEMENTS"), width / 2, 10, UiStyle.highlight());
        String hint = elements.isEmpty() ? "No HUD element is turned on"
                : "Drag to move • scroll to resize • arrows to nudge";
        ctx.drawCenteredString(font, Component.literal(hint), width / 2, 24, UiPalette.TEXT_SECONDARY);
        for (HudElementImpl element : elements) {
            HudElementImpl.Box box = box(element);
            AddonHud.draw(ctx, element, box, true);
            int color = element == selected ? UiStyle.highlight() : 0x80FFFFFF;
            RenderUtils.drawOutline(ctx, box.x() - 2, box.y() - 2, box.width() + 4, box.height() + 4, 1, color);
        }
        if (selected != null) {
            HudElementImpl.Box box = box(selected);
            String label = selected.label() + " §7" + selected.scalePercent() + "%";
            int ly = box.y() > 14 ? box.y() - 13 : box.y() + box.height() + 4;
            ctx.drawString(font, Component.literal(label),
                    Math.max(2, Math.min(box.x(), width - font.width(label) - 2)), ly, 0xFFFFFFFF);
        }
        super.render(ctx, mx, my, delta);
    }

    private HudElementImpl at(double x, double y) {
        for (int i = elements.size() - 1; i >= 0; i--) {
            HudElementImpl element = elements.get(i);
            if (box(element).contains(x, y)) return element;
        }
        return null;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (super.mouseClicked(mouseX, mouseY, button)) return true; // buttons first
        HudElementImpl hit = at(mouseX, mouseY);
        if (hit == null) return false;
        selected = hit;
        HudElementImpl.Box box = box(hit);
        dragging = true;
        dragX = mouseX - box.x();
        dragY = mouseY - box.y();
        return true;
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double deltaX, double deltaY) {
        if (dragging && selected != null) {
            selected.moveTo((int) Math.round(mouseX - dragX), (int) Math.round(mouseY - dragY), width, height);
            return true;
        }
        return super.mouseDragged(mouseX, mouseY, button, deltaX, deltaY);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        dragging = false;
        return super.mouseReleased(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontal, double vertical) {
        HudElementImpl hit = at(mouseX, mouseY);
        if (hit != null) selected = hit;
        if (selected == null || vertical == 0) return false;
        // Keep the top-left corner where it is while the size changes.
        HudElementImpl.Box box = box(selected);
        selected.setScalePercent(selected.scalePercent() + (vertical > 0 ? 10 : -10));
        selected.moveTo(box.x(), box.y(), width, height);
        return true;
    }

    @Override
    public boolean keyPressed(int key, int scanCode, int modifiers) {
        return switch (key) {
            case InputConstants.KEY_UP -> nudge(0, -1);
            case InputConstants.KEY_DOWN -> nudge(0, 1);
            case InputConstants.KEY_LEFT -> nudge(-1, 0);
            case InputConstants.KEY_RIGHT -> nudge(1, 0);
            default -> super.keyPressed(key, scanCode, modifiers);
        };
    }

    private boolean nudge(int dx, int dy) {
        if (selected == null) return false;
        HudElementImpl.Box box = box(selected);
        selected.moveTo(box.x() + dx, box.y() + dy, width, height);
        return true;
    }

    /** Cancel and Escape: put everything back. */
    @Override
    public void onClose() {
        AddonManager.restore(before);
        minecraft.setScreen(parent);
    }

    @Override
    public void renderBackground(GuiGraphics ctx, int mouseX, int mouseY, float delta) {
        // No blur, so elements can be placed against the game view.
    }

    @Override
    public boolean isPauseScreen() { return false; }
}
