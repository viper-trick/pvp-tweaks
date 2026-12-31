package com.pvptweaks.fight;

import com.pvptweaks.api.AddonContext;
import com.pvptweaks.api.ChoiceSetting;
import com.pvptweaks.api.HudAnchor;
import com.pvptweaks.api.HudCanvas;
import com.pvptweaks.api.PvpTweaksApi;
import com.pvptweaks.api.SliderSetting;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.client.Minecraft;
import net.minecraft.network.protocol.game.ClientboundDamageEventPacket;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Reach, combo and fight summary. Built with the addon API, so the page, the
 * Move / Resize screen, profiles and resets come from there.
 *
 * <p>A hit counts when the server says that damage was dealt, not when the player clicks.
 */
public final class FightHud {
    private static final byte DEATH = 3;
    private static final byte TOTEM = 35;
    private static final String KILL = "After a Kill";
    private static final String EVERY = "After Every Fight";
    /**
     * Waiting for a kill, a fight is only forgotten after a long break, so eating or running away does not restart it.
     */
    private static final int FORGET_TICKS = 60 * 20;
    private static final int MIN_HITS = 3;
    private static final int WHITE = 0xFFFFFFFF;
    private static final int GRAY = 0xFFB8B8C0;
    private static final int YELLOW = 0xFFFFD84A;

    private static SliderSetting reachSeconds;
    private static SliderSetting comboExtra;
    private static ChoiceSetting showWhen;
    private static SliderSetting fightEnd;
    private static SliderSetting summarySeconds;

    private static int now;

    // Reach and combo
    private static int attackedId = -1;
    private static int attackedAt;
    private static double attackedFrom;
    private static double reach;
    private static int reachUntil;
    private static int combo;
    private static int comboAt;
    private static int comboUntil;
    /** Who the combo is on: a hit on someone else starts a new one. */
    private static int comboId = -1;

    // The fight that is going on, and the last finished one
    private static Fight fight;
    private static Fight finished;
    private static int summaryTicks;

    private static final class Fight {
        final int start = now;
        final Map<UUID, String> opponents = new LinkedHashMap<>();
        final Set<UUID> hurt = new HashSet<>();
        final Set<UUID> killed = new HashSet<>();
        int last = now;
        int hits;
        int taken;
        int bestCombo;
        int totems;
    }

    private FightHud() {}

    public static void register(AddonContext page) {
        page.description("Numbers about your own fights. A hit counts when the server confirms it.");

        page.section("Reach and Combo");
        page.hud("reach", "Reach", (canvas, preview) -> {
            String text = String.format(Locale.ROOT, "%.2f blocks", preview && now >= reachUntil ? 2.87 : reach);
            canvas.centeredText(text, canvas.width() / 2, 1, WHITE);
        })
                .size(66, 10)
                .defaultPosition(HudAnchor.CENTER, 0, 24)
                .defaultEnabled(false)
                .tooltip("How far away your last hit was")
                .visibleWhen(() -> now < reachUntil);
        reachSeconds = page.slider("reach_seconds", "Show Reach For", 1, 10, 3).format(v -> v + " s");
        page.hud("combo", "Combo",
                (canvas, preview) -> canvas.centeredText((preview && combo < 2 ? 5 : combo) + " combo",
                        canvas.width() / 2, 1, YELLOW))
                .size(56, 10)
                .defaultPosition(HudAnchor.CENTER, 0, 36)
                .defaultEnabled(false)
                .tooltip("Melee hits in a row on one opponent, without being hit back")
                .visibleWhen(() -> combo >= 2);
        comboExtra = page.slider("combo_extra", "Time for the Next Hit", 2, 30, 7)
                .format(v -> String.format(Locale.ROOT, "%.1f s", v / 10.0))
                .tooltip(
                        "A combo ends this long after your weapon is ready again. Being hit, hitting someone else or a kill also ends it");

        page.section("Fight Summary");
        page.hud("fight_summary", "Fight Summary", FightHud::renderSummary)
                .size(154, 62)
                .defaultPosition(HudAnchor.TOP_CENTER, 0, 70)
                .defaultEnabled(false)
                .tooltip("Your fight with a player: how long it was, hits, best combo and totems you used")
                .visibleWhen(() -> finished != null);
        showWhen = page.choice("summary_when", "Show", KILL, KILL, EVERY)
                .tooltip("After Every Fight also shows it when you die, or when the fight stops without a kill");
        fightEnd = page.slider("fight_end_seconds", "Fight Ends After", 3, 30, 8).format(v -> v + " s")
                .tooltip("After Every Fight: the fight is over after this time without a hit from either side")
                .enabledWhen(() -> EVERY.equals(showWhen.get()));
        summarySeconds = page.slider("summary_seconds", "Show Summary For", 3, 30, 8).format(v -> v + " s");

        PvpTweaksApi.onTick(FightHud::tick);
        AttackEntityCallback.EVENT.register((player, level, hand, target, hit) -> {
            if (level.isClientSide() && player == Minecraft.getInstance().player) {
                attackedId = target.getId();
                attackedAt = now;
                attackedFrom = distance(player, target);
            }
            return InteractionResult.PASS;
        });
    }

