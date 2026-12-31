package com.pvptweaks;

import java.util.ArrayDeque;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import net.minecraft.world.entity.item.PrimedTnt;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.projectile.LargeFireball;
import net.minecraft.world.entity.projectile.WitherSkull;
import net.minecraft.world.entity.vehicle.MinecartTNT;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Finds out what exploded. Before 1.21.9 the server does not send the size of an explosion,
 * so this looks at what was there: a block, an entity, or an entity that was removed a moment ago.
 */
public final class ExplosionSource {
    private record Removed(Vec3 pos, boolean crystal, long time) {}

    private static final double RANGE = 1.5;
    private static final ArrayDeque<Removed> REMOVED = new ArrayDeque<>();

    private ExplosionSource() {}

    /** Crystals and TNT are removed right before their explosion arrives. */
    public static void removed(Entity entity) {
        boolean crystal = entity instanceof EndCrystal;
        if (!crystal && !(entity instanceof PrimedTnt) && !(entity instanceof MinecartTNT)) return;
        if (REMOVED.size() >= 64) REMOVED.removeFirst();
        REMOVED.addLast(new Removed(entity.position(), crystal, System.currentTimeMillis()));
    }

    public static void record(ClientLevel level, Vec3 c, ParticleOptions particle) {
        if (particle.getType() == ParticleTypes.GUST_EMITTER_SMALL
                || particle.getType() == ParticleTypes.GUST_EMITTER_LARGE) {
            ExplosionTracker.recordOther(c.x, c.y, c.z, ExplosionTracker.OtherType.WIND_CHARGE);
            return;
        }
        // The block itself only disappears after the explosion
        var block = level.getBlockState(BlockPos.containing(c)).getBlock();
        if (block == Blocks.RESPAWN_ANCHOR) {
            ExplosionTracker.recordAnchor(c.x, c.y, c.z);
            return;
        }
        if (block instanceof BedBlock) {
            ExplosionTracker.recordOther(c.x, c.y, c.z, ExplosionTracker.OtherType.BED);
            return;
        }

        long now = System.currentTimeMillis();
        REMOVED.removeIf(r -> now - r.time > 1000L);
        Removed nearest = null;
        for (Removed r : REMOVED) {
            double distance = r.pos.distanceToSqr(c);
            if (distance <= RANGE * RANGE && (nearest == null || distance < nearest.pos.distanceToSqr(c))) nearest = r;
        }
        if (nearest != null) {
            REMOVED.remove(nearest);
            if (nearest.crystal) ExplosionTracker.recordCrystal(c.x, c.y, c.z);
            else ExplosionTracker.recordOther(c.x, c.y, c.z, ExplosionTracker.OtherType.TNT);
            return;
        }

        ExplosionTracker.OtherType type = ExplosionTracker.OtherType.GENERIC;
        for (Entity entity : level.getEntities((Entity) null, AABB.ofSize(c, 5, 5, 5))) {
            if (entity instanceof Creeper) type = ExplosionTracker.OtherType.CREEPER;
            else if (entity instanceof LargeFireball || entity instanceof WitherSkull)
                type = ExplosionTracker.OtherType.GHAST;
            else continue;
            break;
        }
        ExplosionTracker.recordOther(c.x, c.y, c.z, type);
    }
}
