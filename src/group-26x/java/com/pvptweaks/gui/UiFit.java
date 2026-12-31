package com.pvptweaks.gui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractSelectionList;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Keeps buttons and their text inside small windows. */
final class UiFit {
    private UiFit() {}

    /** The widget's own text in its middle, smaller if it is too long for it. */
    static void text(GuiGraphicsExtractor g, AbstractWidget w, int color) {
        centered(g, w.getMessage(), w.getX() + w.getWidth() / 2.0f, w.getY() + (w.getHeight() - 8) / 2,
                w.getWidth() - 4, color);
    }

    /** One centered line, smaller if it is wider than the room it has. */
    static void centered(GuiGraphicsExtractor g, Component text, float center, int y, int room, int color) {
        var font = Minecraft.getInstance().font;
        int length = font.width(text);
        if (length <= room) {
            g.text(font, text, (int) (center - length / 2.0f), y, color);
            return;
        }
        float scale = (float) room / length;
        HudScale.push(g, (int) (center - room / 2.0f), y + Math.round(4 - 4 * scale), scale);
        g.text(font, text, 0, 0, color);
        HudScale.pop(g);
    }

    /**
     * Pulls the widgets of a finished page towards its middle until none is cut off. Returns how much narrower it got,
     * 1 if everything fits.
     */
    static float narrow(Screen screen) {
        float middle = screen.width / 2.0f, factor = 1;
        for (var child : screen.children()) {
            if (!(child instanceof AbstractWidget w) || w instanceof AbstractSelectionList<?>) continue;
            float reach = Math.max(middle - w.getX(), w.getX() + w.getWidth() - middle);
            factor = Math.min(factor, (middle - 3) / reach);
        }
        if (factor >= 1) return 1;
        for (var child : screen.children()) {
            if (!(child instanceof AbstractWidget w) || w instanceof AbstractSelectionList<?>) continue;
            int left = Math.round(middle + (w.getX() - middle) * factor),
                    right = Math.round(middle + (w.getX() + w.getWidth() - middle) * factor);
            w.setX(left);
            w.setWidth(right - left);
        }
        return factor;
    }
}
