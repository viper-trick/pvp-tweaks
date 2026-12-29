package com.pvptweaks.gui;

import com.mojang.blaze3d.vertex.PoseStack;
import com.pvptweaks.config.PvpTweaksConfig;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
public class CpsHudRenderer {
    public static void render(GuiGraphics context, DeltaTracker tickCounter) {
        Minecraft client = Minecraft.getInstance();

        PvpTweaksConfig cfg = PvpTweaksConfig.get();
        if (!cfg.cpsEnabled) return;

        if (client.options.hideGui) return;
        if (client.screen instanceof CpsAdjusterScreen) return; // it draws its own preview

        String text;
        if (cfg.cpsShowLabel) {
            text = "L: " + CpsTracker.getLeftCps() + "  R: " + CpsTracker.getRightCps();
        } else {
            text = CpsTracker.getLeftCps() + " | " + CpsTracker.getRightCps();
        }
        
        int width = client.getWindow().getGuiScaledWidth();
        int height = client.getWindow().getGuiScaledHeight();
        int x = (int) (width * (cfg.cpsX / 100.0f));
        int y = (int) (height * (cfg.cpsY / 100.0f));

        PoseStack matrices = context.pose();
        matrices.pushPose();
        matrices.scale(cfg.cpsScale, cfg.cpsScale, 1.0f);
        
        float scaledX = x / cfg.cpsScale;
        float scaledY = y / cfg.cpsScale;

        int color = cfg.cpsRainbow ? getRainbowColor() : cfg.cpsColor;

        if (cfg.cpsShadow) {
            context.drawString(client.font, text, (int)scaledX, (int)scaledY, color);
        } else {
            context.drawString(client.font, text, (int)scaledX, (int)scaledY, color, false);
        }
        matrices.popPose();
    }

    public static int getRainbowColor() {
        float hue = (System.currentTimeMillis() % 4000) / 4000f;
        return hsbToRgb(hue, 0.8f, 1.0f);
    }

    public static int hsbToRgb(float hue, float saturation, float brightness) {
        int r = 0, g = 0, b = 0;
        if (saturation == 0) {
            r = g = b = (int) (brightness * 255.0f + 0.5f);
        } else {
            float h = (hue - (float) Math.floor(hue)) * 6.0f;
            float f = h - (float) Math.floor(h);
            float p = brightness * (1.0f - saturation);
            float q = brightness * (1.0f - saturation * f);
            float t = brightness * (1.0f - saturation * (1.0f - f));
            switch ((int) h) {
                case 0:
                    r = (int) (brightness * 255.0f + 0.5f);
                    g = (int) (t * 255.0f + 0.5f);
                    b = (int) (p * 255.0f + 0.5f);
                    break;
                case 1:
                    r = (int) (q * 255.0f + 0.5f);
                    g = (int) (brightness * 255.0f + 0.5f);
                    b = (int) (p * 255.0f + 0.5f);
                    break;
                case 2:
                    r = (int) (p * 255.0f + 0.5f);
                    g = (int) (brightness * 255.0f + 0.5f);
                    b = (int) (t * 255.0f + 0.5f);
                    break;
                case 3:
                    r = (int) (p * 255.0f + 0.5f);
                    g = (int) (q * 255.0f + 0.5f);
                    b = (int) (brightness * 255.0f + 0.5f);
                    break;
                case 4:
                    r = (int) (t * 255.0f + 0.5f);
                    g = (int) (p * 255.0f + 0.5f);
                    b = (int) (brightness * 255.0f + 0.5f);
                    break;
                case 5:
                    r = (int) (brightness * 255.0f + 0.5f);
                    g = (int) (p * 255.0f + 0.5f);
                    b = (int) (q * 255.0f + 0.5f);
                    break;
            }
        }
        return 0xFF000000 | (r << 16) | (g << 8) | b;
    }
}
