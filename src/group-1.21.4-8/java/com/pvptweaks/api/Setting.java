package com.pvptweaks.api;

import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

/**
 * A saved value of an addon. Reading it is cheap, so call {@link #get()} wherever you need the
 * value (for example every frame) instead of copying it into a field: the player can change it at
 * any time, also by loading a profile or importing settings.
 */
public interface Setting<T> {

    String key();

    String label();

    /** The current value. */
    T get();

    /** Changes the value and saves the config. */
    void set(T value);

    T defaultValue();

    /** Goes back to the default value and saves the config. */
    void reset();

    /** Text shown when the mouse is over the setting. */
    Setting<T> tooltip(String text);

    /**
     * The value used by "Reset to Vanilla" in the PvP Tweaks menu, which turns everything into
     * plain Minecraft. By default that button puts the setting back to its default value.
     */
    Setting<T> vanillaValue(T value);

    /** Greys the setting out while {@code condition} is false (for example while its feature is off). */
    Setting<T> enabledWhen(BooleanSupplier condition);

    /**
     * Called on the client thread after the value changes, whatever changed it: the settings
     * page, {@link #set}, a loaded profile, an import or a reset. Not called at startup.
     */
    Setting<T> onChange(Consumer<T> listener);
}
