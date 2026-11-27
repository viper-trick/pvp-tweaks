package com.pvptweaks.mixin;

import com.pvptweaks.lunge.FoodTracker;
import com.pvptweaks.lunge.Spears;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.item.component.PiercingWeapon;
import net.minecraft.world.item.component.SwingAnimation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MultiPlayerGameMode.class)
public class LungeJabMixin {
    /** A spear jab. Same conditions as vanilla's lunge.json + Player#lungeForwardMaybe. */
    @Inject(method = "piercingAttack", at = @At("HEAD"))
    private void pvptweaks$onJab(SwingAnimation swing, PiercingWeapon weapon, CallbackInfo ci) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null || player.getAbilities().invulnerable) return;
        if (player.isPassenger() || player.isFallFlying() || player.isInWater()) return;

        int level = Spears.lungeLevel(player.getMainHandItem());
        if (level > 0 && FoodTracker.get(player).canLunge()) {
            FoodTracker.lunged(player, level);
        }
    }
}
