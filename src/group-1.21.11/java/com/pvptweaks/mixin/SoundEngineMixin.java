package com.pvptweaks.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.pvptweaks.sound.Loudness;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.SoundEngine;
import net.minecraft.sounds.SoundSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Makes sounds quieter. An explosion has volume 4: Minecraft plays it at 1, and uses the rest to let it be heard
 * from further away. Lowering that 4 to 40% would still play at 1, so the volume is lowered after that step.
 */
@Mixin(SoundEngine.class)
public class SoundEngineMixin {

    /** When a sound starts. */
    @WrapOperation(method = "play", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/client/sounds/SoundEngine;calculateVolume(FLnet/minecraft/sounds/SoundSource;)F"))
    private float pvptweaks$quieterStart(SoundEngine engine, float volume, SoundSource source, Operation<Float> original,
                                         @Local(argsOnly = true) SoundInstance sound) {
        return original.call(engine, volume, source) * Math.min(1f, Loudness.of(sound));
    }

    /** While it plays: moving sounds, and changes of Minecraft's own volume sliders. */
    @ModifyReturnValue(method = "calculateVolume(Lnet/minecraft/client/resources/sounds/SoundInstance;)F", at = @At("RETURN"))
    private float pvptweaks$quieter(float original, SoundInstance sound) {
        return original * Math.min(1f, Loudness.of(sound));
    }
}
