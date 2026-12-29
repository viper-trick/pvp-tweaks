package com.pvptweaks.mixin;

import com.pvptweaks.gui.CustomSliderWidget;
import com.pvptweaks.gui.SliderPreview;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Fades a menu while one of its sliders is held, see {@link SliderPreview}. */
@Mixin(Screen.class)
public class SliderScreenMixin {
    @Inject(method = "renderWithTooltipAndSubtitles", at = @At("HEAD"), cancellable = true)
    private void pvptweaks$fadeMenu(GuiGraphics graphics, int mouseX, int mouseY, float delta, CallbackInfo ci) {
        if (!SliderPreview.begin((Screen) (Object) this)) return;
        CustomSliderWidget slider = SliderPreview.end();
        if (slider != null) slider.render(graphics, mouseX, mouseY, delta);
        ci.cancel();
    }

    @Inject(method = "renderWithTooltipAndSubtitles", at = @At("RETURN"))
    private void pvptweaks$drawSlider(GuiGraphics graphics, int mouseX, int mouseY, float delta, CallbackInfo ci) {
        CustomSliderWidget slider = SliderPreview.end();
        if (slider == null) return;
        graphics.nextStratum();
        slider.render(graphics, mouseX, mouseY, delta);
    }

    @Inject(method = "removed", at = @At("HEAD"))
    private void pvptweaks$closed(CallbackInfo ci) {
        SliderPreview.closed((Screen) (Object) this);
    }
}
