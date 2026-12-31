package com.pvptweaks.mixin;

import com.pvptweaks.zoom.ZoomManager;
import net.minecraft.client.Camera;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Zoom: divides the field of view that the game calculated. */
@Mixin(Camera.class)
public class GameRendererMixin {
    @Inject(method = "calculateFov", at = @At("RETURN"), cancellable = true)
    private void pvptweaks$modifyFov(CallbackInfoReturnable<Float> cir) {
        float zoom = ZoomManager.getSmoothZoom();
        if (zoom > 1.0f) {
            cir.setReturnValue(cir.getReturnValue() / zoom);
        }
    }
}
