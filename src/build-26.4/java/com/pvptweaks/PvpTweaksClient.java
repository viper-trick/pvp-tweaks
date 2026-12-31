package com.pvptweaks;

import com.mojang.blaze3d.platform.InputConstants;
import com.pvptweaks.addon.AddonHud;
import com.pvptweaks.addon.AddonManager;
import com.pvptweaks.config.PvpTweaksConfig;
import com.pvptweaks.gui.CpsHudRenderer;
import com.pvptweaks.gui.DurabilityHudRenderer;
import com.pvptweaks.gui.HudDoubleClick;
import com.pvptweaks.gui.LungeHudRenderer;
import com.pvptweaks.gui.PvpTweaksHubScreen;
import com.pvptweaks.gui.SliderPreview;
import com.pvptweaks.mixin.OptionInstanceAccessor;
import com.pvptweaks.zoom.ZoomManager;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;

@Environment(EnvType.CLIENT)
public class PvpTweaksClient implements ClientModInitializer {

    private static double savedGamma = -1.0;

    public static KeyMapping openMenuKeyBinding;
    public static KeyMapping zoomKeyBinding;

    @Override
    public void onInitializeClient() {
        PvpTweaksMod.LOGGER.info("[PVP Tweaks] Client initialised.");

        openMenuKeyBinding = KeyMappingHelper.registerKeyMapping(new KeyMapping(
                "key.pvptweaks.open_menu",
                InputConstants.Type.KEYBOARD,
                InputConstants.UNKNOWN.getValue(),
                KeyMapping.Category.MISC));

        zoomKeyBinding = KeyMappingHelper.registerKeyMapping(new KeyMapping(
                "key.pvptweaks.zoom",
                InputConstants.Type.KEYBOARD,
                InputConstants.KEY_C,
                KeyMapping.Category.MISC));

        HudElementRegistry.addLast(
                Identifier.fromNamespaceAndPath("pvptweaks", "durability_hud"),
                graphics -> DurabilityHudRenderer.extractRenderState(graphics, graphics.deltaTracker()));
        HudElementRegistry.addLast(
                Identifier.fromNamespaceAndPath("pvptweaks", "cps_hud"),
                graphics -> CpsHudRenderer.extractRenderState(graphics, graphics.deltaTracker()));

        HudElementRegistry.addLast(
                Identifier.fromNamespaceAndPath("pvptweaks", "lunge_counter"),
                graphics -> LungeHudRenderer.extractRenderState(graphics, graphics.deltaTracker()));

        // options.txt must not keep the boosted gamma, the game would reject it on next start
        ClientLifecycleEvents.CLIENT_STOPPING.register(client -> {
            if (savedGamma >= 0.0) {
                client.options.gamma().set(savedGamma);
                savedGamma = -1.0;
                client.options.save();
            }
        });

        // Addons: see com.pvptweaks.api
        AddonManager.init();
        AddonHud.register();
        HudDoubleClick.register();

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (client.level == null) return;
            openMenu(client);
            ZoomManager.updateToggleState();
            updateBrightness(client);
        });
    }

    private static void openMenu(Minecraft client) {
        while (openMenuKeyBinding.consumeClick()) {
            if (client.gui.screen() == null) client.setScreenAndShow(new PvpTweaksHubScreen(null));
        }
    }

    /** Fullbright: a gamma that the game's own slider does not allow, or the player's own when it is off. */
    private static void updateBrightness(Minecraft client) {
        PvpTweaksConfig cfg = PvpTweaksConfig.get();
        boolean gammaUtilsMode = "gammautils".equals(cfg.fullbrightManagementMode)
                && FabricLoader.getInstance().isModLoaded("gammautils");
        var gammaOpt = client.options.gamma();
        if (!gammaUtilsMode && (cfg.fullbright || SliderPreview.brightness())) {
            if (savedGamma < 0.0) savedGamma = gammaOpt.get();
            ((OptionInstanceAccessor) (Object) gammaOpt).pvptweaks$setRawValue((double) cfg.fullbrightGamma);
        } else if (savedGamma >= 0.0) {
            gammaOpt.set(savedGamma);
            savedGamma = -1.0;
        }
    }
}
