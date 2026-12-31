package com.pvptweaks.mixin;

import com.pvptweaks.sound.SoundRedirects;
import java.util.Map;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.client.sounds.WeighedSoundEvents;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(SoundManager.class)
public class SoundManagerGetRedirect {

    @Shadow @Final private Map<ResourceLocation, WeighedSoundEvents> registry;

    @Inject(method = "getSoundEvent", at = @At("HEAD"), cancellable = true)
    private void pvptweaks$redirectGet(ResourceLocation id, CallbackInfoReturnable<WeighedSoundEvents> cir) {
        ResourceLocation target = SoundRedirects.get(id);
        if (target == null) return;
        WeighedSoundEvents replacement = this.registry.get(target);
        if (replacement != null) {
            cir.setReturnValue(replacement);
        }
    }
}
