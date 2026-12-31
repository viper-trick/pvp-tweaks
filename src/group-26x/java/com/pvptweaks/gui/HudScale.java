package com.pvptweaks.gui;

import net.minecraft.client.gui.GuiGraphicsExtractor;

/** Draws a HUD element at a position and size: inside push and pop its top-left corner is 0, 0. */
final class HudScale {
    private HudScale() {}

    static void push(GuiGraphicsExtractor g, int x, int y, float scale) {
        g.pose().pushMatrix();
        g.pose().translate(x, y);
        g.pose().scale(scale, scale);
    }

    static void pop(GuiGraphicsExtractor g) {
        g.pose().popMatrix();
    }

    /** Draws over what is already there, items too. */
    static void over(GuiGraphicsExtractor g, Runnable draw) {
        g.nextStratum();
        draw.run();
    }
}
