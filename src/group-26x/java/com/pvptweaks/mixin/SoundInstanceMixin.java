package com.pvptweaks.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.pvptweaks.sound.Loudness;
import net.minecraft.client.resources.sounds.AbstractSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Louder than in Minecraft. Quieter is done in SoundEngineMixin. */
@Mixin(AbstractSoundInstance.class)
public class SoundInstanceMixin {

    @ModifyReturnValue(method = "getVolume", at = @At("RETURN"))
    private float pvptweaks$louder(float original) {
        return original * Math.max(1f, Loudness.of((SoundInstance) (Object) this));
    }
}
