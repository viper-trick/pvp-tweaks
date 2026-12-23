package com.pvptweaks.api;

/**
 * Drawing calls for a {@link HudRenderer}, the same on every Minecraft version PvP Tweaks supports.
 *
 * <p>Colors are {@code 0xAARRGGBB}. A color with no alpha byte (such as {@code 0xFF5555}) is drawn
 * opaque. Text accepts Minecraft formatting codes ({@code "\u00a7c"} for red and so on).
 */
public interface HudCanvas {

    /** Width of the element, before scaling. */
    int width();

    /** Height of the element, before scaling. */
    int height();

    /** Size of the screen in GUI pixels, for elements that adapt to it. */
    int screenWidth();

    int screenHeight();

    /** Draws text with a shadow. */
    void text(String text, int x, int y, int color);

    void text(String text, int x, int y, int color, boolean shadow);

    /** Draws text centered on {@code centerX}, with a shadow. */
    void centeredText(String text, int centerX, int y, int color);

    /** Width of {@code text} in pixels, before scaling. */
    int textWidth(String text);

    /** Height of a line of text (9 pixels). */
    int lineHeight();

    /** Fills the rectangle from {@code (x1, y1)} to {@code (x2, y2)}, the second corner excluded. */
    void fill(int x1, int y1, int x2, int y2, int color);

    /** Draws a one-pixel border inside the rectangle {@code x, y, width, height}. */
    void outline(int x, int y, int width, int height, int color);

    /** Draws a 16x16 item icon, for example {@code "minecraft:totem_of_undying"}. Unknown ids draw nothing. */
    void item(String itemId, int x, int y);

    /** The accent color of the player's PvP Tweaks UI style, to match the rest of the mod. */
    int accentColor();

    /**
     * The Minecraft drawing object underneath ({@code GuiGraphics} on 1.21.x,
     * {@code GuiGraphicsExtractor} on 26.x), for addons built for one Minecraft version that need
     * more than the calls above. The element's position and scale are already applied.
     */
    Object graphics();
}
