package com.pvptweaks.fight;

import com.pvptweaks.addon.AddonHud;
import com.pvptweaks.api.AddonContext;
import com.pvptweaks.api.ChoiceSetting;
import com.pvptweaks.api.HudAnchor;
import com.pvptweaks.api.HudCanvas;
import com.pvptweaks.api.HudElement;
import com.pvptweaks.api.PvpTweaksApi;
import com.pvptweaks.api.Setting;
import com.pvptweaks.api.SliderSetting;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.core.Holder;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.player.Player;

/** The player's own effects on the HUD, with the time left as a number, as a bar that gets shorter, or both. */
public final class PotionHud {
    private static final String NUMBER = "Number";
    private static final String BAR = "Bar";
    private static final String BOTH = "Number and Bar";
    private static final String ROWS = "Rows";
    private static final String SIDE = "Side by Side";
    private static final int ICON = 18;
    private static final int BAR_WIDTH = 40;
    private static final int BAR_HEIGHT = 3;
    private static final String[] LEVELS = {"", "II", "III", "IV", "V", "VI", "VII", "VIII", "IX", "X"};

    /** One effect as it is drawn. {@code full} is what the bar counts as full; {@code left} below 0 means no time limit. */
    private record Row(Holder<MobEffect> effect, int amplifier, int left, int full, boolean ending) {
        boolean endless() { return left < 0; }
    }

    /** What the effect started with. The game only knows how much is left. */
    private static final class Seen {
        int amplifier;
        int full;
        int left;
        boolean warned;
    }

    private static HudElement hud;
    private static ChoiceSetting time;
    private static ChoiceSetting layout;
    private static Setting<Boolean> names;
    private static Setting<Boolean> harmful;
    private static Setting<Boolean> endless;
    private static Setting<Boolean> hideVanilla;
    private static Setting<Boolean> background;
    private static Setting<Boolean> warn;
    private static SliderSetting warnSeconds;
    private static Setting<Boolean> warnSound;
    private static Setting<Integer> textColor;
    private static Setting<Boolean> effectColors;
    private static Setting<Integer> barColor;
    private static Setting<Integer> endingColor;

    private static final Map<Holder<MobEffect>, Seen> SEEN = new HashMap<>();
    /** Updated every tick. */
    private static List<Row> rows = List.of();
    private static List<Row> sample = List.of();

    private PotionHud() {}

    public static void register(AddonContext page) {
        page.description("Your potion effects on the screen, and how long they last.");

        hud = page.hud("potions", "Potion HUD", PotionHud::render)
            .size(PotionHud::width, PotionHud::height)
            .defaultPosition(HudAnchor.CENTER_LEFT, 4, -50)
            .defaultEnabled(false)
            .tooltip("Shows your active effects and the time they have left")
            .visibleWhen(() -> !rows.isEmpty());
        time = page.choice("time", "Time Left", BOTH, NUMBER, BAR, BOTH)
            .tooltip("A number, a bar that gets shorter, or both");
        layout = page.choice("layout", "Layout", ROWS, ROWS, SIDE);
        names = page.toggle("names", "Effect Names", true)
            .tooltip("The name next to the icon. Side by Side has no room for names.").enabledWhen(() -> layout.is(ROWS));
        harmful = page.toggle("harmful", "Harmful Effects", true)
            .tooltip("Also show effects such as Poison and Weakness");
        endless = page.toggle("endless", "Effects Without a Time Limit", true);
        hideVanilla = page.toggle("hide_vanilla", "Hide Minecraft's Effect Icons", true)
            .tooltip("Hides the icons at the top right while the Potion HUD is on, so nothing shows twice");
        background = page.toggle("background", "Background", true);

        page.section("Ending Soon");
        warn = page.toggle("warn", "Warn Before It Ends", true)
            .tooltip("The time blinks when a good effect is about to end");
        warnSeconds = page.slider("warn_seconds", "Warn at Seconds Left", 1, 30, 10).enabledWhen(warn::get);
        warnSound = page.toggle("warn_sound", "Warning Sound", false).enabledWhen(warn::get);

        page.section("Colors");
        textColor = page.color("text_color", "Text", 0xFFFFFFFF);
        effectColors = page.toggle("effect_colors", "Bar in the Potion's Color", true);
        barColor = page.color("bar_color", "Bar", 0xFF55FF55).enabledWhen(() -> !effectColors.get());
        endingColor = page.color("ending_color", "Ending Soon", 0xFFFF4B4B).enabledWhen(warn::get);

        PvpTweaksApi.onTick(PotionHud::tick);
    }

