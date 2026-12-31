package com.pvptweaks.mixin;

import com.pvptweaks.zoom.ZoomManager;
import net.minecraft.client.Camera;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(GameRenderer.class)
public class GameRendererMixin {
    @Inject(method = "getFov", at = @At("RETURN"), cancellable = true)
    private void pvptweaks$modifyFov(Camera camera, float tickDelta, boolean useFovSetting,
            CallbackInfoReturnable<Float> cir) {
        float zoom = ZoomManager.getSmoothZoom();
        if (zoom > 1.0f) {
            cir.setReturnValue(cir.getReturnValue() / zoom);
        }
    }
}
