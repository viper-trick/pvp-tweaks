package com.pvptweaks.api;

/**
 * Where a HUD element sits until the player moves it. The element's matching corner or edge is
 * placed on the anchor, then moved by the offset (positive x is right, positive y is down), so
 * for right or bottom anchors use negative offsets to move inwards.
 */
public enum HudAnchor {
    TOP_LEFT(0, 0), TOP_CENTER(1, 0), TOP_RIGHT(2, 0),
    CENTER_LEFT(0, 1), CENTER(1, 1), CENTER_RIGHT(2, 1),
    BOTTOM_LEFT(0, 2), BOTTOM_CENTER(1, 2), BOTTOM_RIGHT(2, 2);

    private final int column;
    private final int row;

    HudAnchor(int column, int row) {
        this.column = column;
        this.row = row;
    }

    /** Left edge of an element of width {@code width} on a screen of width {@code screenWidth}, before the offset. */
    public int x(int screenWidth, int width) {
        return column == 0 ? 0 : column == 1 ? (screenWidth - width) / 2 : screenWidth - width;
    }

    /**
     * Top edge of an element of height {@code height} on a screen of height {@code screenHeight}, before the offset.
     */
    public int y(int screenHeight, int height) {
        return row == 0 ? 0 : row == 1 ? (screenHeight - height) / 2 : screenHeight - height;
    }
}
