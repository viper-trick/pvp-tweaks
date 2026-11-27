package com.pvptweaks.lunge;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.food.FoodData;

/**
 * The server only sends saturation when health or hunger changes (or saturation hits 0),
 * so the client's own value goes stale while you lunge. We keep our own copy:
 * take every real update, and subtract each lunge ourselves in between.
 * The game's FoodData is never modified.
 */
public final class FoodTracker {
    private static LocalPlayer owner;
    private static int seenLevel;
    private static float seenSaturation;
    private static LungeMath.Food estimate;

    private FoodTracker() {}

    /** Real values just arrived from the server. */
    public static void serverUpdate(LocalPlayer player) {
        reset(player);
    }

    /** Current estimate. Also picks up client-side changes such as eating. */
    public static LungeMath.Food get(LocalPlayer player) {
        FoodData data = player.getFoodData();
        if (player != owner || data.getFoodLevel() != seenLevel || data.getSaturationLevel() != seenSaturation) {
            reset(player);
        }
        return estimate;
    }

    public static void lunged(LocalPlayer player, int lungeLevel) {
        estimate = get(player).afterLunge(lungeLevel);
    }

    private static void reset(LocalPlayer player) {
        FoodData data = player.getFoodData();
        owner = player;
        seenLevel = data.getFoodLevel();
        seenSaturation = data.getSaturationLevel();
        estimate = new LungeMath.Food(seenLevel, seenSaturation);
    }
}
