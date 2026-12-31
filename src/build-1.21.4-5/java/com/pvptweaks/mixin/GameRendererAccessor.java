package com.pvptweaks.mixin;

import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(GameRenderer.class)
public interface GameRendererAccessor {
    @Accessor("itemActivationTicks")
    int pvptweaks$getTotemTicks();

    @Accessor("itemActivationTicks")
    void pvptweaks$setTotemTicks(int ticks);
}
