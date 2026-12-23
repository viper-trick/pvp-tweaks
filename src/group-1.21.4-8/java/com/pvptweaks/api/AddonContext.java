package com.pvptweaks.api;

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
