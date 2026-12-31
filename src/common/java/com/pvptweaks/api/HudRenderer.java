package com.pvptweaks.api;

/**
 * Draws a HUD element. Coordinates are local to the element: {@code (0, 0)} is its top-left
 * corner and its size is the one given by {@link HudElement#size}. PvP Tweaks moves and scales
 * the drawing for you.
 */
@FunctionalInterface
public interface HudRenderer {

    /**
     * @param canvas  what to draw with
     * @param preview {@code true} in the Move / Resize screen, where there may be no world or no
     *                real data: draw sample content there so the player can see what they place
     */
    void render(HudCanvas canvas, boolean preview);
}
