package com.pvptweaks.gui;

import java.util.Locale;
import java.util.function.Consumer;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/** Color square, hue bar, opacity bar, hex code and a few ready colors. */
public class ColorPickerScreen extends Screen {
    private static final int SQUARE_W = 130, SQUARE_H = 100, BAR = 12, GAP = 8, SIDE = 80;
    private static final int SWATCH = 12, SWATCH_STEP = 17;
    private static final int[] READY = {
        0xFE3B30, 0xFFA500, 0xFFCC00, 0x34C759, 0x5AC8FA,
        0x007AFF, 0xAF52DE, 0xFF2D55, 0xFFFFFF, 0x1C1C1E
    };

    private enum Area {
        NONE, SQUARE, HUE, OPACITY
    }

    private final Screen parent;
    private final Consumer<Integer> onSave;
    private final int initialColor;
    private final boolean withOpacity;

    private int rgb;
    private int alpha;
    /** Kept apart from the color: black, white and grays have no hue of their own. */
    private float hue, saturation, brightness;

    private int left, top, side;
    private Area dragging = Area.NONE;
    private boolean settingText;
    private boolean closed;
    private EditBox hexField;
    private ModernButtonWidget saveButton;

    public ColorPickerScreen(Screen parent, int initialColor, Consumer<Integer> onSave) {
        this(parent, initialColor, true, onSave);
    }

    public ColorPickerScreen(Screen parent, int initialColor, boolean withOpacity, Consumer<Integer> onSave) {
        super(Component.literal("Color Picker"));
        this.parent = parent;
        this.initialColor = withOpacity ? initialColor : initialColor | 0xFF000000;
        this.withOpacity = withOpacity;
        this.onSave = onSave;
        this.alpha = this.initialColor >>> 24;
        setRgb(initialColor & 0xFFFFFF);
    }

    @Override
    protected void init() {
        closed = false;
        int total = hueX() - left + BAR + (withOpacity ? GAP + BAR : 0) + GAP + SIDE;
        left = (width - total) / 2;
        top = Math.max(34, (height - SQUARE_H - 32) / 2);
        side = left + total - SIDE;

        hexField = new EditBox(font, side, top + 30, SIDE, 18, Component.literal("Hex code"));
        hexField.setMaxLength(9);
        showHex();
        hexField.setResponder(this::typed);
        addRenderableWidget(hexField);

        int y = top + SQUARE_H + 12;
        addRenderableWidget(
                new ModernButtonWidget(width / 2 - 84, y, 80, 20, Component.literal("Cancel"), this::onClose));
        saveButton = new ModernButtonWidget(width / 2 + 4, y, 80, 20, Component.literal("§aSave"), this::save);
        addRenderableWidget(saveButton);
    }

    private void save() {
        onSave.accept(color());
        if (!closed) onClose(); // some callers open their own screen
    }

    @Override
    public void removed() {
        closed = true;
        super.removed();
    }

    @Override
    public void onClose() { minecraft.setScreenAndShow(parent); }

    private int color() { return alpha << 24 | rgb; }
    private int hueX() { return left + SQUARE_W + GAP; }
    private int opacityX() { return hueX() + BAR + GAP; }

    // color
    private void setRgb(int value) {
        rgb = value;
        float r = (value >> 16 & 255) / 255f, g = (value >> 8 & 255) / 255f, b = (value & 255) / 255f;
        float max = Math.max(r, Math.max(g, b)), range = max - Math.min(r, Math.min(g, b));
        brightness = max;
        if (max > 0) saturation = range / max;
        if (range > 0) {
            float sector = max == r ? (g - b) / range : max == g ? 2 + (b - r) / range : 4 + (r - g) / range;
            hue = (sector + 6) % 6 / 6;
        }
    }

    private static int fromHsv(float h, float s, float v) {
        return channel(5, h, s, v) << 16 | channel(3, h, s, v) << 8 | channel(1, h, s, v);
    }