    /** From the eyes to the nearest point of the hitbox, which is how the game measures reach. */
    private static double distance(Entity from, Entity to) {
        Vec3 eye = from.getEyePosition();
        AABB box = to.getBoundingBox();
        double x = eye.x - Math.max(box.minX, Math.min(eye.x, box.maxX));
        double y = eye.y - Math.max(box.minY, Math.min(eye.y, box.maxY));
        double z = eye.z - Math.max(box.minZ, Math.min(eye.z, box.maxZ));
        return Math.sqrt(x * x + y * y + z * z);
    }

    // From the server
    /** Called on the client thread for every damage the server reports. */
    public static void onDamage(ClientboundDamageEventPacket packet, Entity victim, Entity cause) {
        Player self = Minecraft.getInstance().player;
        if (self == null || victim == null) return;
        boolean recent = packet.entityId() == attackedId && now - attackedAt <= 40;
        // Old servers behind a proxy do not say who caused the damage, or what kind it was.
        // Every other damage without a cause is fire, a fall, poison and the like, and not a hit.
        boolean unknown = packet.sourceCauseId() < 0 && packet.sourceType().is(DamageTypes.GENERIC);
        boolean mine = cause == self && !packet.sourceType().is(DamageTypes.THORNS) || unknown && recent;

        if (victim == self) {
            if (unknown) combo = 0;
            if (!(cause instanceof LivingEntity) || cause == self) return;
            combo = 0;
            if (cause instanceof Player) {
                join(cause);
                fight.taken++;
            }
        } else if (mine && victim instanceof LivingEntity) {
            if (packet.sourceDirectId() == self.getId() || packet.sourceDirectId() < 0) {
                reach = recent ? attackedFrom : distance(self, victim);
                reachUntil = now + reachSeconds.getInt() * 20;
            }
            if (inCombo(packet, self, recent)) {
                combo = combo > 0 && comboId == packet.entityId() ? combo + 1 : 1;
                comboId = packet.entityId();
                comboAt = now;
                comboUntil = comboEnd(self);
            }
            if (victim instanceof Player) {
                join(victim);
                fight.hits++;
                fight.hurt.add(victim.getUUID());
                if (comboId == packet.entityId())
                    fight.bestCombo = Math.max(fight.bestCombo, Math.min(combo, fight.hits));
            }
        }
    }

    /**
     * A sword is ready again after 0.6 seconds and a mace after 1.7, and nobody can be hurt twice within half a second.
     */
    private static int comboEnd(Player self) {
        return comboAt + Math.max(10, (int) Math.ceil(self.getCurrentItemAttackStrengthDelay()))
                + comboExtra.getInt() * 2;
    }

