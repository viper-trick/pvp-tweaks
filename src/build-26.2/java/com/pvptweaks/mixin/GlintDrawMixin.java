package com.pvptweaks.mixin;

import com.pvptweaks.glint.GlintHolder;
import com.pvptweaks.glint.MaceGlint;
import net.minecraft.client.renderer.feature.ItemFeatureRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ItemFeatureRenderer.class)
public class GlintDrawMixin {
    @Inject(method = "prepareFoilSubmit", at = @At("HEAD"))
    private void pvptweaks$startGlint(CallbackInfo ci, @com.llamalad7.mixinextras.sugar.Local(argsOnly = true) ItemFeatureRenderer.Submit submit) {
        MaceGlint.drawing = ((GlintHolder) (Object) submit).pvptweaks$getGlint();
    }

    @Inject(method = "prepareFoilSubmit", at = @At("RETURN"))
    private void pvptweaks$endGlint(CallbackInfo ci) {
        MaceGlint.drawing = MaceGlint.NONE;
    }
}
