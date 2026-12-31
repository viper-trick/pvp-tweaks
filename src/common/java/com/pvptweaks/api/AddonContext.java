package com.pvptweaks.api;

import java.util.function.Consumer;

/**
 * What an addon registers itself with. Rows appear on the addon's settings page in the order
 * they are registered.
 *
 * <p>Keys identify a setting in the saved config, so keep them stable between versions of your
 * addon. They may use {@code a-z}, {@code 0-9}, {@code _}, {@code -} and {@code .}, and must be
 * unique within the addon.
 */
public interface AddonContext {

    /** The mod id of the addon, from its {@code fabric.mod.json}. */
    String modId();

    /** Name shown in the Addons tab. Defaults to the mod name from {@code fabric.mod.json}. */
    AddonContext name(String displayName);

    /** One or two short sentences shown at the top of the addon's page. Defaults to the mod description. */
    AddonContext description(String text);

    /**
     * Whether the addon starts turned on. Default {@code true}. Use {@code false} when players should
     * turn it on themselves, for example because not every server allows it. Since API version 2.
     */
    AddonContext defaultEnabled(boolean enabled);

    /**
     * Whether the player has this addon turned on. PvP Tweaks adds the ON/OFF switch by itself and,
     * while it is off, hides the addon's HUD elements, pauses its {@link PvpTweaksApi#onTick} and
     * {@link PvpTweaksApi#onProfileLoaded} listeners, and makes its settings return their values for
     * vanilla ({@code false} for a toggle). Check this in anything PvP Tweaks does not run for you:
     * mixins, Fabric events, key bindings. Cheap enough for every frame. Since API version 2.
     */
    boolean isEnabled();

    /** Turns the whole addon on or off, like its switch, and saves the config. Since API version 2. */
    void setEnabled(boolean enabled);

    /**
     * Called with the new state after the addon was turned on or off, by the switch, a profile, an
     * import or a reset. Not called at startup. When it turns off, undo what is still in effect and
     * forget what you were tracking. Since API version 2.
     */
    AddonContext onEnabledChange(Consumer<Boolean> listener);

    /** A heading that groups the rows registered after it. */
    AddonContext section(String title);

    /** An ON/OFF button. */
    Setting<Boolean> toggle(String key, String label, boolean defaultValue);

    /** A whole-number slider from {@code min} to {@code max}. */
    SliderSetting slider(String key, String label, int min, int max, int defaultValue);

    /** A button that steps through {@code options}. {@code defaultValue} must be one of them. */
    ChoiceSetting choice(String key, String label, String defaultValue, String... options);

    /** A color, picked with the PvP Tweaks color picker. Colors are {@code 0xAARRGGBB}. */
    Setting<Integer> color(String key, String label, int defaultArgb);

    /** A button that runs {@code action} when clicked (for example "Clear stats"). */
    AddonContext button(String label, Runnable action);

    /** Same as {@link #button(String, Runnable)}, with a tooltip. */
    AddonContext button(String label, String tooltip, Runnable action);

    /**
     * A button that opens a screen of your own. PvP Tweaks passes the current screen as
     * {@code parent}; return to it when your screen closes.
     */
    AddonContext screen(String label, ScreenFactory factory);

    /**
     * An element drawn on the in-game HUD. PvP Tweaks adds an ON/OFF button and a "Move / Resize"
     * button for it, and saves its position and size.
     */
    HudElement hud(String key, String label, HudRenderer renderer);
}
