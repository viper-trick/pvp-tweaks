package com.pvptweaks;
import com.pvptweaks.config.PvpTweaksConfig;
import com.pvptweaks.gui.DurabilityHudRenderer;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.KeyMapping;
import net.minecraft.resources.Identifier;
import com.mojang.blaze3d.platform.InputConstants;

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
                KeyMapping.Category.MISC
        ));

        zoomKeyBinding = KeyMappingHelper.registerKeyMapping(new KeyMapping(
                "key.pvptweaks.zoom",
                InputConstants.Type.KEYBOARD,
                InputConstants.KEY_C,
                KeyMapping.Category.MISC
        ));

        HudElementRegistry.addLast(
            Identifier.fromNamespaceAndPath("pvptweaks", "durability_hud"),
            graphics -> DurabilityHudRenderer.extractRenderState(graphics, graphics.deltaTracker())
        );
        HudElementRegistry.addLast(
            Identifier.fromNamespaceAndPath("pvptweaks", "cps_hud"),
            graphics -> com.pvptweaks.gui.CpsHudRenderer.extractRenderState(graphics, graphics.deltaTracker())
        );

        HudElementRegistry.addLast(
            Identifier.fromNamespaceAndPath("pvptweaks", "lunge_counter"),
            graphics -> com.pvptweaks.gui.LungeHudRenderer.extractRenderState(graphics, graphics.deltaTracker())
        );

        // options.txt must not keep the boosted gamma, the game would reject it on next start
        net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents.CLIENT_STOPPING.register(client -> {
            if (savedGamma >= 0.0) {
                client.options.gamma().set(savedGamma);
                savedGamma = -1.0;
                client.options.save();
            }
        });

        // Addons: see com.pvptweaks.api
        com.pvptweaks.addon.AddonManager.init();
        com.pvptweaks.addon.AddonHud.register();
        com.pvptweaks.gui.HudDoubleClick.register();

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (client.level == null) return;
            
            while (openMenuKeyBinding.consumeClick()) {
                if (client.gui.screen() == null) {
                    if (PvpTweaksConfig.get().useLegacyMenu) {
                        if (!net.fabricmc.loader.api.FabricLoader.getInstance().isModLoaded("cloth-config")) {
                            client.setScreenAndShow(new com.pvptweaks.gui.ClothConfigRequiredScreen(null));
                        } else {
                            client.setScreenAndShow(com.pvptweaks.integration.ClothConfigScreenHelper.buildScreen(null));
                        }
                    } else {
                        client.setScreenAndShow(new com.pvptweaks.gui.PvpTweaksHubScreen(null));
                    }
                }
            }

            com.pvptweaks.zoom.ZoomManager.updateToggleState();

            PvpTweaksConfig cfg = PvpTweaksConfig.get();

            // ── Fullbright ────────────────────────────────────────────────────
            boolean gammaUtilsMode = "gammautils".equals(cfg.fullbrightManagementMode)
                && net.fabricmc.loader.api.FabricLoader.getInstance().isModLoaded("gammautils");
            var gammaOpt = client.options.gamma();
            if (!gammaUtilsMode) {
                if (cfg.fullbright || com.pvptweaks.gui.SliderPreview.brightness()) {
                    if (savedGamma < 0.0) savedGamma = gammaOpt.get();
                    ((com.pvptweaks.mixin.OptionInstanceAccessor) (Object) gammaOpt).pvptweaks$setRawValue((double) cfg.fullbrightGamma);
                } else if (savedGamma >= 0.0) {
                    gammaOpt.set(savedGamma);
                    savedGamma = -1.0;
                }
            } else if (savedGamma >= 0.0) {
                gammaOpt.set(savedGamma);
                savedGamma = -1.0;
            }
        });
    }
}
