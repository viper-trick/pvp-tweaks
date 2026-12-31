package com.pvptweaks.gui;

import net.minecraft.client.gui.GuiGraphicsExtractor;

public class RenderUtils {

    public static void drawRoundedRect(GuiGraphicsExtractor ctx, int x, int y, int width, int height, int radius,
            int color) {
        if (!UiStyle.isModern()) radius = 0;
        if (radius <= 0) {
            ctx.fill(x, y, x + width, y + height, color);
            return;
        }
        radius = Math.min(radius, Math.min(width / 2, height / 2));

        ctx.fill(x + radius, y, x + width - radius, y + height, color);
        ctx.fill(x, y + radius, x + radius, y + height - radius, color);
        ctx.fill(x + width - radius, y + radius, x + width, y + height - radius, color);

        for (int dy = 0; dy < radius; dy++) {
            int dx = (int) Math.sqrt(radius * radius - (radius - dy) * (radius - dy));

            int topY = y + dy;
            int botY = y + height - dy - 1;

            ctx.fill(x + radius - dx, topY, x + radius, topY + 1, color);
            ctx.fill(x + width - radius, topY, x + width - radius + dx, topY + 1, color);
            ctx.fill(x + radius - dx, botY, x + radius, botY + 1, color);
            ctx.fill(x + width - radius, botY, x + width - radius + dx, botY + 1, color);
        }
    }

    public static void drawRoundedFill(GuiGraphicsExtractor ctx, int x, int y, int totalWidth, int height, int radius,
            int fillWidth, int color) {
        if (!UiStyle.isModern()) radius = 0;
        if (fillWidth <= 0 || height <= 0) return;
        fillWidth = Math.min(fillWidth, totalWidth);
        radius = Math.min(radius, height / 2);
        if (radius <= 0) {
            ctx.fill(x, y, x + fillWidth, y + height, color);
            return;
        }
        for (int row = 0; row < height; row++) {
            int leftX = x;
            int rightX = x + fillWidth;
            if (row < radius) {
                int dx = (int) Math.sqrt(radius * radius - (radius - row) * (radius - row));
                leftX = x + radius - dx;
                rightX = Math.min(rightX, x + totalWidth - radius + dx);
            } else if (row >= height - radius) {
                int dyFromBottom = row - (height - radius);
                int dx = (int) Math.sqrt(radius * radius - (dyFromBottom + 1) * (dyFromBottom + 1));
                leftX = x + radius - dx;
                rightX = Math.min(rightX, x + totalWidth - radius + dx);
            } else {
                rightX = Math.min(rightX, x + totalWidth);
            }
            if (leftX < rightX) {
                ctx.fill(leftX, y + row, rightX, y + row + 1, color);
            }
        }
    }

    public static void drawGradientRect(GuiGraphicsExtractor context, int x, int y, int width, int height,
            int startColor, int endColor) {
        boolean side = startColor == UiPalette.BACKGROUND; // the panels next to a preview
        if (side && UiStyle.isColorful()) {
            startColor = 0xE62A1C52;
            endColor = 0xF0080A18;
        }
        boolean background = startColor == UiPalette.GRADIENT_START;
        if (background) {
            if (UiStyle.isMc()) {
                startColor = 0x90000000;
                endColor = 0x90000000;
            } else if (UiStyle.isColorful()) {
                startColor = 0xE62A1C52;
                endColor = 0xF0080A18;
            }
        }
        if (background) {
            startColor = UiStyle.background(startColor);
            endColor = UiStyle.background(endColor);
        }
        context.fillGradient(x, y, x + width, y + height, startColor, endColor);
    }

    /** The line around a whole screen. Minecraft's own screens have none. */
    public static void frame(GuiGraphicsExtractor ctx, int x, int y, int w, int h) {
        if (!UiStyle.isMc())
            drawOutline(ctx, x, y, w, h, 1, UiStyle.isColorful() ? fade(UiStyle.accent(), 0x80) : UiPalette.BORDER);
    }

    /** The area behind a list. MC like: dark, between the two lines Minecraft draws around its lists. */
    public static void list(GuiGraphicsExtractor ctx, int x, int y, int w, int h) {
        if (UiStyle.isMc()) {
            ctx.fill(x, y, x + w, y + h, 0x70000000);
            ctx.fill(x, y - 2, x + w, y - 1, 0x40FFFFFF);
            ctx.fill(x, y - 1, x + w, y, 0xBF000000);
            ctx.fill(x, y + h, x + w, y + h + 1, 0xBF000000);
            ctx.fill(x, y + h + 1, x + w, y + h + 2, 0x40FFFFFF);
        } else if (UiStyle.isColorful()) {
            ctx.fill(x, y, x + w, y + h, 0xC0141422);
            drawOutline(ctx, x - 1, y - 1, w + 2, h + 2, 1, fade(UiStyle.accent(), 0x80));
        } else {
            drawRoundedRect(ctx, x, y, w, h, 4, 0x50000000);
            drawOutline(ctx, x, y, w, h, 1, 0x30FFFFFF);
        }
    }

