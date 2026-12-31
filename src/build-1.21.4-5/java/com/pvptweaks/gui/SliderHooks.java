package com.pvptweaks.gui;

import com.pvptweaks.config.PvpTweaksConfig;
import com.pvptweaks.mixin.GameRendererAccessor;
import net.minecraft.client.Minecraft;
import net.minecraft.world.item.ItemStack;

/** The parts of {@link SliderPreview} that differ between Minecraft versions. */
final class SliderHooks {
    private SliderHooks() {}

    static void showTotem(Minecraft mc, ItemStack totem) { mc.gameRenderer.displayItemActivation(totem); }

    static void tickTotem(Minecraft mc) {
        GameRendererAccessor renderer = (GameRendererAccessor) mc.gameRenderer;
        if (renderer.pvptweaks$getTotemTicks() > 1)
            renderer.pvptweaks$setTotemTicks(renderer.pvptweaks$getTotemTicks() - 1);
    }

    static void hideTotem(Minecraft mc) { ((GameRendererAccessor) mc.gameRenderer).pvptweaks$setTotemTicks(0); }

    /** The light only updates while the game is not paused. */
    static void tickLight(Minecraft mc) {
        mc.gameRenderer.lightTexture().tick();
    }

    /** The model of the sample fire. Each height is a model of its own here, so none of them is scaled. */
    static String fireModel() {
        return PvpTweaksConfig.get().firePreset;
    }

    static float fireHeight() { return "none".equals(PvpTweaksConfig.get().firePreset) ? 0f : 1f; }
}
