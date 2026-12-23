package com.pvptweaks.gui;

import java.util.function.Consumer;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.network.chat.Component;

public class CustomSliderWidget extends AbstractSliderButton {
    private final String prefix;
    private final double min;
    private final double max;
    public double vanillaMin = Double.NaN;
    public double vanillaMax = Double.NaN;
    private final Consumer<Double> setter;
    private final boolean isInt;
    public boolean forced = false;

    public CustomSliderWidget(int x, int y, int width, int height, String prefix, double value, double min, double max, boolean isInt, Consumer<Double> setter) {
        super(x, y, width, height, Component.literal(""), (value - min) / (max - min));
        this.prefix = prefix;
        this.min = min;
        this.max = max;
        this.setter = setter;
        this.isInt = isInt;
        updateMessage();
    }

    /** Whole numbers are rounded, so 60 is not shown and stored as 59. */
    private double current() {
        double val = min + (value * (max - min));
        return isInt ? Math.round(val) : val;
    }

    @Override
    protected void updateMessage() {
        double val = current();
        if (forced) {
            String valStr = isInt ? String.valueOf((int) val) : String.format("%.1f", val);
            this.setMessage(Component.literal("§7" + prefix + ": " + valStr + "% (Forced)"));
            return;
        }
        String valStr = formatValueWithColor(val);
        this.setMessage(Component.literal(prefix + ": " + valStr).withStyle(style -> style.withColor(UiStyle.text() & 0xFFFFFF)));
    }

    private String formatValueWithColor(double val) {
        // If vanilla range is set and value is outside it, show red
        if (!Double.isNaN(vanillaMin) && val < vanillaMin) {
            String vs = isInt ? String.valueOf((int) val) : String.format("%.1f", val);
            return "§c" + vs + "§r";
        }
        if (!Double.isNaN(vanillaMax) && val > vanillaMax) {
            String vs = isInt ? String.valueOf((int) val) : String.format("%.1f", val);
            return "§c" + vs + "§r";
        }

        String lowerPrefix = prefix.toLowerCase();
        boolean isCrosshair = lowerPrefix.contains("size") || lowerPrefix.contains("gap") || 
                              lowerPrefix.contains("thickness") || lowerPrefix.contains("outline") ||
                              lowerPrefix.contains("red") || lowerPrefix.contains("green") ||
                              lowerPrefix.contains("blue") || lowerPrefix.contains("alpha");
        
        if (isCrosshair) {
            String valStr = isInt ? String.valueOf((int) val) : String.format("%.1f", val);
            return "§e" + valStr;
        }

        String valStr;
        if (val <= min + 0.001) {
            if (min == 0) {
                String pLower = prefix.toLowerCase();
                if (pLower.contains("vol")) {
                    valStr = "OFF";
                } else if (pLower.contains("part")) {
                    valStr = "none";
                } else {
                    valStr = "OFF";
                }
            } else {
                valStr = isInt ? String.valueOf((int) val) : String.format("%.1f", val);
            }
        } else if (val >= max - 0.001) {
            valStr = "MAX";
        } else {
            if (isInt) {
                valStr = String.valueOf((int) val);
            } else {
                valStr = String.format("%.1f", val);
            }
        }

        double checkVal = val;
        if (max <= 5.0) {
            checkVal = val * 100.0;
        }

        if (val <= min + 0.001) {
            return "§c" + valStr + "§r";
        } else if (val >= max - 0.001) {
            return "§d" + valStr + "§r";
        } else if (checkVal <= 25.001) {
            return "§6" + valStr + "§r";
        } else if (checkVal <= 50.001) {
            return "§e" + valStr + "§r";
        } else if (checkVal <= 75.001) {
            return "§b" + valStr + "§r";
        } else if (checkVal <= 100.001) {
            return "§a" + valStr + "§r";
        } else {
            return "§d" + valStr + "§r";
        }
    }

    @Override
    protected void applyValue() {
        double val = current();
        setter.accept(val);
    }

