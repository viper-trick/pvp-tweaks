package com.pvptweaks.gui;

import com.pvptweaks.config.PvpTweaksConfig;
import com.pvptweaks.mixin.GameRendererAccessor;
import net.minecraft.client.Minecraft;
import net.minecraft.world.item.ItemStack;

/** The parts of {@link SliderPreview} that differ between Minecraft versions. */
final class SliderHooks {
    private SliderHooks() {}

    static void showTotem(Minecraft mc, ItemStack totem) { mc.player.displayItemActivation(totem); }

    static void tickTotem(Minecraft mc) { mc.player.itemActivation().tick(); }

    static void hideTotem(Minecraft mc) { if (mc.player != null) mc.player.resetItemActivation(); }

    /** The light only updates while the game is not paused. */
    static void tickLight(Minecraft mc) {
        ((GameRendererAccessor) mc.gameRenderer).pvptweaks$getLightmapExtractor().tick();
    }

    /** The model of the sample fire, and how much of its height is left. */
    static String fireModel() {
        return "vanilla";
    }

    static float fireHeight() { return PvpTweaksConfig.get().getFireEntityScale(); }
}
