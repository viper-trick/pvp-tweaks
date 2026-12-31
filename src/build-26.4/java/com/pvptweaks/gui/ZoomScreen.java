package com.pvptweaks.gui;

import com.mojang.blaze3d.platform.InputConstants;
import com.pvptweaks.PvpTweaksClient;
import com.pvptweaks.config.PvpTweaksConfig;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;

public class ZoomScreen extends Screen {
    private final Screen parent;
    private boolean listeningForKeybind = false;

    public ZoomScreen(Screen parent) {
        super(Component.literal("Zoom Settings"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        PvpTweaksConfig cfg = PvpTweaksConfig.get();
        int cx = width / 2;
        int y = Math.max(height / 2 - 90, 44); // below the header text

        boolean zoomifyInstalled = FabricLoader.getInstance().isModLoaded("zoomify");
        boolean zoomifyMode = "zoomify".equals(cfg.zoomManagementMode) && zoomifyInstalled;

        String modeLabel;
        if (!zoomifyInstalled) {
            modeLabel = "Zoom Manager: pvp tweaks (default)";
        } else {
            modeLabel = "Zoom Manager: " + (zoomifyMode ? "Zoomify (Zoom)" : "pvp tweaks (default)");
        }

        addRenderableWidget(new ModernButtonWidget(cx - 100, y, 200, 20, Component.literal(modeLabel), () -> {
            if (zoomifyInstalled) {
                cfg.zoomManagementMode = zoomifyMode ? "pvp-tweaks" : "zoomify";
                // Back to our own zoom: turn it on
                if ("pvp-tweaks".equals(cfg.zoomManagementMode)) {
                    cfg.zoomEnabled = true;
                }
                PvpTweaksConfig.save();
                refresh();
            }
        }));
        y += 28;

        if (!zoomifyInstalled) {
            ModernButtonWidget btn = new ModernButtonWidget(cx - 100, y, 200, 20,
                    Component.literal("§8Zoomify (Zoom) (not installed)"), () -> {});
            btn.active = false;
            addRenderableWidget(btn);
            y += 28;
        }

        // Zoomify does the zoom, so only its settings are shown
        if (zoomifyMode) {
            addRenderableWidget(new ModernButtonWidget(cx - 100, y, 200, 20,
                    Component.literal("§bOpen Zoomify Settings..."), () -> openZoomifySettings()));
            y += 28;

            // Our own zoom is off in this mode
            ModernButtonWidget disabledZoom = new ModernButtonWidget(cx - 100, y, 200, 20,
                    Component.literal("§8PvP Tweaks Zoom: DISABLED"), () -> {});
            disabledZoom.active = false;
            addRenderableWidget(disabledZoom);
            y += 35;
        } else {
            // Our own zoom
            addRenderableWidget(new ModernButtonWidget(cx - 100, y, 200, 20,
                    Component.literal("Zoom Enabled: " + (cfg.zoomEnabled ? "ON" : "OFF")), () -> {
                        cfg.zoomEnabled = !cfg.zoomEnabled;
                        PvpTweaksConfig.save();
                        refresh();
                    }));
            y += 28;

            String keyName = PvpTweaksClient.zoomKeyBinding.getTranslatedKeyMessage().getString();
            Component btnText = listeningForKeybind
                    ? Component.literal("> §e???§r <")
                    : Component.literal("Zoom Key: " + keyName);
            addRenderableWidget(new ModernButtonWidget(cx - 100, y, 200, 20, btnText, () -> {
                listeningForKeybind = true;
                refresh();
            }));
            y += 28;

            addRenderableWidget(new ModernButtonWidget(cx - 100, y, 200, 20,
                    Component.literal("Zoom Mode: " + (cfg.zoomToggle ? "TOGGLE" : "HOLD")), () -> {
                        cfg.zoomToggle = !cfg.zoomToggle;
                        PvpTweaksConfig.save();
                        refresh();
                    }));
            y += 28;

            addRenderableWidget(new ModernButtonWidget(cx - 100, y, 200, 20,
                    Component.literal("Smooth Camera: " + (cfg.zoomSmoothCamera ? "ON" : "OFF")), () -> {
                        cfg.zoomSmoothCamera = !cfg.zoomSmoothCamera;
                        PvpTweaksConfig.save();
                        refresh();
                    }));
            y += 35;

            // Zoomify's settings stay within reach
            if (zoomifyInstalled) {
                addRenderableWidget(new ModernButtonWidget(cx - 100, y, 200, 20,
                        Component.literal("§7Open Zoomify Settings..."), () -> openZoomifySettings()));
                y += 28;
            }
        }

        addRenderableWidget(new ModernButtonWidget(cx - 100, y, 200, 20, Component.literal("Back"), this::onClose));
    }

    private void openZoomifySettings() {
        // Zoomify opens its settings with a chat command
        minecraft.setScreenAndShow(null);
        if (minecraft.player != null) {
            minecraft.player.connection.sendCommand("zoomify");
        }
    }

    @Override
    public void onClose() {
        PvpTweaksConfig.save();
        minecraft.setScreenAndShow(parent);
    }

    private void refresh() {
        this.clearWidgets();
        this.init();
    }

    @Override
    public boolean keyPressed(KeyEvent input) {
        if (listeningForKeybind) {
            if (input.key() == InputConstants.KEY_ESCAPE) {
                PvpTweaksClient.zoomKeyBinding.setKey(InputConstants.UNKNOWN);
            } else {
                PvpTweaksClient.zoomKeyBinding.setKey(InputConstants.getKey(input));
            }
            KeyMapping.resetMapping();
            minecraft.options.save();
            listeningForKeybind = false;
            refresh();
            return true;
        }
        return super.keyPressed(input);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor context) {
        int mouseX = context.mouseX();
        int mouseY = context.mouseY();
        float delta = context.partialTicks();
        super.extractRenderState(context);

        boolean zoomifyInstalled = FabricLoader.getInstance().isModLoaded("zoomify");
        boolean zoomifyMode = "zoomify".equals(PvpTweaksConfig.get().zoomManagementMode) && zoomifyInstalled;

        context.centeredText(font,
                Component.literal("§lZoom Settings"), width / 2, 8, UiStyle.highlight());

        if (zoomifyMode) {
            context.centeredText(font,
                    Component.literal("§7Zoomify is managing zoom. PvP Tweaks zoom is OFF."),
                    width / 2, 20, 0xFFAAAAAA);
        } else {
            context.centeredText(font,
                    Component.literal("§7Scroll wheel while zooming changes zoom level."),
                    width / 2, 20, 0xFFAAAAAA);
            if (zoomifyInstalled) {
                context.centeredText(font,
                        Component.literal("§6Tip: Disable zoom in Zoomify settings to avoid FOV conflicts."),
                        width / 2, 31, 0xFFAAAAAA);
            }
        }
    }
}
