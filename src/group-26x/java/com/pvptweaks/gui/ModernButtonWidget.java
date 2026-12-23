package com.pvptweaks.gui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;

public class ModernButtonWidget extends AbstractWidget {
    private float hoverProgress = 0f;
    private final Runnable onPress;
    private Runnable onDisabledClick = null;

    public ModernButtonWidget(int x, int y, int width, int height, Component message, Runnable onPress) {
        super(x, y, width, height, message);
        this.onPress = onPress;
    }

    private net.minecraft.client.gui.components.Button vanilla;

    private net.minecraft.client.gui.components.Button newVanilla() {
        return net.minecraft.client.gui.components.Button.builder(this.getMessage(), b -> {})
                .bounds(this.getX(), this.getY(), this.width, this.height).build();
    }

    private static void box(GuiGraphicsExtractor context, int x, int y, int w, int h, int accent, boolean lit) {
        context.fill(x, y, x + w, y + h, 0xFF000000);
        context.fill(x + 1, y + 1, x + w - 1, y + h - 1, UiStyle.options.borders || lit ? accent : 0xFF141422);
        context.fill(x + 2, y + 2, x + w - 2, y + h - 2, 0xFF141422);
        if (lit) context.fill(x + 2, y + 2, x + w - 2, y + h - 2, (accent & 0x00FFFFFF) | 0x66000000);
    }

    /** Sidebar entry of the hub for the two non modern styles. */
    static void drawCategory(GuiGraphicsExtractor context, String name, String glyph, int x, int y, int w, int h,
                             boolean selected, int mouseX, int mouseY, float delta) {
        var font = Minecraft.getInstance().font;
        boolean hovered = mouseX >= x && mouseX < x + w && mouseY >= y && mouseY < y + h;
        int color = UiStyle.categoryColor(name);
        if (UiStyle.isMc()) {
            var vanilla = net.minecraft.client.gui.components.Button.builder(Component.empty(), b -> {})
                    .bounds(x, y, w, h).build();
            vanilla.setFocused(selected);
            vanilla.extractRenderState(context, mouseX, mouseY, delta);
            if (UiStyle.options.icons) context.text(font, glyph, x + (w - font.width(glyph)) / 2, y + 6, color);
        } else {
            box(context, x, y, w, h, selected || hovered ? color : 0xFF33334A, selected);
            String[] icon = UiStyle.icon(name);
            int left = x + (w - 18) / 2;
            int top = y + 3 + (18 - icon.length * 2) / 2;
            for (int row = 0; UiStyle.options.icons && row < icon.length; row++) {
                for (int col = 0; col < icon[row].length(); col++) {
                    int c = UiStyle.iconColor(icon[row].charAt(col));
                    if (c != 0) context.fill(left + col * 2, top + row * 2, left + col * 2 + 2, top + row * 2 + 2, c);
                }
            }
        }
        context.text(font, name, x + (w - font.width(name)) / 2, y + (UiStyle.options.icons ? 23 : 14),
                UiStyle.isMc() || selected ? color : 0xFFC8C8D8);
    }

    public void setOnDisabledClick(Runnable r) { this.onDisabledClick = r; }

    @Override
    public boolean mouseClicked(MouseButtonEvent click, boolean doubled) {
        if (this.visible && click.x() >= this.getX() && click.x() <= this.getX() + this.width && click.y() >= this.getY() && click.y() <= this.getY() + this.height) {
            this.playDownSound(Minecraft.getInstance().getSoundManager());
            if (this.active) {
                if (onPress != null) onPress.run();
            } else if (onDisabledClick != null) {
                onDisabledClick.run();
            }
            return true;
        }
        return false;
    }

    private static final String[] RESET_ICON = {
        "x..xxxx..",
        "x.x....x.",
        "xx......x",
        "xxxx....x",
        "........x",
        "x.......x",
        ".x.....x.",
        "..x...x..",
        "...xxx...",
    };

