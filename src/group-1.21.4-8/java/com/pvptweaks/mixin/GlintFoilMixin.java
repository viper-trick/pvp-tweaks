package com.pvptweaks.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.pvptweaks.glint.GlintTypes;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.ItemRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(ItemRenderer.class)
public class GlintFoilMixin {
    @ModifyExpressionValue(method = "getFoilBuffer", at = {
        @At(value = "INVOKE",
                target = "Lnet/minecraft/client/renderer/RenderType;glint()Lnet/minecraft/client/renderer/RenderType;"),
        @At(value = "INVOKE",
                target = "Lnet/minecraft/client/renderer/RenderType;glintTranslucent()Lnet/minecraft/client/renderer/RenderType;")
    })
    private static RenderType pvptweaks$colorGlint(RenderType vanilla) { return GlintTypes.swap(vanilla); }
}
