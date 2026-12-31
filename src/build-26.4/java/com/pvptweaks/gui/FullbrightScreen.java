package com.pvptweaks.gui;

import com.pvptweaks.config.PvpTweaksConfig;
import java.lang.reflect.Method;
import java.util.IdentityHashMap;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.function.Supplier;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public class FullbrightScreen extends Screen {
    private final Screen parent;
    private final IdentityHashMap<AbstractWidget, String> tooltips = new IdentityHashMap<>();

    public FullbrightScreen(Screen parent) {
        super(Component.literal("Fullbright Settings"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        PvpTweaksConfig cfg = PvpTweaksConfig.get();
        int cx = width / 2;
        int y = Math.max(height / 2 - 90, 44); // below the header text

        boolean gammaUtilsInstalled = FabricLoader.getInstance().isModLoaded("gammautils");
        boolean gammaUtilsMode = "gammautils".equals(cfg.fullbrightManagementMode) && gammaUtilsInstalled;

        String modeLabel;
        if (!gammaUtilsInstalled) {
            modeLabel = "Fullbright Manager: PvP Tweaks";
        } else {
            modeLabel = "Fullbright Manager: " + (gammaUtilsMode ? "§bGamma Utils (Fullbright)" : "PvP Tweaks");
        }

        addTooltipped(cx - 100, y, 200, 20, modeLabel,
                "Switch between Gamma Utils and built-in fullbright", () -> {
                    if (gammaUtilsInstalled) {
                        cfg.fullbrightManagementMode = gammaUtilsMode ? "pvp-tweaks" : "gammautils";
                        PvpTweaksConfig.save();
                        refresh();
                    }
                });
        y += 28;

        if (!gammaUtilsInstalled) {
            var btn = addRenderableWidget(new ModernButtonWidget(cx - 100, y, 200, 20,
                    Component.literal("§8Gamma Utils (Fullbright) (not installed)"), () -> {}));
            btn.active = false;
            tooltips.put(btn, "Gamma Utils mod is not installed");
            y += 28;
        }

        if (gammaUtilsMode) {
            addTooltipped(cx - 100, y, 200, 20, "§bOpen Gamma Utils Settings...",
                    "Open Gamma Utils configuration screen", () -> openGammaUtilsSettings());
            y += 28;

            var disabledFB = addRenderableWidget(new ModernButtonWidget(cx - 100, y, 200, 20,
                    Component.literal("§8PvP Tweaks Fullbright: DISABLED"), () -> {}));
            disabledFB.active = false;
            tooltips.put(disabledFB, "Gamma Utils is managing fullbright");
            y += 35;
        } else {
            addTooltipped(cx - 100, y, 200, 20,
                    "Fullbright: " + (cfg.fullbright ? "§aON" : "§7OFF"),
                    "Toggle night vision fullbright mode", () -> {
                        cfg.fullbright = !cfg.fullbright;
                        PvpTweaksConfig.save();
                        refresh();
                    });
            y += 28;

            addSlider(cx - 100, y, 200, "Gamma",
                    (int) (cfg.fullbrightGamma * 100), 100, 1500, 500,
                    v -> {
                        cfg.fullbrightGamma = v.floatValue() / 100f;
                        PvpTweaksConfig.save();
                    },
                    "Brightness level when fullbright is on (100-1500%)");
            y += 35;

            if (gammaUtilsInstalled) {
                addTooltipped(cx - 100, y, 200, 20, "§7Open Gamma Utils Settings...",
                        "Open Gamma Utils configuration (currently disabled by PvP Tweaks)",
                        () -> openGammaUtilsSettings());
                y += 28;
            }
        }

        addTooltipped(cx - 100, y, 200, 20, "Back",
                "Return to PvP Tweaks Hub", () -> minecraft.setScreenAndShow(parent));
    }

    private void addTooltipped(int x, int y, int w, int h, String label, String tip, Runnable action) {
        var btn = addRenderableWidget(new ModernButtonWidget(x, y, w, h, Component.literal(label), action));
        tooltips.put(btn, tip);
    }

    private void addSlider(int x, int y, int w, String label, double val, double min, double max, double defVal,
            Consumer<Double> setter, String tip) {
        var slider = addRenderableWidget(new CustomSliderWidget(x, y, w - 25, 20, label, val, min, max, true, setter));
        slider.sample = SliderPreview.gamma();
        tooltips.put(slider, tip);
        addTooltipped(x + w - 20, y, 20, 20, "↺", "Reset " + label + " to default", () -> {
            setter.accept(defVal);
            refresh();
        });
    }

    private void openGammaUtilsSettings() {
        try {
            Class<?> autoConfig = Class.forName("me.shedaniel.autoconfig.AutoConfig");
            Class<?> modConfig = Class.forName("io.github.sjouwer.gammautils.config.ModConfig");
            Method getScreen = autoConfig.getMethod("getConfigScreen", Class.class, Screen.class);
            Object result = getScreen.invoke(null, modConfig, this);
            if (result instanceof Screen) {
                minecraft.setScreenAndShow((Screen) result);
                return;
            }
            if (result instanceof Supplier) {
                Object supplied = ((Supplier<?>) result).get();
                if (supplied instanceof Screen) {
                    minecraft.setScreenAndShow((Screen) supplied);
                    return;
                }
            }
            if (result instanceof Optional) {
                var ref = new Object() {
                    Screen screen = null;
                };
                ((Optional<?>) result).ifPresent(s -> {
                    if (s instanceof Screen) ref.screen = (Screen) s;
                });
                if (ref.screen != null) {
                    minecraft.setScreenAndShow(ref.screen);
                    return;
                }
            }
            if (minecraft.player != null)
                minecraft.player.sendSystemMessage(
                        Component.literal("§c[PvP Tweaks] AutoConfig.getConfigScreen returned unexpected type: "
                                + result.getClass().getName()));
        } catch (Exception e) {
            if (minecraft.player != null)
                minecraft.player
                        .sendSystemMessage(Component.literal("§c[PvP Tweaks] Error opening Gamma Utils settings: "
                                + e.getClass().getSimpleName() + ": " + e.getMessage()));
            try {
                Class<?> apiImpl = Class.forName("io.github.sjouwer.gammautils.config.ModMenuApiImpl");
                Object instance = apiImpl.getDeclaredConstructor().newInstance();
                Method getFactory = apiImpl.getMethod("getModConfigScreenFactory");
                Object factory = getFactory.invoke(instance);
                Method create = factory.getClass().getMethod("create", Screen.class);
                minecraft.setScreenAndShow((Screen) create.invoke(factory, this));
            } catch (Exception e2) {
                if (minecraft.player != null)
                    minecraft.player.sendSystemMessage(Component.literal("§c[PvP Tweaks] Fallback also failed: "
                            + e2.getClass().getSimpleName() + ": " + e2.getMessage()));
            }
        }
    }

    private void refresh() {
        this.clearWidgets();
        this.init();
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor context) {
        int mouseX = context.mouseX();
        int mouseY = context.mouseY();
        float delta = context.partialTicks();
        super.extractRenderState(context);

        boolean gammaUtilsInstalled = FabricLoader.getInstance().isModLoaded("gammautils");
        boolean gammaUtilsMode = "gammautils".equals(PvpTweaksConfig.get().fullbrightManagementMode)
                && gammaUtilsInstalled;

        context.centeredText(font,
                Component.literal("§lFullbright Settings"), width / 2, 8, UiStyle.highlight());

        if (gammaUtilsMode) {
            context.centeredText(font,
                    Component.literal("§7Gamma Utils is managing fullbright. PvP Tweaks fullbright is OFF."),
                    width / 2, 20, 0xFFAAAAAA);
        } else {
            UiFit.centered(context,
                    Component.literal("§7Adjust brightness for night vision. Values above 100% boost gamma."),
                    width / 2, 20, width - 12, 0xFFAAAAAA);
            if (gammaUtilsInstalled) {
                context.centeredText(font,
                        Component.literal("§6Tip: Disable fullbright in Gamma Utils to avoid conflicts."),
                        width / 2, 31, 0xFFAAAAAA);
            }
        }

        AbstractWidget hovered = null;
        for (AbstractWidget cw : tooltips.keySet()) {
            if (cw.isHovered()) {
                hovered = cw;
                break;
            }
        }
        if (hovered != null) {
            renderTooltip(context, tooltips.get(hovered), mouseX, mouseY);
        }
    }

    private void renderTooltip(GuiGraphicsExtractor ctx, String text, int mx, int my) {
        int tw = font.width(text);
        int tx = Math.max(3, Math.min(mx - tw / 2, width - tw - 3));
        int ty = Math.max(3, my - 22);
        RenderUtils.tooltip(ctx, tx, ty, tw);
        ctx.text(font, Component.literal(text), tx, ty, 0xFFFFFFFF);
    }

    @Override
    public void onClose() { minecraft.setScreenAndShow(parent); }
}
