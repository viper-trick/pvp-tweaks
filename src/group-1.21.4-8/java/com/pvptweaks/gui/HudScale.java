package com.pvptweaks.gui;

import net.minecraft.client.gui.GuiGraphics;

/** Draws a HUD element at a position and size: inside push and pop its top-left corner is 0, 0. */
final class HudScale {
    private HudScale() {}

    static void push(GuiGraphics g, int x, int y, float scale) {
        g.pose().pushPose();
        g.pose().translate(x, y, 0);
        g.pose().scale(scale, scale, 1.0f);
    }

    static void pop(GuiGraphics g) {
        g.pose().popPose();
    }
}
