package com.pvptweaks.mixin;

import com.pvptweaks.gui.CustomSliderWidget;
import com.pvptweaks.gui.SliderPreview;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Fades a menu while one of its sliders is held, see {@link SliderPreview}. */
@Mixin(Screen.class)
public class SliderScreenMixin {
    @Inject(method = "extractRenderStateWithTooltipAndSubtitles", at = @At("HEAD"), cancellable = true)
    private void pvptweaks$fadeMenu(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta,
            CallbackInfo ci) {
        if (!SliderPreview.begin((Screen) (Object) this)) return;
        CustomSliderWidget slider = SliderPreview.end();
        if (slider != null) slider.extractRenderState(graphics, mouseX, mouseY, delta);
        ci.cancel();
    }

    @Inject(method = "extractRenderStateWithTooltipAndSubtitles", at = @At("RETURN"))
    private void pvptweaks$drawSlider(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta,
            CallbackInfo ci) {
        CustomSliderWidget slider = SliderPreview.end();
        if (slider == null) return;
        graphics.nextStratum();
        slider.extractRenderState(graphics, mouseX, mouseY, delta);
    }

    @Inject(method = "removed", at = @At("HEAD"))
    private void pvptweaks$closed(CallbackInfo ci) { SliderPreview.closed((Screen) (Object) this); }
}
