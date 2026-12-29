package com.pvptweaks.mixin;

import com.pvptweaks.fight.PotionHud;
import net.minecraft.client.gui.Gui;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Hides Minecraft's own effect icons while the Potion HUD shows the same effects. */
@Mixin(Gui.class)
public class EffectIconsMixin {
    @Inject(method = "extractEffects", at = @At("HEAD"), cancellable = true)
    private void pvptweaks$hideEffectIcons(CallbackInfo ci) {
        if (PotionHud.hidesVanillaIcons()) ci.cancel();
    }
}
