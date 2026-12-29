package com.pvptweaks.mixin;

import com.pvptweaks.glint.GlintHolder;
import com.pvptweaks.glint.MaceGlint;
import net.minecraft.client.renderer.feature.ItemFeatureRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Items are collected first and drawn later, so each one takes its glint along. */
@Mixin(ItemFeatureRenderer.Submit.class)
public class GlintSubmitMixin implements GlintHolder {
    @Unique private int pvptweaks$glint;

    @Override public int pvptweaks$getGlint() { return pvptweaks$glint; }

    @Override public void pvptweaks$setGlint(int glint) { pvptweaks$glint = glint; }

    @Inject(method = "<init>", at = @At("RETURN"))
    private void pvptweaks$takeGlint(CallbackInfo ci) {
        pvptweaks$glint = MaceGlint.drawing;
    }
}
