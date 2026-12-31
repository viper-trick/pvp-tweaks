package com.pvptweaks.mixin;

import com.pvptweaks.gui.SliderPreview;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** Every color a menu draws goes through these methods, so the whole menu can fade. */
@Mixin(GuiGraphicsExtractor.class)
public class SliderFadeMixin {
    @ModifyVariable(method = "innerFill", at = @At("HEAD"), argsOnly = true, ordinal = 4)
    private int pvptweaks$fadeColor(int color) { return SliderPreview.fade(color); }

    @ModifyVariable(method = "innerFill", at = @At("HEAD"), argsOnly = true, ordinal = 0)
    private Integer pvptweaks$fadeSecondColor(Integer color) {
        return color == null ? null : SliderPreview.fade(color);
    }

    @ModifyVariable(method = "text(Lnet/minecraft/client/gui/Font;Lnet/minecraft/util/FormattedCharSequence;IIIZ)V",
            at = @At("HEAD"), argsOnly = true, ordinal = 2)
    private int pvptweaks$fadeText(int color) { return SliderPreview.fade(color); }

    @ModifyVariable(
            method = "innerBlit(Lcom/mojang/renderpearl/api/pipeline/RenderPipeline;Lcom/mojang/renderpearl/api/textures/GpuTextureView;Lcom/mojang/renderpearl/api/textures/GpuSampler;IIIIFFFFI)V",
            at = @At("HEAD"), argsOnly = true, ordinal = 4)
    private int pvptweaks$fadeTexture(int color) { return SliderPreview.fade(color); }

    @ModifyVariable(method = "innerTiledBlit", at = @At("HEAD"), argsOnly = true, ordinal = 6)
    private int pvptweaks$fadeTiles(int color) { return SliderPreview.fade(color); }
}
