package com.pvptweaks.api;

import java.util.function.BooleanSupplier;
import java.util.function.IntSupplier;

/**
 * An element on the in-game HUD. The player turns it on or off and moves or resizes it from the
 * addon's page; PvP Tweaks saves those choices with the rest of the settings.
 *
 * <p>The element is not drawn while the HUD is hidden (F1), while there is no world, or after
 * its renderer threw an exception (the error is logged once).
 */
public interface HudElement {

    String key();

    String label();

    /** Size before scaling, used for the frame in the Move / Resize screen. Default 40 x 10. */
    HudElement size(int width, int height);

    /** For elements whose size changes, for example with the length of their text. */
    HudElement size(IntSupplier width, IntSupplier height);

    /** Where the element is until the player moves it. Default: top left, 4 pixels from the corner. */
    HudElement defaultPosition(HudAnchor anchor, int offsetX, int offsetY);

    /** Size in percent until the player changes it, 25 to 400. Default 100. */
    HudElement defaultScale(int percent);

    /** Whether the element starts turned on. Default {@code true}. "Reset to Vanilla" always turns it off. */
    HudElement defaultEnabled(boolean enabled);

    /** Text shown when the mouse is over the element's ON/OFF button. */
    HudElement tooltip(String text);

    /**
     * Draws the element only while {@code condition} is true (for example only while holding a
     * sword). The Move / Resize screen always shows it.
     */
    HudElement visibleWhen(BooleanSupplier condition);

    /** Whether it is turned on. Always {@code false} while the whole addon is off. */
    boolean isEnabled();

    /** Turns the element on or off and saves the config. */
    void setEnabled(boolean enabled);
}
