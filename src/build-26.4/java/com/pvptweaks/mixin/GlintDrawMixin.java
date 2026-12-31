package com.pvptweaks.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import com.pvptweaks.glint.GlintHolder;
import com.pvptweaks.glint.GlintTypes;
import com.pvptweaks.glint.MaceGlint;
import net.minecraft.client.renderer.feature.ItemFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ItemFeatureRenderer.class)
public class GlintDrawMixin {
    @Inject(method = "prepareMainSubmit", at = @At("HEAD"))
    private void pvptweaks$startGlint(ItemFeatureRenderer.Submit submit, CallbackInfo ci) {
        MaceGlint.drawing = ((GlintHolder) (Object) submit).pvptweaks$getGlint();
    }

    @Inject(method = "prepareMainSubmit", at = @At("RETURN"))
    private void pvptweaks$endGlint(ItemFeatureRenderer.Submit submit, CallbackInfo ci) {
        MaceGlint.drawing = MaceGlint.NONE;
    }

    @ModifyExpressionValue(method = "prepareMainSubmit", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/resources/model/geometry/BakedQuad$MaterialInfo;itemGlintRenderType()Lnet/minecraft/client/renderer/rendertype/RenderType;"))
    private RenderType pvptweaks$colorGlint(RenderType vanilla, @Local BakedQuad.MaterialInfo material) {
        return GlintTypes.swap(vanilla, material.sprite().atlasLocation());
    }
}
