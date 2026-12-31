package com.pvptweaks.mixin;

import com.pvptweaks.config.PvpTweaksConfig;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.Hud;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Hides the carved pumpkin overlay, which is drawn as a texture over the HUD. */
@Mixin(Hud.class)
public class PumpkinBlurMixin {

    @Inject(method = "extractTextureOverlay", at = @At("HEAD"), cancellable = true)
    private void pvptweaks$hidePumpkin(GuiGraphicsExtractor graphics, Identifier texture, float alpha,
            CallbackInfo ci) {
        if (PvpTweaksConfig.get().disablePumpkinBlur && texture.getPath().contains("pumpkin")) {
            ci.cancel();
        }
    }
}
