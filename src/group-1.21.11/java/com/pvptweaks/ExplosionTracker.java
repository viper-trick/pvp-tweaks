package com.pvptweaks;

/**
 * Remembers what the recent explosions were, so their sounds and particles get the right settings.
 * With several explosions close together, each sound and particle belongs to the nearest one.
 */
public final class ExplosionTracker {

    private static final long   WINDOW_MS = 800L;
    private static final double RADIUS_SQ = 10.0 * 10.0;

    /** Types of "Other Explosions" (non-crystal, non-anchor). */
    public enum OtherType { TNT, CREEPER, BED, GHAST, WIND_CHARGE, GENERIC }

    private enum Kind { CRYSTAL, ANCHOR, OTHER }

    private record Explosion(Kind kind, OtherType type, double x, double y, double z, long time) {}

    private static final Explosion[] RECENT = new Explosion[64];
    private static int next = 0;

    private ExplosionTracker() {}

    public static void recordAnchor(double x, double y, double z) {
        record(Kind.ANCHOR, null, x, y, z);
    }

    public static void recordCrystal(double x, double y, double z) {
        record(Kind.CRYSTAL, null, x, y, z);
    }

    /** Record a "other" explosion (TNT / Creeper / Bed / Ghast / Wind Charge). */
    public static void recordOther(double x, double y, double z, OtherType type) {
        record(Kind.OTHER, type, x, y, z);
    }

    public static boolean isNearAnchor(double x, double y, double z) {
        Explosion e = nearest(x, y, z);
        return e != null && e.kind == Kind.ANCHOR;
    }

    public static boolean isNearCrystal(double x, double y, double z) {
        Explosion e = nearest(x, y, z);
        return e != null && e.kind == Kind.CRYSTAL;
    }

    /**
     * Returns the OtherType for an explosion at (x,y,z), or null if the nearest
     * recent explosion was not an "other" one.
     */
    public static OtherType getOtherType(double x, double y, double z) {
        Explosion e = nearest(x, y, z);
        return e == null ? null : e.type;
    }

    // The packet is seen on the network thread as well
    private static synchronized void record(Kind kind, OtherType type, double x, double y, double z) {
        RECENT[next] = new Explosion(kind, type, x, y, z, System.currentTimeMillis());
        next = (next + 1) % RECENT.length;
    }

    /** The nearest recent explosion; the newest one when two were at the same place. */
    private static synchronized Explosion nearest(double x, double y, double z) {
        long now = System.currentTimeMillis();
        Explosion best = null;
        double bestDist = RADIUS_SQ;
        for (int i = 1; i <= RECENT.length; i++) {
            Explosion e = RECENT[Math.floorMod(next - i, RECENT.length)];
            if (e == null || now - e.time > WINDOW_MS) break;
            double dx = x - e.x, dy = y - e.y, dz = z - e.z;
            double dist = dx * dx + dy * dy + dz * dz;
            if (dist < bestDist) {
                bestDist = dist;
                best = e;
            }
        }
        return best;
    }
}
