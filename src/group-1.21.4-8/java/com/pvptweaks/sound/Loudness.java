package com.pvptweaks.sound;

import com.pvptweaks.ExplosionTracker;
import com.pvptweaks.config.PvpTweaksConfig;
import com.pvptweaks.config.SoundProfile;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.resources.ResourceLocation;

/** How loud the player set a sound: 1 is as loud as in Minecraft. */
public final class Loudness {
    private Loudness() {}

    public static float of(SoundInstance sound) {
        ResourceLocation id = sound.getLocation();
        if (id == null || CustomSoundManager.isPlain(sound)) return 1f;
        PvpTweaksConfig cfg = PvpTweaksConfig.get();
        SoundProfile own = cfg.extraSounds.get(id.toString()); // added by the player, goes before the kinds below
        if (own != null) return own.volumePct / 100f;

        String path = id.getPath();
        if (path.contains("wind_burst")) return cfg.getWindChargeMultiplier();
        if (path.contains("explode") || path.contains("explosion")) return explosion(cfg, sound.getX(), sound.getY(), sound.getZ());
        if (path.contains("totem")) return cfg.getTotemPopMultiplier();
        if (path.contains("hurt") || path.contains("damage")) return cfg.getHitMultiplier();
        if (path.contains("shield") && path.contains("break")) return cfg.soundShieldBreak.volumePct / 100f;
        return 1f;
    }

    /** All explosions share a sound, so the kind comes from what exploded there. */
    private static float explosion(PvpTweaksConfig cfg, double x, double y, double z) {
        if (ExplosionTracker.isNearCrystal(x, y, z)) return cfg.getCrystalPopMultiplier();
        if (ExplosionTracker.isNearAnchor(x, y, z)) return cfg.getRespawnAnchorMultiplier();
        ExplosionTracker.OtherType type = ExplosionTracker.getOtherType(x, y, z);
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
