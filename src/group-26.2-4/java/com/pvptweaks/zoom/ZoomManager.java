package com.pvptweaks.zoom;

import com.pvptweaks.PvpTweaksClient;
import com.pvptweaks.config.PvpTweaksConfig;
import net.minecraft.client.Minecraft;
import com.mojang.blaze3d.platform.InputConstants;

public class ZoomManager {
    public static float currentZoomProgress = 1.0f;
    private static boolean isZoomToggled = false;
    private static long lastUpdate = System.nanoTime();

    public static boolean isZooming() {
        PvpTweaksConfig cfg = PvpTweaksConfig.get();
        if (!cfg.zoomEnabled) return false;
        if ("zoomify".equals(cfg.zoomManagementMode) && net.fabricmc.loader.api.FabricLoader.getInstance().isModLoaded("zoomify")) {
            return false;
        }
        
        Minecraft client = Minecraft.getInstance();
        if (client.gui.screen() != null) return false;

        if (cfg.zoomToggle) {
            return isZoomToggled;
        } else {
            return PvpTweaksClient.zoomKeyBinding.isDown();
        }
    }

    public static void updateToggleState() {
        // Presses are used up in both modes, or old ones would flip the zoom after switching to toggle
        while (PvpTweaksClient.zoomKeyBinding.consumeClick()) isZoomToggled = !isZoomToggled;
        if (!PvpTweaksConfig.get().zoomToggle) isZoomToggled = false;
    }

    public static float getSmoothZoom() {
        float target = isZooming() ? (float) PvpTweaksConfig.get().zoomLevel : 1.0f;

        // Ease towards the target by elapsed time, so the speed doesn't depend on frame rate
        long now = System.nanoTime();
        float seconds = Math.min((now - lastUpdate) / 1_000_000_000f, 0.25f);
        lastUpdate = now;
        currentZoomProgress += (target - currentZoomProgress) * (1.0f - (float) Math.exp(-14.0f * seconds));
        if (Math.abs(currentZoomProgress - target) < 0.01f) {
            currentZoomProgress = target;
        }
        return currentZoomProgress;
    }

    public static void onMouseScroll(double amount) {
        PvpTweaksConfig cfg = PvpTweaksConfig.get();
        // Increase/decrease zoomLevel
        double step = cfg.zoomLevel < 5.0 ? 0.5 : 1.0;
        cfg.zoomLevel = Math.max(1.5, Math.min(40.0, cfg.zoomLevel + amount * step));
    }
}
