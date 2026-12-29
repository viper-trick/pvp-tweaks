package com.pvptweaks.mixin;

import com.pvptweaks.glint.GlintHolder;
import com.pvptweaks.glint.MaceGlint;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ItemStackRenderState.LayerRenderState.class)
public class GlintLayerMixin implements GlintHolder {
    @Unique private int pvptweaks$glint;

    @Override public int pvptweaks$getGlint() { return pvptweaks$glint; }

    @Override public void pvptweaks$setGlint(int glint) { pvptweaks$glint = glint; }

    @Inject(method = "submit", at = @At("HEAD"))
    private void pvptweaks$startGlint(CallbackInfo ci) {
        MaceGlint.drawing = pvptweaks$glint;
    }

    @Inject(method = "submit", at = @At("RETURN"))
    private void pvptweaks$endGlint(CallbackInfo ci) {
        MaceGlint.drawing = MaceGlint.NONE;
    }
}
