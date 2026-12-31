package com.pvptweaks.mixin;

import com.pvptweaks.gui.SliderPreview;
import net.minecraft.client.gui.GuiGraphics;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** Every color a menu draws goes through these methods, so the whole menu can fade. */
@Mixin(GuiGraphics.class)
public class SliderFadeMixin {
    @ModifyVariable(method = "fill(Lnet/minecraft/client/renderer/RenderType;IIIIII)V", at = @At("HEAD"),
            argsOnly = true, ordinal = 5)
    private int pvptweaks$fadeColor(int color) { return SliderPreview.fade(color); }

    @ModifyVariable(method = "fillGradient(Lcom/mojang/blaze3d/vertex/VertexConsumer;IIIIIII)V", at = @At("HEAD"),
            argsOnly = true, ordinal = 5)
    private int pvptweaks$fadeGradientTop(int color) { return SliderPreview.fade(color); }

    @ModifyVariable(method = "fillGradient(Lcom/mojang/blaze3d/vertex/VertexConsumer;IIIIIII)V", at = @At("HEAD"),
            argsOnly = true, ordinal = 6)
    private int pvptweaks$fadeGradientBottom(int color) { return SliderPreview.fade(color); }

    @ModifyVariable(method = "innerBlit", at = @At("HEAD"), argsOnly = true, ordinal = 4)
    private int pvptweaks$fadeTexture(int color) { return SliderPreview.fade(color); }

    /** Fonts treat an alpha below 4 as fully visible. */
    @ModifyVariable(
            method = {"drawString(Lnet/minecraft/client/gui/Font;Lnet/minecraft/util/FormattedCharSequence;IIIZ)I",
                "drawString(Lnet/minecraft/client/gui/Font;Ljava/lang/String;IIIZ)I"},
            at = @At("HEAD"), argsOnly = true, ordinal = 2)
    private int pvptweaks$fadeText(int color) {
        if (SliderPreview.menuAlpha() >= 1f) return color;
        int faded = SliderPreview.fade((color & 0xFC000000) == 0 ? color | 0xFF000000 : color);
        return (faded & 0xFC000000) == 0 ? faded & 0xFFFFFF | 0x04000000 : faded;
    }
}
