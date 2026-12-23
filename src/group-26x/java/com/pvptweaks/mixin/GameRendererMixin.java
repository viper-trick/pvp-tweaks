package com.pvptweaks.mixin;

import net.minecraft.client.Camera;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * In 26.1, FOV is computed in Camera.getFov() instead of GameRenderer.getFov().
 * We inject into Camera.getFov() to apply zoom scaling.
 */
@Mixin(Camera.class)
public class GameRendererMixin {
    @Inject(method = "calculateFov", at = @At("RETURN"), cancellable = true)
    private void pvptweaks$modifyFov(CallbackInfoReturnable<Float> cir) {
        float zoom = com.pvptweaks.zoom.ZoomManager.getSmoothZoom();
        if (zoom > 1.0f) {
            cir.setReturnValue(cir.getReturnValue() / zoom);
        }
    }
}
