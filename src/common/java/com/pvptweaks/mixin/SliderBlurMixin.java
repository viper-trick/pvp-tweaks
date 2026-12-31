package com.pvptweaks.mixin;

import com.pvptweaks.gui.SliderPreview;
import net.minecraft.client.Options;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** The blur behind a menu fades together with the menu. */
@Mixin(Options.class)
public class SliderBlurMixin {
    @Inject(method = "getMenuBackgroundBlurriness", at = @At("RETURN"), cancellable = true)
    private void pvptweaks$fadeBlur(CallbackInfoReturnable<Integer> cir) {
        if (SliderPreview.alpha() < 1f) cir.setReturnValue(Math.round(cir.getReturnValueI() * SliderPreview.alpha()));
    }
}
