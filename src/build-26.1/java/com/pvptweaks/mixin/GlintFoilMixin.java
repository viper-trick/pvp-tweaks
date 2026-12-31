package com.pvptweaks.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.pvptweaks.glint.GlintTypes;
import net.minecraft.client.renderer.feature.ItemFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(ItemFeatureRenderer.class)
public class GlintFoilMixin {
    @ModifyExpressionValue(method = "getFoilRenderType", at = {
        @At(value = "INVOKE",
                target = "Lnet/minecraft/client/renderer/rendertype/RenderTypes;glint()Lnet/minecraft/client/renderer/rendertype/RenderType;"),
        @At(value = "INVOKE",
                target = "Lnet/minecraft/client/renderer/rendertype/RenderTypes;glintTranslucent()Lnet/minecraft/client/renderer/rendertype/RenderType;")
    })
    private static RenderType pvptweaks$colorGlint(RenderType vanilla) { return GlintTypes.swap(vanilla); }
}
