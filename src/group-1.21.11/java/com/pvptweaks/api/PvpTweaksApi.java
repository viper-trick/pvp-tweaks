package com.pvptweaks.api;

import com.pvptweaks.addon.AddonManager;
import com.pvptweaks.config.PvpTweaksConfig;
import com.pvptweaks.gui.CpsTracker;
import com.pvptweaks.gui.UiStyle;
import com.pvptweaks.zoom.ZoomManager;
import java.util.function.Consumer;

/**
 * Information and events from PvP Tweaks that addons can use. Call these on the client thread.
 */
public final class PvpTweaksApi {

    /** Goes up by one whenever something is added to the API. Nothing is removed within a major version of the mod. */
    public static final int API_VERSION = 2;

    private PvpTweaksApi() {}

    /** Version of the installed PvP Tweaks, for example {@code "1.9.8-mc26.3"}. */
    public static String modVersion() {
        return AddonManager.modVersion();
    }

    /** Left clicks in the last second, as shown by the CPS HUD. */
    public static int leftCps() {
        return CpsTracker.getLeftCps();
    }

    /** Right clicks in the last second, as shown by the CPS HUD. */
    public static int rightCps() {
        return CpsTracker.getRightCps();
    }

    /** {@code true} while the PvP Tweaks zoom key is held (or toggled on). */
    public static boolean isZooming() {
        return ZoomManager.isZooming();
    }

    /** The UI style the player chose: {@code "modern"}, {@code "mc"} or {@code "colorful"}. */
    public static String uiStyle() {
        return UiStyle.current;
    }

    /** Accent color of the player's UI style, {@code 0xAARRGGBB}. */
    public static int accentColor() {
        return UiStyle.isModern() ? UiStyle.modernAccent() : UiStyle.accent();
    }

    /**
     * Width of {@code text} in pixels before scaling, for {@link HudElement#size(java.util.function.IntSupplier,
     * java.util.function.IntSupplier)}. Inside a renderer use {@link HudCanvas#textWidth}. Don't call it
     * from {@link PvpTweaksAddon#register}: the font is not loaded yet.
     */
    public static int textWidth(String text) {
        return AddonManager.textWidth(text);
    }

    /** {@code true} when an addon with this mod id registered with PvP Tweaks without errors. */
    public static boolean isAddonLoaded(String modId) {
        return AddonManager.isLoaded(modId);
    }

    /** {@code true} when that addon is loaded and the player has it turned on. Since API version 2. */
    public static boolean isAddonEnabled(String modId) {
        return AddonManager.isEnabled(modId);
    }

    /** Saves the PvP Tweaks config, including all addon settings. {@link Setting#set} already does this. */
    public static void save() {
        PvpTweaksConfig.save();
    }

    /** {@code true} while the player is in a world or on a server. */
    public static boolean isInWorld() {
        return AddonManager.inWorld();
    }

    /**
     * Called at the end of every client tick (20 times a second), in menus too. Lets an addon that
     * only uses this API keep its state without touching Minecraft or Fabric API classes.
     * Listeners added in {@link PvpTweaksAddon#register} pause while the addon is turned off.
     */
    public static void onTick(Runnable listener) {
        AddonManager.onTick(listener);
    }

    /** Called with the profile name after the player loads a PvP Tweaks profile, unless the addon that added it is off. */
    public static void onProfileLoaded(Consumer<String> listener) {
        AddonManager.onProfileLoaded(listener);
    }
}
