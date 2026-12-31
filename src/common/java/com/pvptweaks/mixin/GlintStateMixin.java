package com.pvptweaks.mixin;

import com.pvptweaks.glint.GlintHolder;
import com.pvptweaks.glint.MaceGlint;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ItemStackRenderState.class)
public class GlintStateMixin {
    @Inject(method = "newLayer", at = @At("RETURN"))
    private void pvptweaks$rememberGlint(CallbackInfoReturnable<ItemStackRenderState.LayerRenderState> cir) {
        ((GlintHolder) cir.getReturnValue()).pvptweaks$setGlint(MaceGlint.building);
    }
}
