package com.pvptweaks.mixin;

import com.pvptweaks.glint.GlintTypes;
import com.pvptweaks.glint.MaceGlint;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Draws our glints whenever Minecraft draws its own. */
@Mixin(MultiBufferSource.BufferSource.class)
public abstract class GlintBatchMixin {
    @Shadow
    public abstract void endBatch(RenderType type);

    @Inject(method = "endBatch(Lnet/minecraft/client/renderer/rendertype/RenderType;)V", at = @At("TAIL"))
    private void pvptweaks$drawGlints(RenderType type, CallbackInfo ci) {
        if (type != RenderTypes.glint() && type != RenderTypes.glintTranslucent()) return;
        endBatch(GlintTypes.get(type, MaceGlint.DENSITY));
        endBatch(GlintTypes.get(type, MaceGlint.BREACH));
    }
}