    @Override
    protected void extractWidgetRenderState(GuiGraphicsExtractor context, int mouseX, int mouseY, float delta) {
        if (!this.visible) return;
        Component label = this.getMessage();
        if (!label.getString().equals("\u21ba")) {
            drawSkin(context, mouseX, mouseY, delta);
            return;
        }
        // reset buttons get a pixel icon: the font glyph is thin and hard to read
        this.setMessage(Component.empty());
        drawSkin(context, mouseX, mouseY, delta);
        this.setMessage(label);
        boolean lit = this.active && (this.isHovered() || this.isFocused());
        int color = !this.active ? 0xFF6A6A7A : !lit ? UiStyle.text()
                : UiStyle.isColorful() ? 0xFFFFFFFF : UiStyle.isModern() ? UiStyle.modernAccent() : 0xFFFFFF55;
        int left = this.getX() + (this.width - 9) / 2;
        int top = this.getY() + (this.height - 9) / 2;
        for (int pass = 1; pass >= 0; pass--) {
            for (int row = 0; row < 9; row++) {
                for (int col = 0; col < 9; col++) {
                    if (RESET_ICON[row].charAt(col) != 'x') continue;
                    context.fill(left + col + pass, top + row + pass, left + col + pass + 1, top + row + pass + 1,
                            pass == 1 ? 0xC0000000 : color);
                }
            }
        }
    }

    private void drawSkin(GuiGraphicsExtractor context, int mouseX, int mouseY, float delta) {
        if (!this.visible) return;

        if (UiStyle.isMc()) {
            if (vanilla == null) vanilla = newVanilla();
            vanilla.setPosition(this.getX(), this.getY());
            vanilla.setWidth(this.width);
            vanilla.setMessage(this.active ? UiStyle.tint(this.getMessage()) : this.getMessage());
            vanilla.active = this.active;
            vanilla.setFocused(this.isFocused());
            vanilla.extractRenderState(context, mouseX, mouseY, delta);
            return;
        }
        if (UiStyle.isColorful()) {
            box(context, this.getX(), this.getY(), this.width, this.height,
                    this.active ? UiStyle.accent() : 0xFF555566, this.active && (this.isHovered() || this.isFocused()));
            var font = Minecraft.getInstance().font;
            context.text(font, this.getMessage(), this.getX() + (this.width - font.width(this.getMessage())) / 2,
                    this.getY() + (this.height - 8) / 2, this.active ? UiStyle.text() : 0xFF888888);
            return;
        }

        if (!this.active) {
            RenderUtils.drawRoundedRect(context, this.getX(), this.getY(), this.width, this.height, this.width <= 22 ? 4 : 8, 0x30000000);
            RenderUtils.drawRoundedOutline(context, this.getX(), this.getY(), this.width, this.height, this.width <= 22 ? 4 : 8, 1, 0x20FFFFFF);
            int textWidth = Minecraft.getInstance().font.width(this.getMessage());
            context.text(Minecraft.getInstance().font, this.getMessage(),
                    this.getX() + (this.width - textWidth) / 2, this.getY() + (this.height - 8) / 2, 0xFF888888);
            return;
        }

        boolean hovered = this.isFocused() || this.isHovered();
        hoverProgress = Mth.lerp(delta * 0.2f, hoverProgress, hovered ? 1.0f : 0.0f);

        int bgColor = RenderUtils.lerpColor(UiPalette.BUTTON_IDLE, (UiStyle.modernAccent() & 0x00FFFFFF) | 0x40000000, hoverProgress);
        int borderColor = RenderUtils.lerpColor(UiStyle.options.borders ? UiPalette.BORDER : 0x00FFFFFF, UiStyle.modernAccent(), hoverProgress);

        RenderUtils.drawRoundedRect(context, this.getX(), this.getY(), this.width, this.height, this.width <= 22 ? 4 : 8, bgColor);
        RenderUtils.drawRoundedOutline(context, this.getX(), this.getY(), this.width, this.height, this.width <= 22 ? 4 : 8, 1, borderColor);

        int textColor = hovered ? UiStyle.modernAccent() : UiStyle.text();
        int textWidth = Minecraft.getInstance().font.width(this.getMessage());
        context.text(Minecraft.getInstance().font, this.getMessage(),
                this.getX() + (this.width - textWidth) / 2, this.getY() + (this.height - 8) / 2, textColor);
    }

    @Override
    protected void updateWidgetNarration(net.minecraft.client.gui.narration.NarrationElementOutput builder) {
        this.defaultButtonNarrationText(builder);
    }
}