    private static int channel(int offset, float h, float s, float v) {
        float k = (offset + h * 6) % 6;
        return Math.round(255 * v * (1 - s * Math.max(0, Math.min(1, Math.min(k, 4 - k)))));
    }

    private void showHex() {
        settingText = true;
        hexField.setValue(
                withOpacity ? String.format(Locale.ROOT, "%08X", color()) : String.format(Locale.ROOT, "%06X", rgb));
        settingText = false;
        setValid(true);
    }

    private void setValid(boolean valid) {
        hexField.setTextColor(valid ? 0xFFE0E0E0 : 0xFFFF5555);
        if (saveButton != null) saveButton.active = valid;
    }

    /** RRGGBB, or AARRGGBB with opacity first. */
    private void typed(String text) {
        if (settingText) return;
        String hex = text.startsWith("#") ? text.substring(1) : text;
        boolean valid = hex.matches(withOpacity ? "[0-9a-fA-F]{6}|[0-9a-fA-F]{8}" : "[0-9a-fA-F]{6}");
        if (valid) {
            int value = (int) Long.parseLong(hex, 16);
            alpha = hex.length() == 8 ? value >>> 24 : 255;
            setRgb(value & 0xFFFFFF);
        }
        setValid(valid);
    }

    // mouse
    private Area areaAt(double x, double y) {
        if (y < top || y >= top + SQUARE_H) return Area.NONE;
        if (x >= left && x < left + SQUARE_W) return Area.SQUARE;
        if (x >= hueX() && x < hueX() + BAR) return Area.HUE;
        if (withOpacity && x >= opacityX() && x < opacityX() + BAR) return Area.OPACITY;
        return Area.NONE;
    }

    private static float part(double at, int start, int length) {
        return (float) Math.max(0, Math.min(1, (at - start) / (length - 1)));
    }

    private void pick(double x, double y) {
        float down = part(y, top, SQUARE_H);
        switch (dragging) {
            case SQUARE -> {
                saturation = part(x, left, SQUARE_W);
                brightness = 1 - down;
                rgb = fromHsv(hue, saturation, brightness);
            }
            case HUE -> {
                hue = Math.min(down, 0.9999f);
                rgb = fromHsv(hue, saturation, brightness);
            }
            case OPACITY -> alpha = Math.round(255 * (1 - down));
            default -> { return; }
        }
        showHex();
    }

    private boolean press(double x, double y) {
        for (int i = 0; i < READY.length; i++) {
            int sx = side + i % 5 * SWATCH_STEP, sy = top + 56 + i / 5 * SWATCH_STEP;
            if (x >= sx && x < sx + SWATCH && y >= sy && y < sy + SWATCH) {
                setRgb(READY[i]);
                showHex();
                return true;
            }
        }
        dragging = areaAt(x, y);
        pick(x, y);
        return dragging != Area.NONE;
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent click, boolean doubled) {
        return super.mouseClicked(click, doubled) || press(click.x(), click.y());
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent click, double deltaX, double deltaY) {
        if (dragging == Area.NONE) return super.mouseDragged(click, deltaX, deltaY);
        pick(click.x(), click.y());
        return true;
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent click) {
        dragging = Area.NONE;
        return super.mouseReleased(click);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontal, double vertical) {
        Area area = areaAt(mouseX, mouseY);
        int step = vertical > 0 ? 1 : -1;
        if (vertical == 0) return false;
        if (area == Area.HUE) {
            hue = Math.max(0, Math.min(0.9999f, hue - step / 72f));
            rgb = fromHsv(hue, saturation, brightness);
        } else if (area == Area.OPACITY) {
            // 5% at a time, on round numbers
            int percent = Math.round(Math.round(alpha / 2.55f) / 5f) * 5 + step * 5;
            alpha = Math.round(Math.max(0, Math.min(100, percent)) * 2.55f);
        } else {
            return false;
        }
        showHex();
        return true;
    }

