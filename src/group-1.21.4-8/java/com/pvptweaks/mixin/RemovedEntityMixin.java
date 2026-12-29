package com.pvptweaks.mixin;

import com.pvptweaks.ExplosionSource;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Entity.class)
public class RemovedEntityMixin {
    @Inject(method = "setRemoved", at = @At("HEAD"))
    private void pvptweaks$rememberExplosive(Entity.RemovalReason reason, CallbackInfo ci) {
        Entity self = (Entity) (Object) this;
        if (!self.isRemoved() && self.level() instanceof ClientLevel) ExplosionSource.removed(self);
    }
}
