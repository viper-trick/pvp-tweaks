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

    /** Draws over what is already there, items too. */
    static void over(GuiGraphics g, Runnable draw) {
        // Items are drawn in front of everything at the usual depth
        g.pose().pushPose();
        g.pose().translate(0, 0, 400);
        draw.run();
        g.pose().popPose();
    }
}