    @Override
    public void renderWidget(GuiGraphics context, int mouseX, int mouseY, float delta) {
        if (UiStyle.isMc()) {
            super.renderWidget(context, mouseX, mouseY, delta);
            return;
        }
        if (UiStyle.isColorful()) {
            int x = this.getX(), y = this.getY();
            int accent = this.active && !forced ? UiStyle.accent() : 0xFF555566;
            context.fill(x, y, x + this.width, y + this.height, 0xFF000000);
            context.fill(x + 1, y + 1, x + this.width - 1, y + this.height - 1, this.isHovered() ? accent : UiStyle.options.borders ? 0xFF33334A : 0xFF141422);
            context.fill(x + 2, y + 2, x + this.width - 2, y + this.height - 2, 0xFF141422);
            int fill = (int) (this.value * (this.width - 4));
            context.fill(x + 2, y + 2, x + 2 + fill, y + this.height - 2, (accent & 0x00FFFFFF) | 0x99000000);
            int knob = x + (int) (this.value * (this.width - 6));
            context.fill(knob, y, knob + 6, y + this.height, 0xFF000000);
            context.fill(knob + 1, y + 1, knob + 5, y + this.height - 1, 0xFFEEEEEE);
            var font = net.minecraft.client.Minecraft.getInstance().font;
            context.drawString(font, this.getMessage(), x + (this.width - font.width(this.getMessage())) / 2,
                    y + (this.height - 8) / 2, this.active ? 0xFFFFFFFF : 0xFF888888);
            return;
        }
        net.minecraft.client.gui.Font tr = net.minecraft.client.Minecraft.getInstance().font;

        if (!this.active) {
            RenderUtils.drawRoundedRect(context, this.getX(), this.getY(), this.width, this.height, 8, 0x30000000);
            RenderUtils.drawRoundedOutline(context, this.getX(), this.getY(), this.width, this.height, 8, 1, 0x20FFFFFF);
            int textX = this.getX() + (this.width - tr.width(this.getMessage())) / 2;
            int textY = this.getY() + (this.height - 8) / 2;
            context.drawString(tr, this.getMessage(), textX, textY, 0xFF888888);
            return;
        }

        if (forced) {
            RenderUtils.drawRoundedRect(context, this.getX(), this.getY(), this.width, this.height, 8, 0x30000000);
            RenderUtils.drawRoundedOutline(context, this.getX(), this.getY(), this.width, this.height, 8, 1, 0x20FFFFFF);
            int fillWidth = (int) (this.value * this.width);
            if (fillWidth > 0) {
                RenderUtils.drawRoundedFill(context, this.getX(), this.getY(), this.width, this.height, 8, fillWidth, 0x40808080);
            }
            int textX = this.getX() + (this.width - tr.width(this.getMessage())) / 2;
            int textY = this.getY() + (this.height - 8) / 2;
            context.drawString(tr, this.getMessage(), textX, textY, 0xFFAAAAAA);
            return;
        }

        RenderUtils.drawRoundedRect(context, this.getX(), this.getY(), this.width, this.height, 8, 0x50000000);
        if (UiStyle.options.borders) RenderUtils.drawRoundedOutline(context, this.getX(), this.getY(), this.width, this.height, 8, 1, 0x30FFFFFF);
        
        int fillWidth = (int) (this.value * this.width);
        if (fillWidth > 0) {
            RenderUtils.drawRoundedFill(context, this.getX(), this.getY(), this.width, this.height, 8, fillWidth, UiStyle.modernAccent() & 0x80FFFFFF);
        }
        
        // Draw outline when hovered
        if (this.isHovered()) {
            RenderUtils.drawRoundedOutline(context, this.getX(), this.getY(), this.width, this.height, 8, 1, UiStyle.modernAccent());
        }
        
        // Center text message
        int textX = this.getX() + (this.width - tr.width(this.getMessage())) / 2;
        int textY = this.getY() + (this.height - 8) / 2;
        context.drawString(tr, this.getMessage(), textX, textY, 0xFFFFFFFF);
    }
}
