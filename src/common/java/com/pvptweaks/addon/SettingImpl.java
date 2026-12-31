package com.pvptweaks.addon;

import com.pvptweaks.api.ChoiceSetting;
import com.pvptweaks.api.Setting;
import com.pvptweaks.api.SliderSetting;
import com.pvptweaks.config.PvpTweaksConfig;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.IntFunction;
import java.util.function.Supplier;
import net.minecraft.world.item.ItemStack;

/**
 * Base of every addon setting. Values live in {@link PvpTweaksConfig#addonSettings} as text, so
 * profiles, exports and resets carry them with no extra work. A value equal to the default is not
 * stored at all, so a changed default reaches everyone who never touched the setting.
 */
public abstract class SettingImpl<T> implements Setting<T> {
    final AddonEntry owner;
    final String key;
    final String label;
    final T defaultValue;
    T vanillaValue;
    String tooltip;
    BooleanSupplier enabledWhen;
    private final List<Consumer<T>> listeners = new ArrayList<>();
    private T lastSeen;

    SettingImpl(AddonEntry owner, String key, String label, T defaultValue) {
        this.owner = owner;
        this.key = key;
        this.label = label;
        this.defaultValue = Objects.requireNonNull(defaultValue, "default value");
    }

    /** Reads a stored value, or returns null when it can't be used. */
    abstract T parse(String raw);

    abstract String write(T value);

    /** Brings a value into range; {@code null} when it can't be stored. */
    T sanitize(T value) { return value; }

    @Override
    public String key() { return key; }

    @Override
    public String label() { return label; }

    @Override
    public T defaultValue() { return defaultValue; }

    public String tooltipText() { return tooltip; }

    public boolean isEnabled() {
        if (enabledWhen == null) return true;
        try {
            return enabledWhen.getAsBoolean();
        } catch (Throwable t) {
            return true;
        }
    }

    public boolean isDefault() { return stored().equals(defaultValue); }

    @Override
    public T get() { return owner.isEnabled() ? stored() : offValue(); }

    /** What the addon sees while it is turned off, so that nothing of it stays in effect. */
    T offValue() {
        return vanillaValue == null ? defaultValue : vanillaValue;
    }

    /** What the player chose, also while the addon is off. For the settings page. */
    public T stored() {
        String raw = AddonManager.raw(owner.modId, key);
        if (raw == null) return defaultValue;
        try {
            T value = parse(raw);
            T clean = value == null ? null : sanitize(value);
            return clean == null ? defaultValue : clean;
        } catch (RuntimeException e) {
            return defaultValue;
        }
    }

    @Override
    public void set(T value) {
        setWithoutSaving(value);
        PvpTweaksConfig.save();
    }

    /** Used by the settings page, which saves once when it closes. */
    public void setWithoutSaving(T value) {
        T clean = value == null ? null : sanitize(value);
        if (clean == null) throw new IllegalArgumentException(label + ": " + value + " is not a valid value");
        AddonManager.store(owner.modId, key, clean.equals(defaultValue) ? null : write(clean));
        checkChanged();
    }

    @Override
    public void reset() { set(defaultValue); }

    /** Writes the "Reset to Vanilla" value into the current config. */
    void applyVanilla() {
        T value = vanillaValue == null ? defaultValue : vanillaValue;
        AddonManager.store(owner.modId, key, value.equals(defaultValue) ? null : write(value));
    }

    void startWatching() { lastSeen = get(); }

    /** Tells the listeners when the value is not what they last saw. */
    void checkChanged() {
        T now = get();
        if (now.equals(lastSeen)) return;
        lastSeen = now;
        for (Consumer<T> listener : listeners) {
            try {
                listener.accept(now);
            } catch (Throwable t) {
                AddonManager.LOGGER.error("[PVP Tweaks] {} setting '{}' change listener failed", owner.modId, key, t);
            }
        }
    }

    @Override
    public Setting<T> tooltip(String text) {
        this.tooltip = text;
        return this;
    }

    @Override
    public Setting<T> vanillaValue(T value) {
        T clean = value == null ? null : sanitize(value);
        if (clean == null) throw new IllegalArgumentException(label + ": " + value + " is not a valid value");
        this.vanillaValue = clean;
        return this;
    }

