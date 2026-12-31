package com.pvptweaks.addon;

import com.pvptweaks.api.HudAnchor;
import com.pvptweaks.api.HudElement;
import com.pvptweaks.api.HudRenderer;
import com.pvptweaks.config.PvpTweaksConfig;
import java.util.Locale;
import java.util.Objects;
import java.util.function.BooleanSupplier;
import java.util.function.IntSupplier;

/**
 * A HUD element of an addon. Its choices are stored next to the addon's settings:
 * {@code hud.<key>.on}, {@code .x} and {@code .y} (percent of the screen, only once the player
 * moved it) and {@code .scale}.
 */
public final class HudElementImpl implements HudElement {
    public static final int MIN_SCALE = 25;
    public static final int MAX_SCALE = 400;

    final AddonEntry owner;
    final String key;
    final String label;
    final HudRenderer renderer;
    private IntSupplier width = () -> 40;
    private IntSupplier height = () -> 10;
    private HudAnchor anchor = HudAnchor.TOP_LEFT;
    private int offsetX = 4;
    private int offsetY = 4;
    private int defaultScale = 100;
    private boolean defaultEnabled = true;
    private BooleanSupplier visibleWhen;
    String tooltip;
    /** Set after the renderer threw, so a broken addon doesn't spam the log every frame. */
    public boolean failed;

    /** On-screen rectangle, already scaled. */
    public record Box(int x, int y, int width, int height) {
        public boolean contains(double px, double py) {
            return px >= x && px <= x + width && py >= y && py <= y + height;
        }
    }

    HudElementImpl(AddonEntry owner, String key, String label, HudRenderer renderer) {
        this.owner = owner;
        this.key = key;
        this.label = label;
        this.renderer = Objects.requireNonNull(renderer, "renderer");
    }

    public AddonEntry owner() { return owner; }
    public HudRenderer renderer() { return renderer; }
    public String tooltipText() { return tooltip; }
    @Override public String key() { return key; }
    @Override public String label() { return label; }

    private String id(String part) {
        return "hud." + key + "." + part;
    }

    @Override
    public HudElement size(int w, int h) {
        return size(() -> w, () -> h);
    }

    @Override
    public HudElement size(IntSupplier w, IntSupplier h) {
        this.width = Objects.requireNonNull(w);
        this.height = Objects.requireNonNull(h);
        return this;
    }

    @Override
    public HudElement defaultPosition(HudAnchor anchor, int offsetX, int offsetY) {
        this.anchor = Objects.requireNonNull(anchor);
        this.offsetX = offsetX;
        this.offsetY = offsetY;
        return this;
    }

    @Override
    public HudElement defaultScale(int percent) {
        this.defaultScale = clampScale(percent);
        return this;
    }

    @Override
    public HudElement defaultEnabled(boolean enabled) {
        this.defaultEnabled = enabled;
        return this;
    }

    @Override
    public HudElement tooltip(String text) {
        this.tooltip = text;
        return this;
    }

    @Override
    public HudElement visibleWhen(BooleanSupplier condition) {
        this.visibleWhen = condition;
        return this;
    }

    /** False while the addon's condition says to hide it. Errors in the condition count as visible. */
    public boolean visibleNow() {
        if (visibleWhen == null) return true;
        try {
            return visibleWhen.getAsBoolean();
        } catch (Throwable t) {
            return true;
        }
    }

    @Override
    public boolean isEnabled() {
        return owner.isEnabled() && isSwitchedOn();
    }

    /** Its own switch, also while the whole addon is off. For the settings page. */
    public boolean isSwitchedOn() {
        String raw = AddonManager.raw(owner.modId, id("on"));
        return raw == null ? defaultEnabled : raw.equals("true");
    }

    @Override
    public void setEnabled(boolean enabled) {
        setEnabledWithoutSaving(enabled);
        PvpTweaksConfig.save();
    }

    public void setEnabledWithoutSaving(boolean enabled) {
        AddonManager.store(owner.modId, id("on"), enabled == defaultEnabled ? null : Boolean.toString(enabled));
    }

    public int scalePercent() {
        String raw = AddonManager.raw(owner.modId, id("scale"));
        if (raw == null) return defaultScale;
        try {
            return clampScale(Integer.parseInt(raw));
        } catch (NumberFormatException e) {
            return defaultScale;
        }
    }

    public void setScalePercent(int percent) {
        int clean = clampScale(percent);
        AddonManager.store(owner.modId, id("scale"), clean == defaultScale ? null : Integer.toString(clean));
    }

    private static int clampScale(int percent) {
        return Math.max(MIN_SCALE, Math.min(MAX_SCALE, percent));
    }

    public int baseWidth() {
        return Math.max(1, safe(width, 40));
    }

    public int baseHeight() {
        return Math.max(1, safe(height, 10));
    }

    private static int safe(IntSupplier supplier, int fallback) {
        try {
            return supplier.getAsInt();
        } catch (Throwable t) {
            return fallback;
        }
    }

    public boolean hasCustomPosition() {
        return AddonManager.raw(owner.modId, id("x")) != null;
    }

    public Box box(int screenWidth, int screenHeight) {
        float scale = scalePercent() / 100f;
        int w = Math.round(baseWidth() * scale);
        int h = Math.round(baseHeight() * scale);
        int x;
        int y;
        Float px = percent(id("x"));
        Float py = percent(id("y"));
        if (px != null && py != null) {
            x = Math.round(screenWidth * px / 100f);
            y = Math.round(screenHeight * py / 100f);
        } else {
            x = anchor.x(screenWidth, w) + offsetX;
            y = anchor.y(screenHeight, h) + offsetY;
        }
        x = Math.max(0, Math.min(x, screenWidth - w));
        y = Math.max(0, Math.min(y, screenHeight - h));
        return new Box(x, y, w, h);
    }

    private Float percent(String id) {
        String raw = AddonManager.raw(owner.modId, id);
        if (raw == null) return null;
        try {
            return Float.parseFloat(raw);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    /** Places the element's top-left corner at this pixel. */
    public void moveTo(int x, int y, int screenWidth, int screenHeight) {
        AddonManager.store(owner.modId, id("x"), String.format(Locale.ROOT, "%.3f", Math.max(0, x) * 100f / screenWidth));
        AddonManager.store(owner.modId, id("y"), String.format(Locale.ROOT, "%.3f", Math.max(0, y) * 100f / screenHeight));
    }

    public boolean isDefaultPlacement() {
        return !hasCustomPosition() && scalePercent() == defaultScale;
    }

    /** Back to the default spot and size (on/off is kept). */
    public void resetPlacement() {
        AddonManager.store(owner.modId, id("x"), null);
        AddonManager.store(owner.modId, id("y"), null);
        AddonManager.store(owner.modId, id("scale"), null);
    }

    void applyVanilla() {
        AddonManager.store(owner.modId, id("on"), defaultEnabled ? "false" : null);
    }
}