    /** A small window over the screen. */
    public static void window(GuiGraphicsExtractor ctx, int x, int y, int w, int h) {
        if (UiStyle.isModern()) {
            drawRoundedRect(ctx, x, y, w, h, 6, 0xF0151515);
            drawRoundedOutline(ctx, x, y, w, h, 6, 1, UiPalette.BORDER);
            return;
        }
        boolean mc = UiStyle.isMc();
        ctx.fill(x, y, x + w, y + h, 0xFF000000);
        ctx.fill(x + 1, y + 1, x + w - 1, y + h - 1, mc ? 0xFF6E6E6E : UiStyle.accent());
        ctx.fill(x + 2, y + 2, x + w - 2, y + h - 2, mc ? 0xFF2B2B2B : 0xFF141422);
    }

    /** The box behind a tooltip with text at x, y. MC like: the colors of Minecraft's own tooltips. */
    public static void tooltip(GuiGraphicsExtractor ctx, int x, int y, int textWidth) {
        int x1 = x - 3, y1 = y - 3, x2 = x + textWidth + 3, y2 = y + 11;
        if (UiStyle.isModern()) {
            ctx.fill(x1 + 1, y1 + 1, x2 - 1, y2, 0xC0202020);
            return;
        }
        boolean mc = UiStyle.isMc();
        int line = mc ? 0xFF2A0A6E : UiStyle.accent();
        ctx.fill(x1, y1, x2, y2, 0xF0100010);
        drawOutline(ctx, x1, y1, x2 - x1, y2 - y1, 1, line);
    }

    /** The same color with another opacity. */
    public static int fade(int argb, int alpha) {
        return (argb & 0x00FFFFFF) | (alpha << 24);
    }

    public static void drawOutline(GuiGraphicsExtractor context, int x, int y, int width, int height, int thickness,
            int color) {
        context.fill(x, y, x + width, y + thickness, color);
        context.fill(x, y + height - thickness, x + width, y + height, color);
        context.fill(x, y, x + thickness, y + height, color);
        context.fill(x + width - thickness, y, x + width, y + height, color);
    }

    public static void drawRoundedOutline(GuiGraphicsExtractor ctx, int x, int y, int width, int height, int radius,
            int thickness, int color) {
        if (!UiStyle.isModern()) radius = 0;
        if (radius <= 0 || radius >= Math.min(width / 2, height / 2)) {
            drawOutline(ctx, x, y, width, height, thickness, color);
            return;
        }
        ctx.fill(x + radius, y, x + width - radius, y + thickness, color);
        ctx.fill(x + radius, y + height - thickness, x + width - radius, y + height, color);
        ctx.fill(x, y + radius, x + thickness, y + height - radius, color);
        ctx.fill(x + width - thickness, y + radius, x + width, y + height - radius, color);
        for (int dy = 0; dy < radius; dy++) {
            int dx = (int) Math.sqrt(radius * radius - (radius - dy) * (radius - dy));
            int topY = y + dy;
            int botY = y + height - dy - 1;
            ctx.fill(x + radius - dx, topY, x + radius - dx + thickness, topY + 1, color);
            ctx.fill(x + width - radius + dx - thickness, topY, x + width - radius + dx, topY + 1, color);
            ctx.fill(x + radius - dx, botY, x + radius - dx + thickness, botY + 1, color);
            ctx.fill(x + width - radius + dx - thickness, botY, x + width - radius + dx, botY + 1, color);
        }
    }

    public static int lerpColor(int color1, int color2, float delta) {
        int a1 = (color1 >> 24) & 0xFF;
        int r1 = (color1 >> 16) & 0xFF;
        int g1 = (color1 >> 8) & 0xFF;
        int b1 = color1 & 0xFF;

        int a2 = (color2 >> 24) & 0xFF;
        int r2 = (color2 >> 16) & 0xFF;
        int g2 = (color2 >> 8) & 0xFF;
        int b2 = color2 & 0xFF;

        int a = (int) (a1 + (a2 - a1) * delta);
        int r = (int) (r1 + (r2 - r1) * delta);
        int g = (int) (g1 + (g2 - g1) * delta);
        int b = (int) (b1 + (b2 - b1) * delta);

        return (a << 24) | (r << 16) | (g << 8) | b;
    }
}
