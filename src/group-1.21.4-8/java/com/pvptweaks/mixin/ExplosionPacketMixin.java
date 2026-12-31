package com.pvptweaks.mixin;

import com.pvptweaks.ExplosionSource;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.game.ClientboundExplodePacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientPacketListener.class)
public class ExplosionPacketMixin {

    @Inject(method = "handleExplosion", at = @At("HEAD"))
    private void pvptweaks$trackExplosionSource(ClientboundExplodePacket packet, CallbackInfo ci) {
        // Runs twice: first on the network thread, where the level must not be read
        Minecraft mc = Minecraft.getInstance();
        if (mc.isSameThread() && mc.level != null)
            ExplosionSource.record(mc.level, packet.center(), packet.explosionParticle());
    }
}