    /** Whether Minecraft's own effect icons should not be drawn. */
    public static boolean hidesVanillaIcons() {
        return hud != null && hud.isEnabled() && hideVanilla.get();
    }

    private static void tick() {
        Player self = Minecraft.getInstance().player;
        if (self == null || !hud.isEnabled()) {
            rows = List.of();
            SEEN.clear();
            return;
        }
        List<Row> result = new ArrayList<>();
        boolean ring = false;
        SEEN.keySet().removeIf(effect -> !self.hasEffect(effect));
        for (MobEffectInstance active : self.getActiveEffects()) {
            Holder<MobEffect> effect = active.getEffect();
            int left = active.isInfiniteDuration() ? -1 : active.getDuration();
            Seen seen = SEEN.computeIfAbsent(effect, e -> new Seen());
            // Drank it again, or another one took over: the bar starts over
            if (seen.amplifier != active.getAmplifier() || Math.abs(left - seen.left) > 20 || left < 0) {
                seen.full = left;
                seen.warned = false;
            }
            seen.full = Math.max(seen.full, left);
            seen.amplifier = active.getAmplifier();
            seen.left = left;

            // Short effects, such as the regeneration of a golden apple, and beacons are always about to end
            int limit = warnSeconds.getInt() * 20;
            boolean ending = warn.get() && left >= 0 && left <= limit && seen.full > limit
                && !active.isAmbient() && effect.value().isBeneficial();
            boolean shown = active.showIcon() && (left >= 0 || endless.get())
                && (harmful.get() || effect.value().isBeneficial());
            if (!shown) continue;
            if (ending && !seen.warned) ring = true;
            seen.warned = ending;
            result.add(new Row(effect, active.getAmplifier(), left, seen.full, ending));
        }
        result.sort(Comparator.<Row>comparingInt(row -> row.endless() ? Integer.MAX_VALUE : row.left)
            .thenComparing(row -> row.effect.value().getDescriptionId()));
        rows = result;
        if (ring && warnSound.get()) self.playSound(SoundEvents.NOTE_BLOCK_PLING.value(), 1f, 0.8f);
    }

    // ── Drawing ───────────────────────────────────────────────────────────

    /** The real effects, or examples for the Move screen when there are none. */
    private static List<Row> shown() {
        if (!rows.isEmpty()) return rows;
        if (sample.isEmpty()) {
            List<Row> examples = new ArrayList<>();
            example(examples, "minecraft:strength", 1, 8, 90);
            example(examples, "minecraft:speed", 1, 64, 90);
            example(examples, "minecraft:fire_resistance", 0, 412, 480);
            sample = examples;
        }
        return sample;
    }

    private static void example(List<Row> list, String id, int amplifier, int left, int full) {
        Holder<MobEffect> effect = AddonHud.effect(id);
        if (effect != null) list.add(new Row(effect, amplifier, left * 20, full * 20, left < 10));
    }

    private static boolean number() {
        return !time.is(BAR);
    }

    private static boolean bar() {
        return !time.is(NUMBER);
    }

    private static boolean named() {
        return names.get() && layout.is(ROWS);
    }

    private static String level(Row row) {
        return row.amplifier >= 0 && row.amplifier < LEVELS.length ? LEVELS[row.amplifier] : String.valueOf(row.amplifier + 1);
    }

    private static String name(Row row) {
        String name = row.effect.value().getDisplayName().getString();
        String level = level(row);
        return level.isEmpty() ? name : name + " " + level;
    }

    private static String clock(Row row) {
        if (row.endless()) return "\u221e";
        int seconds = row.left / 20;
        int minutes = seconds / 60;
        return minutes < 60 ? String.format(Locale.ROOT, "%d:%02d", minutes, seconds % 60)
            : String.format(Locale.ROOT, "%d:%02d:%02d", minutes / 60, minutes % 60, seconds % 60);
    }

