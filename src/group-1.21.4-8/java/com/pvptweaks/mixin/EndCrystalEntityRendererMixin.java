package com.pvptweaks.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.pvptweaks.config.PvpTweaksConfig;
import net.minecraft.client.renderer.entity.EndCrystalRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import com.llamalad7.mixinextras.sugar.Local;

/** "Crystal Entity Size" for 1.21.4-1.21.8 (1.21.9+ has its own version of this mixin). */
@Mixin(EndCrystalRenderer.class)
public class EndCrystalEntityRendererMixin {

    // After the model's own pushPose, so vanilla's popPose undoes the scale before the beam is drawn.
    @Inject(
            method = "render(Lnet/minecraft/client/renderer/entity/state/EndCrystalRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V",
            at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/vertex/PoseStack;pushPose()V",
                    shift = At.Shift.AFTER, ordinal = 0))
    private void pvptweaks$scaleEndCrystal(CallbackInfo ci, @Local(argsOnly = true) PoseStack matrices) {
        float scale = PvpTweaksConfig.get().getEndCrystalScale();
        if (Float.compare(scale, 1.0f) != 0) {
            matrices.scale(scale, scale, scale);
        }
    }
}