    /**
     * A combo is made of melee hits on one opponent who does not get to hit back. Crystals, arrows and
     * other things that hurt from afar are not part of it, and neither are others caught in a sweep.
     */
    private static boolean inCombo(ClientboundDamageEventPacket packet, Player self, boolean attacked) {
        if (packet.sourceDirectId() >= 0 && packet.sourceDirectId() != self.getId()) return false;
        return attacked || now - attackedAt > 40 || attackedId < 0;
    }

    public static void onEntityEvent(Entity entity, byte event) {
        if (event == DEATH && entity.getId() == comboId) comboId = -1; // the count stays on the screen until its time is over
        if (fight == null) return;
        if (event == TOTEM && entity == Minecraft.getInstance().player) fight.totems++;
        if (event == DEATH && fight.opponents.containsKey(entity.getUUID())) onDeath(entity.getUUID());
    }

    /** An opponent died. An anchor does not say who used it, so a lone opponent counts even without a hit from you. */
    private static void onDeath(UUID opponent) {
        fight.killed.add(opponent);
        boolean mine = fight.hurt.contains(opponent) || fight.opponents.size() == 1;
        if (KILL.equals(showWhen.get()) ? mine : fight.killed.containsAll(fight.opponents.keySet())) {
            fight.last = now;
            finish(true);
        }
    }

    // Every tick
    private static void tick() {
        now++;
        Player self = Minecraft.getInstance().player;
        if (self == null) {
            attackedId = comboId = -1;
            reachUntil = combo = 0;
            fight = finished = null;
            return;
        }
        boolean dead = self.isDeadOrDying();
        // a slower weapon in the hand gives more time, going back to a faster one does not take it away
        if (combo > 0) comboUntil = Math.max(comboUntil, comboEnd(self));
        if (dead || now >= comboUntil) combo = 0;
        if (fight != null) {
            boolean every = EVERY.equals(showWhen.get());
            if (dead || now - fight.last >= (every ? fightEnd.getInt() * 20 : FORGET_TICKS))
                finish(every && fight.hits + fight.taken >= MIN_HITS);
        }
        if (finished != null && !dead && --summaryTicks <= 0) finished = null;
    }

    private static void join(Entity opponent) {
        if (fight == null) fight = new Fight();
        fight.last = now;
        fight.opponents.put(opponent.getUUID(), opponent.getScoreboardName());
    }

    private static void finish(boolean show) {
        if (show) {
            finished = fight;
            summaryTicks = summarySeconds.getInt() * 20;
        }
        fight = null;
    }

    // Drawing
    private static void renderSummary(HudCanvas canvas, boolean preview) {
        Fight shown = finished;
        if (shown == null && !preview) return;
        int w = canvas.width();
        canvas.fill(0, 0, w, canvas.height(), 0xA0101014);
        canvas.outline(0, 0, w, canvas.height(), canvas.accentColor());

        String who = shown == null ? "Opponent"
                : shown.opponents.size() == 1 ? shown.opponents.values().iterator().next()
                        : shown.opponents.size() + " players";
        String title = "Fight vs " + who;
        while (canvas.textWidth(title) > w - 10) title = title.substring(0, title.length() - 1);
        canvas.centeredText(title, w / 2, 5, canvas.accentColor());

        int seconds = shown == null ? 34 : (shown.last - shown.start + 19) / 20;
        row(canvas, 18, "Time", String.format(Locale.ROOT, "%d:%02d", seconds / 60, seconds % 60));
        row(canvas, 28, "Hits given / taken", shown == null ? "14 / 9" : shown.hits + " / " + shown.taken);
        row(canvas, 38, "Best combo", shown == null ? "6" : String.valueOf(shown.bestCombo));
        row(canvas, 48, "Totems used", shown == null ? "2" : String.valueOf(shown.totems));
    }

    private static void row(HudCanvas canvas, int y, String label, String value) {
        canvas.text(label, 6, y, GRAY);
        canvas.text(value, canvas.width() - 6 - canvas.textWidth(value), y, WHITE);
    }
}
