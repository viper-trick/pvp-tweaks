package com.pvptweaks.mixin;

import com.mojang.blaze3d.platform.InputConstants;
import com.pvptweaks.config.PvpTweaksConfig;
import com.pvptweaks.gui.CpsTracker;
import com.pvptweaks.zoom.ZoomManager;
import net.minecraft.client.Minecraft;
import net.minecraft.client.MouseHandler;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.input.MouseButtonInfo;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MouseHandler.class)
public class MouseMixin {

    @Shadow @Final private Minecraft minecraft;

    private boolean pvptweaks$originalSmoothCameraState;

    @Inject(method = "onButton", at = @At("HEAD"))
    private void pvptweaks$onMouseButton(long window, MouseButtonInfo info, int action, CallbackInfo ci) {
        if (action == InputConstants.PRESS && minecraft != null && minecraft.options != null) {
            MouseButtonEvent click = new MouseButtonEvent(0.0, 0.0, info);
            if (minecraft.options.keyAttack.matchesMouse(click)) {
                CpsTracker.registerClick(0);
            } else if (minecraft.options.keyUse.matchesMouse(click)) {
                CpsTracker.registerClick(1);
            }
        }
    }

    @Inject(method = "handleAccumulatedMovement", at = @At("HEAD"), require = 0)
    private void pvptweaks$preUpdateMouse(CallbackInfo ci) {
        if (minecraft != null && minecraft.options != null) {
            pvptweaks$originalSmoothCameraState = minecraft.options.smoothCamera;
            if (ZoomManager.isZooming() && PvpTweaksConfig.get().zoomSmoothCamera) {
                minecraft.options.smoothCamera = true;
            }
        }
    }

    @Inject(method = "handleAccumulatedMovement", at = @At("RETURN"), require = 0)
    private void pvptweaks$postUpdateMouse(CallbackInfo ci) {
        if (minecraft != null && minecraft.options != null) {
            minecraft.options.smoothCamera = pvptweaks$originalSmoothCameraState;
        }
    }

    @Inject(method = "onScroll", at = @At("HEAD"), cancellable = true)
    private void pvptweaks$onMouseScroll(long window, double horizontal, double vertical, CallbackInfo ci) {
        if (ZoomManager.isZooming()) {
            ZoomManager.onMouseScroll(vertical);
            ci.cancel();
        }
    }
}
