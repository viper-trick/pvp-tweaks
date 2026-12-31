package com.pvptweaks.mixin;

import com.pvptweaks.gui.SliderPreview;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Fire on the screen while the Fire Overlay slider is held. */
@Mixin(Entity.class)
public class SliderFireMixin {
    @Inject(method = "isOnFire", at = @At("HEAD"), cancellable = true)
    private void pvptweaks$sampleFire(CallbackInfoReturnable<Boolean> cir) {
        if (SliderPreview.burning() && (Object) this == Minecraft.getInstance().player) cir.setReturnValue(true);
    }
}
