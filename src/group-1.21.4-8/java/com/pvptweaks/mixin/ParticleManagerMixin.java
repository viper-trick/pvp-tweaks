package com.pvptweaks.mixin;

import com.pvptweaks.ExplosionTracker;
import com.pvptweaks.PvpTweaksMod;
import com.pvptweaks.config.PvpTweaksConfig;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleEngine;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import java.util.HashSet;
import java.util.Set;

@Mixin(ParticleEngine.class)
public class ParticleManagerMixin {

    @Inject(
        method = "createParticle(Lnet/minecraft/core/particles/ParticleOptions;DDDDDD)Lnet/minecraft/client/particle/Particle;",
        at = @At("HEAD"), cancellable = true
    )
    private <T extends ParticleOptions> void pvptweaks$filter(
            T params, double x, double y, double z,
            double vx, double vy, double vz,
            CallbackInfoReturnable<Particle> cir) {

        ResourceLocation pid = BuiltInRegistries.PARTICLE_TYPE.getKey(params.getType());
        if (pid == null) return;
        PvpTweaksConfig cfg = PvpTweaksConfig.get();
        String p = pid.getPath();

        // Explosion particles - crystal and anchor use own sliders; "other" uses per-type
        if (p.equals("explosion") || p.equals("explosion_emitter")
                || p.equals("poof") || p.equals("large_smoke") || p.equals("smoke")) {
            float r;
            if (ExplosionTracker.isNearAnchor(x, y, z)) {
                r = cfg.getAnchorExplosionRatio();
            } else if (ExplosionTracker.isNearCrystal(x, y, z)) {
                r = cfg.getEnderExplosionRatio();
            } else {
                // Per-type "Other Explosions" particle ratio
                ExplosionTracker.OtherType type = ExplosionTracker.getOtherType(x, y, z);
                if (type == null && !p.startsWith("explosion")) return;
                r = otherTypeParticleRatio(cfg, type);
            }
            pvptweaks$apply(r, params, p, x, y, z, vx, vy, vz, cir);
            return;
        }

        // Wind charges make their own particles
        if (p.contains("gust")) {
            pvptweaks$apply(cfg.getWindChargeParticleRatio(), params, p, x, y, z, vx, vy, vz, cir);
            return;
        }

        // Ender flash – crystal pop (fireworks flash as well)
        if (p.equals("flash") && ExplosionTracker.isNearCrystal(x, y, z)) {
            float r = cfg.getEnderExplosionRatio();
            pvptweaks$apply(r, params, p, x, y, z, vx, vy, vz, cir);
            return;
        }

        // Crystal ambient
        if (p.equals("end_rod")) {
            float r = cfg.getCrystalRatio();
            pvptweaks$apply(r, params, p, x, y, z, vx, vy, vz, cir);
            return;
        }

        // Totem
        if (p.equals("totem_of_undying")) {
            float r = cfg.getTotemPopScale();
            pvptweaks$apply(r, params, p, x, y, z, vx, vy, vz, cir);
            return;
        }

        // Hit/Crit
        if (p.equals("crit") || p.equals("enchanted_hit") || p.equals("damage_indicator")) {
            if (!cfg.showHitParticles) cir.setReturnValue(null);
        }
    }

    @org.spongepowered.asm.mixin.Unique private static boolean pvptweaks$adding;

    /** Shows fewer particles below 100%, and more above it. */
    private void pvptweaks$apply(float ratio, ParticleOptions params, String name, double x, double y, double z,
                                 double vx, double vy, double vz, CallbackInfoReturnable<Particle> cir) {
        if (ratio <= 0f) { cir.setReturnValue(null); return; }
        // An emitter makes the particles that are counted here one by one, so it always stays
        if (name.contains("emitter") || pvptweaks$adding) return;
        if (ratio < 1f && Math.random() > ratio) { cir.setReturnValue(null); return; }
        if (ratio > 1f && Math.random() < ratio - 1f) {
            pvptweaks$adding = true;
            try {
                ((ParticleEngine) (Object) this).createParticle(params, x + (Math.random() - 0.5) * 0.6,
                    y + (Math.random() - 0.5) * 0.6, z + (Math.random() - 0.5) * 0.6, vx, vy, vz);
            } finally {
                pvptweaks$adding = false;
            }
        }
    }

    private static float otherTypeParticleRatio(PvpTweaksConfig cfg,
                                                  ExplosionTracker.OtherType type) {
        if (type == null) return cfg.getExplosionRatio();
        return switch (type) {
            case TNT         -> cfg.getTntExplosionParticleRatio();
            case CREEPER     -> cfg.getCreeperExplosionParticleRatio();
            case BED         -> cfg.getBedExplosionParticleRatio();
            case GHAST       -> cfg.getGhastExplosionParticleRatio();
            case WIND_CHARGE -> cfg.getWindChargeParticleRatio();
            default          -> cfg.getExplosionRatio();
        };
    }
}
