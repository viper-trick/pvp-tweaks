package com.pvptweaks.mixin;

import com.pvptweaks.lunge.FoodTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.game.ClientboundSetHealthPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientPacketListener.class)
public class LungeFoodSyncMixin {
    @Inject(method = "handleSetHealth", at = @At("TAIL"))
    private void pvptweaks$syncFood(ClientboundSetHealthPacket packet, CallbackInfo ci) {
        FoodTracker.serverUpdate(Minecraft.getInstance().player);
    }
}
