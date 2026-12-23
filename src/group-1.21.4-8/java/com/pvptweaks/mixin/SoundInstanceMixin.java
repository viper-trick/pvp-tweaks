package com.pvptweaks.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;

import com.pvptweaks.ExplosionTracker;
import com.pvptweaks.config.PvpTweaksConfig;
import net.minecraft.client.resources.sounds.AbstractSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(AbstractSoundInstance.class)
public class SoundInstanceMixin {

    @ModifyReturnValue(method = "getVolume", at = @At("RETURN"))
    private float pvptweaks$modifyVolume(float original) {
        SoundInstance self = (SoundInstance)(Object) this;
        ResourceLocation id = self.getLocation();
        if (id == null) return original;
        PvpTweaksConfig cfg = PvpTweaksConfig.get();
        String path = id.getPath();

        // entity.generic.explode - identify by position what kind of explosion this is
        if (path.contains("wind_burst")) return original * cfg.getWindChargeMultiplier();
        if (path.equals("entity.generic.explode") || path.contains("explode") || path.contains("explosion")) {
            double x = self.getX(), y = self.getY(), z = self.getZ();
            if (ExplosionTracker.isNearCrystal(x, y, z)) {
                return original * cfg.getCrystalPopMultiplier();
            } else if (ExplosionTracker.isNearAnchor(x, y, z)) {
                return original * cfg.getRespawnAnchorMultiplier();
            } else {
                // Per-type "Other Explosions" volume
                ExplosionTracker.OtherType type = ExplosionTracker.getOtherType(x, y, z);
                float mult = otherTypeVolumeMultiplier(cfg, type);
                return original * mult;
            }
        }

        if (path.contains("totem")) {
            return original * cfg.getTotemPopMultiplier();
        } else if (path.contains("hurt") || path.contains("damage")) {
            return original * cfg.getHitMultiplier();
        }
        return original;
    }

    private static float otherTypeVolumeMultiplier(PvpTweaksConfig cfg,
                                                    ExplosionTracker.OtherType type) {
        if (type == null) return cfg.getExplosionMultiplier();
        return switch (type) {
            case TNT         -> cfg.getTntExplosionMultiplier();
            case CREEPER     -> cfg.getCreeperExplosionMultiplier();
            case BED         -> cfg.getBedExplosionMultiplier();
            case GHAST       -> cfg.getGhastExplosionMultiplier();
            case WIND_CHARGE -> cfg.getWindChargeMultiplier();
            default          -> cfg.getExplosionMultiplier();
        };
    }
}
