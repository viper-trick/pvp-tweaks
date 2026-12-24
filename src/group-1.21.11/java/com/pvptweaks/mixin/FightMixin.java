package com.pvptweaks.mixin;

import com.pvptweaks.fight.FightHud;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.game.ClientboundDamageEventPacket;
import net.minecraft.network.protocol.game.ClientboundEntityEventPacket;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Both hooks are at the end, which is only reached on the client thread. */
@Mixin(ClientPacketListener.class)
public class FightMixin {
    @Shadow private ClientLevel level;

    @Inject(method = "handleDamageEvent", at = @At("RETURN"))
    private void pvptweaks$damage(ClientboundDamageEventPacket packet, CallbackInfo ci) {
        if (level == null) return;
        FightHud.onDamage(packet, level.getEntity(packet.entityId()), level.getEntity(packet.sourceCauseId()));
    }

    @Inject(method = "handleEntityEvent", at = @At("TAIL"))
    private void pvptweaks$entityEvent(ClientboundEntityEventPacket packet, CallbackInfo ci) {
        Entity entity = level == null ? null : packet.getEntity(level);
        if (entity != null) FightHud.onEntityEvent(entity, packet.getEventId());
    }
}
