package com.pvptweaks;
import com.mojang.blaze3d.platform.InputConstants;
import com.pvptweaks.config.PvpTweaksConfig;
import com.pvptweaks.gui.DurabilityHudRenderer;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.KeyMapping;
import org.lwjgl.glfw.GLFW;

@Environment(EnvType.CLIENT)
public class PvpTweaksClient implements ClientModInitializer {

    private static String lastFirePreset = "";
    private static double savedGamma = -1.0;
    
    public static KeyMapping openMenuKeyBinding;
    public static KeyMapping zoomKeyBinding;

    @Override
    public void onInitializeClient() {
        PvpTweaksMod.LOGGER.info("[PVP Tweaks] Client initialised.");

        openMenuKeyBinding = KeyBindingHelper.registerKeyBinding(new KeyMapping(
                "key.pvptweaks.open_menu",
                InputConstants.Type.KEYSYM,
                GLFW.GLFW_KEY_UNKNOWN,
                net.minecraft.client.KeyMapping.Category.MISC
        ));

        zoomKeyBinding = KeyBindingHelper.registerKeyBinding(new KeyMapping(
                "key.pvptweaks.zoom",
                InputConstants.Type.KEYSYM,
                GLFW.GLFW_KEY_C,
                net.minecraft.client.KeyMapping.Category.MISC
        ));

        HudRenderCallback.EVENT.register(DurabilityHudRenderer::render);
        HudRenderCallback.EVENT.register(com.pvptweaks.gui.CpsHudRenderer::render);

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
                if (client.screen == null) {
                    if (PvpTweaksConfig.get().useLegacyMenu) {
                        if (!net.fabricmc.loader.api.FabricLoader.getInstance().isModLoaded("cloth-config")) {
                            client.setScreen(new com.pvptweaks.gui.ClothConfigRequiredScreen(null));
                        } else {
                            client.setScreen(com.pvptweaks.integration.ClothConfigScreenHelper.buildScreen(null));
                        }
                    } else {
                        client.setScreen(new com.pvptweaks.gui.PvpTweaksHubScreen(null));
                    }
                }
            }

            com.pvptweaks.zoom.ZoomManager.updateToggleState();

            PvpTweaksConfig cfg = PvpTweaksConfig.get();

            // ── Fire preset reload ────────────────────────────────────────────
            String current = cfg.firePreset;
            if (current == null) current = "vanilla";
            if (!current.equals(lastFirePreset) && !com.pvptweaks.gui.SliderPreview.isActive()) {
                lastFirePreset = current;
                if (client.levelRenderer != null) client.levelRenderer.allChanged();
            }

            // ── Fullbright ────────────────────────────────────────────────────
            boolean gammaUtilsMode = "gammautils".equals(cfg.fullbrightManagementMode)
                && net.fabricmc.loader.api.FabricLoader.getInstance().isModLoaded("gammautils");
            net.minecraft.client.OptionInstance<Double> gammaOpt = client.options.gamma();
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
