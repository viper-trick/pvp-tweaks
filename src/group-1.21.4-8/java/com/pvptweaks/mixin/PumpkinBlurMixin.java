package com.pvptweaks.mixin;

import com.pvptweaks.config.PvpTweaksConfig;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Hides the carved pumpkin overlay, which is drawn as a texture over the HUD. */
@Mixin(Gui.class)
public class PumpkinBlurMixin {

    @Inject(method = "renderTextureOverlay", at = @At("HEAD"), cancellable = true)
    private void pvptweaks$hidePumpkin(GuiGraphics graphics, ResourceLocation texture, float alpha, CallbackInfo ci) {
        if (PvpTweaksConfig.get().disablePumpkinBlur && texture.getPath().contains("pumpkin")) {
            ci.cancel();
        }
    }
}