    // drawing
    @Override
    public void extractBackground(GuiGraphicsExtractor ctx, int mouseX, int mouseY, float delta) {
        super.extractBackground(ctx, mouseX, mouseY, delta);
        RenderUtils.drawGradientRect(ctx, 0, 0, width, height, UiPalette.GRADIENT_START, UiPalette.GRADIENT_END);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor ctx, int mouseX, int mouseY, float delta) {
        super.extractRenderState(ctx, mouseX, mouseY, delta);
        ctx.centeredText(font, Component.literal("§lCOLOR PICKER"), width / 2, 14, UiStyle.highlight());

        // every column fades from its full color at the top to black at the bottom
        for (int i = 0; i < SQUARE_W; i++) {
            int full = 0xFF000000 | fromHsv(hue, i / (SQUARE_W - 1f), 1);
            ctx.fillGradient(left + i, top, left + i + 1, top + SQUARE_H, full, 0xFF000000);
        }
        for (int i = 0; i < SQUARE_H; i++) {
            ctx.fill(hueX(), top + i, hueX() + BAR, top + i + 1,
                    0xFF000000 | fromHsv(Math.min(i / (SQUARE_H - 1f), 0.9999f), 1, 1));
        }
        frame(ctx, left, top, SQUARE_W, SQUARE_H);
        frame(ctx, hueX(), top, BAR, SQUARE_H);
        marker(ctx, left + Math.round(saturation * (SQUARE_W - 1)) - 2,
                top + Math.round((1 - brightness) * (SQUARE_H - 1)) - 2, 5, 5);
        marker(ctx, hueX() - 1, top + Math.round(hue * (SQUARE_H - 1)) - 1, BAR + 2, 3);
        if (withOpacity) {
            checkers(ctx, opacityX(), top, BAR, SQUARE_H);
            ctx.fillGradient(opacityX(), top, opacityX() + BAR, top + SQUARE_H, 0xFF000000 | rgb, rgb);
            frame(ctx, opacityX(), top, BAR, SQUARE_H);
            marker(ctx, opacityX() - 1, top + Math.round((1 - alpha / 255f) * (SQUARE_H - 1)) - 1, BAR + 2, 3);
            ctx.text(font, Component.literal("Opacity: " + Math.round(alpha / 2.55f) + "%"), side, top + SQUARE_H - 9,
                    UiPalette.TEXT_SECONDARY);
        }

        // the color before, and the color now
        checkers(ctx, side, top, SIDE, 24);
        ctx.fill(side, top, side + SIDE / 2, top + 24, initialColor);
        ctx.fill(side + SIDE / 2, top, side + SIDE, top + 24, color());
        frame(ctx, side, top, SIDE, 24);

        for (int i = 0; i < READY.length; i++) {
            int sx = side + i % 5 * SWATCH_STEP, sy = top + 56 + i / 5 * SWATCH_STEP;
            ctx.fill(sx, sy, sx + SWATCH, sy + SWATCH, 0xFF000000 | READY[i]);
            frame(ctx, sx, sy, SWATCH, SWATCH);
        }
    }

    private static void frame(GuiGraphicsExtractor ctx, int x, int y, int w, int h) {
        RenderUtils.drawOutline(ctx, x - 1, y - 1, w + 2, h + 2, 1, 0xFF000000);
    }

    private static void marker(GuiGraphicsExtractor ctx, int x, int y, int w, int h) {
        frame(ctx, x, y, w, h);
        RenderUtils.drawOutline(ctx, x, y, w, h, 1, 0xFFFFFFFF);
    }

    /** Shows through where a color is transparent. */
    private static void checkers(GuiGraphicsExtractor ctx, int x, int y, int w, int h) {
        ctx.fill(x, y, x + w, y + h, 0xFFB0B0B0);
        for (int cy = 0; cy < h; cy += 4) {
            for (int cx = cy / 4 % 2 * 4; cx < w; cx += 8) {
                ctx.fill(x + cx, y + cy, x + Math.min(cx + 4, w), y + Math.min(cy + 4, h), 0xFF707070);
            }
        }
    }
}
