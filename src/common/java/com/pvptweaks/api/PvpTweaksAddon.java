package com.pvptweaks.api;

/**
 * Entry point of a PvP Tweaks addon.
 *
 * <p>Declare the class in your {@code fabric.mod.json} under the {@code "pvptweaks"} entrypoint:
 * <pre>{@code
 * "entrypoints": {
 *   "pvptweaks": [ "com.example.myaddon.MyAddon" ]
 * },
 * "depends": { "pvptweaks": ">=1.9.8-" }
 * }</pre>
 *
 * <p>PvP Tweaks calls {@link #register} once, on the client, while the game starts. Everything
 * the addon registers there shows up on its own page in the PvP Tweaks menu (Addons tab), and is
 * saved with the player's settings, profiles and exports.
 */
@FunctionalInterface
public interface PvpTweaksAddon {

    /**
     * Register your settings, buttons and HUD elements.
     *
     * <p>An exception thrown here does not crash the game: the addon is listed as failed in the
     * Addons tab, with the error message, and the error is written to the log.
     */
    void register(AddonContext addon);
}