    @Override
    public Setting<T> enabledWhen(BooleanSupplier condition) {
        this.enabledWhen = condition;
        return this;
    }

    @Override
    public Setting<T> onChange(Consumer<T> listener) {
        listeners.add(Objects.requireNonNull(listener));
        return this;
    }

    public static final class Toggle extends SettingImpl<Boolean> {
        Toggle(AddonEntry owner, String key, String label, boolean def) { super(owner, key, label, def); }

        @Override
        Boolean parse(String raw) {
            return raw.equals("true") ? Boolean.TRUE : raw.equals("false") ? Boolean.FALSE : null;
        }

        @Override
        String write(Boolean value) { return value.toString(); }

        @Override
        Boolean offValue() { return vanillaValue != null && vanillaValue; }
    }

    public static final class Color extends SettingImpl<Integer> {
        Supplier<ItemStack> icon;

        Color(AddonEntry owner, String key, String label, int def) { super(owner, key, label, def); }

        @Override
        Integer parse(String raw) { return (int) Long.parseLong(raw, 16); }

        @Override
        String write(Integer value) { return String.format("%08X", value); }

        /** An item drawn next to the color, to show what it looks like. */
        public void icon(Supplier<ItemStack> icon) {
            this.icon = icon;
        }
    }

    public static final class Slider extends SettingImpl<Integer> implements SliderSetting {
        final int min;
        final int max;
        IntFunction<String> formatter = String::valueOf;

        Slider(AddonEntry owner, String key, String label, int min, int max, int def) {
            super(owner, key, label, def);
            if (min >= max) throw new IllegalArgumentException(label + ": min must be below max");
            if (def < min || def > max)
                throw new IllegalArgumentException(label + ": default " + def + " is outside " + min + ".." + max);
            this.min = min;
            this.max = max;
        }

        @Override
        Integer parse(String raw) { return Integer.parseInt(raw); }

        @Override
        String write(Integer value) { return value.toString(); }

        @Override
        Integer sanitize(Integer value) { return Math.max(min, Math.min(max, value)); }

        @Override
        public int min() { return min; }

        @Override
        public int max() { return max; }

        @Override
        public int getInt() { return get(); }

        public String formatted(int value) {
            try {
                return formatter.apply(value);
            } catch (Throwable t) {
                return String.valueOf(value);
            }
        }

        @Override
        public SliderSetting format(IntFunction<String> f) {
            this.formatter = Objects.requireNonNull(f);
            return this;
        }

        @Override
        public SliderSetting tooltip(String text) {
            super.tooltip(text);
            return this;
        }

        @Override
        public SliderSetting vanillaValue(Integer value) {
            super.vanillaValue(value);
            return this;
        }

        @Override
        public SliderSetting enabledWhen(BooleanSupplier c) {
            super.enabledWhen(c);
            return this;
        }

        @Override
        public SliderSetting onChange(Consumer<Integer> l) {
            super.onChange(l);
            return this;
        }
    }

    public static final class Choice extends SettingImpl<String> implements ChoiceSetting {
        final List<String> options;

        Choice(AddonEntry owner, String key, String label, String def, List<String> options) {
            super(owner, key, label, def);
            if (options.isEmpty()) throw new IllegalArgumentException(label + ": no options");
            if (!options.contains(def))
                throw new IllegalArgumentException(label + ": default '" + def + "' is not one of " + options);
            this.options = List.copyOf(options);
        }

        @Override
        String parse(String raw) { return raw; }

        @Override
        String write(String value) { return value; }

        @Override
        String sanitize(String value) { return options.contains(value) ? value : null; }

        @Override
        public List<String> options() { return options; }

        @Override
        public int index() { return options.indexOf(get()); }

        /** The option after the current one, wrapping around. */
        public String next() {
            return options.get((options.indexOf(stored()) + 1) % options.size());
        }

        @Override
        public ChoiceSetting tooltip(String text) {
            super.tooltip(text);
            return this;
        }

        @Override
        public ChoiceSetting vanillaValue(String value) {
            super.vanillaValue(value);
            return this;
        }

        @Override
        public ChoiceSetting enabledWhen(BooleanSupplier c) {
            super.enabledWhen(c);
            return this;
        }

        @Override
        public ChoiceSetting onChange(Consumer<String> l) {
            super.onChange(l);
            return this;
        }
    }
}