    /** Width of what is next to the icon, or under it when the effects are side by side. */
    private static int textWidth() {
        int width = bar() ? layout.is(SIDE) ? ICON : BAR_WIDTH : 0;
        for (Row row : shown()) {
            if (number()) width = Math.max(width, PvpTweaksApi.textWidth(clock(row)));
            if (named()) width = Math.max(width, PvpTweaksApi.textWidth(name(row)));
        }
        return width;
    }

    /** The name, the number and the bar, each on its own line. */
    private static int textHeight() {
        return (named() ? 10 : 0) + (number() ? 10 : 0) + (bar() ? BAR_HEIGHT + 1 : 0) - 1;
    }

    private static int stepX() {
        return Math.max(ICON, textWidth()) + 4;
    }

    private static int stepY() {
        return Math.max(ICON, textHeight()) + 4;
    }

    private static int width() {
        return layout.is(SIDE) ? shown().size() * stepX() + 2 : ICON + 4 + textWidth() + 6;
    }

    private static int height() {
        return layout.is(SIDE) ? ICON + 2 + textHeight() + 6 : shown().size() * stepY() + 2;
    }

    private static void render(HudCanvas canvas, boolean preview) {
        if (rows.isEmpty() && !preview) return;
        if (background.get()) canvas.fill(0, 0, canvas.width(), canvas.height(), 0x80101014);
        boolean side = layout.is(SIDE);
        int textWidth = textWidth();
        int index = 0;
        for (Row row : shown()) {
            if (side) {
                int x = 3 + index * stepX();
                int cell = stepX() - 4;
                icon(canvas, row, x + (cell - ICON) / 2, 3);
                details(canvas, row, x, 3 + ICON + 2, cell, true);
            } else {
                int y = 3 + index * stepY();
                int inner = stepY() - 4;
                icon(canvas, row, 3, y + (inner - ICON) / 2);
                details(canvas, row, 3 + ICON + 4, y + (inner - textHeight()) / 2, textWidth, false);
            }
            index++;
        }
    }

    /** Without the name, the level goes on the corner of the icon. */
    private static void icon(HudCanvas canvas, Row row, int x, int y) {
        AddonHud.drawEffect(canvas, row.effect, x, y);
        String level = level(row);
        if (!named() && !level.isEmpty()) canvas.text(level, x + ICON + 1 - canvas.textWidth(level), y + ICON - 9, 0xFFFFFFFF);
    }

    private static void details(HudCanvas canvas, Row row, int x, int y, int width, boolean centered) {
        boolean lit = row.ending && System.currentTimeMillis() / 400 % 2 == 0;
        int color = lit ? endingColor.get() : textColor.get();
        if (named()) {
            text(canvas, name(row), x, y, textColor.get());
            y += 10;
        }
        if (number()) {
            String clock = clock(row);
            text(canvas, clock, centered ? x + (width - canvas.textWidth(clock) + 1) / 2 : x, y, color);
            y += 10;
        }
        if (bar()) {
            float part = row.endless() || row.full <= 0 ? 1 : Math.min(1f, (float) row.left / row.full);
            int filled = row.left == 0 ? 0 : Math.max(1, Math.round(width * part));
            int fill = effectColors.get() ? bright(row.effect.value().getColor()) : barColor.get();
            canvas.fill(x, y, x + width, y + BAR_HEIGHT, 0xA0000000);
            if (lit) fill = endingColor.get();
            if (fill >>> 24 != 0) canvas.fill(x, y, x + filled, y + BAR_HEIGHT, fill);
        }
    }

    /** Some effects, such as Weakness, have a color too dark to see on the bar. */
    private static int bright(int color) {
        int r = color >> 16 & 0xFF;
        int g = color >> 8 & 0xFF;
        int b = color & 0xFF;
        int top = Math.max(1, Math.max(r, Math.max(g, b)));
        float up = Math.max(1f, 190f / top);
        return 0xFF000000 | Math.min(255, Math.round(r * up)) << 16 | Math.min(255, Math.round(g * up)) << 8 | Math.min(255, Math.round(b * up));
    }

    /** The canvas draws a color with no alpha opaque, but here it means that the player made it invisible. */
    private static void text(HudCanvas canvas, String text, int x, int y, int color) {
        if (color >>> 24 > 3) canvas.text(text, x, y, color);
    }
}
