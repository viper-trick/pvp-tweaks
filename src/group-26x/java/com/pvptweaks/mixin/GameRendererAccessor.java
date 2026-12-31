package com.pvptweaks.mixin;

import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.LightmapRenderStateExtractor;
import net.minecraft.client.renderer.ScreenEffectRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(GameRenderer.class)
public interface GameRendererAccessor {
    @Accessor("screenEffectRenderer")
    ScreenEffectRenderer pvptweaks$getScreenEffects();

    @Accessor("lightmapRenderStateExtractor")
    LightmapRenderStateExtractor pvptweaks$getLightmapExtractor();
}
