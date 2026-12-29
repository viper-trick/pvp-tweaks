package com.pvptweaks.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import com.pvptweaks.glint.GlintHolder;
import com.pvptweaks.glint.MaceGlint;
import net.minecraft.client.renderer.SubmitNodeStorage;
import net.minecraft.client.renderer.feature.ItemFeatureRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ItemFeatureRenderer.class)
public class GlintDrawMixin {
    @Inject(method = "render", at = @At(value = "INVOKE", ordinal = 0,
        target = "Lnet/minecraft/client/renderer/SubmitNodeStorage$ItemSubmit;foilType()Lnet/minecraft/client/renderer/item/ItemStackRenderState$FoilType;"))
    private void pvptweaks$startGlint(CallbackInfo ci, @Local SubmitNodeStorage.ItemSubmit submit) {
        MaceGlint.drawing = ((GlintHolder) (Object) submit).pvptweaks$getGlint();
    }

    @Inject(method = "render", at = @At("RETURN"))
    private void pvptweaks$endGlint(CallbackInfo ci) {
        MaceGlint.drawing = MaceGlint.NONE;
    }
}
