package com.pvptweaks.gui;

import com.pvptweaks.config.PvpTweaksConfig;
import com.pvptweaks.config.SoundProfile;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.IntConsumer;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public class SoundSubCategoryScreen extends Screen {
    private final Screen parent;
    private final String category;
    private int scroll = 0;

    public SoundSubCategoryScreen(Screen parent, String category) {
        super(Component.literal(category + " Settings"));
        this.parent = parent;
        this.category = category;
    }

    @Override
    protected void init() {
        this.clearWidgets();

        int x = width / 2 - 120;
        int y = 60 - scroll;
        int spacing = 26;
        PvpTweaksConfig cfg = PvpTweaksConfig.get();

        if (category.equals("Explosions")) {
            addSoundRow(x, y, "Crystal", cfg.soundCrystal, cfg.crystalPopVolumePct, v -> cfg.crystalPopVolumePct = v);
            y += spacing;
            addSoundRow(x, y, "Anchor", cfg.soundAnchor, cfg.respawnAnchorExplosionPct,
                    v -> cfg.respawnAnchorExplosionPct = v);
            y += spacing;
            addSoundRow(x, y, "TNT", cfg.soundTnt, cfg.tntExplosionVolumePct, v -> cfg.tntExplosionVolumePct = v);
            y += spacing;
            addSoundRow(x, y, "Bed", cfg.soundBed, cfg.bedExplosionVolumePct, v -> cfg.bedExplosionVolumePct = v);
            y += spacing;
            addSoundRow(x, y, "Creeper", cfg.soundCreeper, cfg.creeperExplosionVolumePct,
                    v -> cfg.creeperExplosionVolumePct = v);
            y += spacing;
            addSoundRow(x, y, "Ghast", cfg.soundGhast, cfg.ghastExplosionVolumePct,
                    v -> cfg.ghastExplosionVolumePct = v);
            y += spacing;
            addSoundRow(x, y, "Wind Charge", cfg.soundWindCharge, cfg.windChargeVolumePct,
                    v -> cfg.windChargeVolumePct = v);
            y += spacing;
            addSoundRow(x, y, "Other", cfg.soundExplosion, cfg.explosionVolumePct, v -> cfg.explosionVolumePct = v);
            y += spacing;
        } else if (category.equals("Combat")) {
            addSoundRow(x, y, "Hit", cfg.soundHit, cfg.hitVolumePct, v -> cfg.hitVolumePct = v);
            y += spacing;
            addSoundRow(x, y, "Totem", cfg.soundTotem, cfg.totemPopVolumePct, v -> cfg.totemPopVolumePct = v);
            y += spacing;
            addSoundRow(x, y, "Shield Break", cfg.soundShieldBreak);
            y += spacing;
            addSoundRow(x, y, "Low Durability", cfg.soundDurabilityLow);
            y += spacing;
        } else if (category.equals("Custom")) {
            for (Map.Entry<String, SoundProfile> e : cfg.extraSounds.entrySet()) {
                String id = e.getKey();
                SoundProfile profile = e.getValue();
                String shortLabel = id.contains(":") ? id.substring(id.lastIndexOf(':') + 1) : id;
                addSoundRow(x, y, shortLabel, profile);
                addRenderableWidget(new ModernButtonWidget(x + 245, y, 20, 20, Component.literal("✖"), () -> {
                    cfg.extraSounds.remove(id);
                    PvpTweaksConfig.save();
                    init();
                }));
                y += spacing;
            }
            if (cfg.extraSounds.isEmpty()) {
                addRenderableWidget(new ModernButtonWidget(x, y, 200, 20,
                        Component.literal("No extra sounds yet — add one below"), () -> {}));
                y += spacing;
            }
            addRenderableWidget(new ModernButtonWidget(x, y, 110, 20, Component.literal("+ Add Sound"), () -> {
                minecraft.setScreenAndShow(new SoundSearchScreen(this));
            }));
        }

        int maxScroll = Math.max(0, y + 20 + scroll - (height - 40));
        if (scroll > maxScroll) {
            scroll = maxScroll;
            init();
            return;
        }
        for (var child : List.copyOf(this.children())) {
            if (child instanceof AbstractWidget w
                    && (w.getY() < 48 || w.getY() > height - 60))
                removeWidget(w);
        }
        addRenderableWidget(
                new ModernButtonWidget(width / 2 - 50, height - 35, 100, 20, Component.literal("Back"), () -> {
                    PvpTweaksConfig.save();
                    minecraft.setScreenAndShow(parent);
                }));
    }

    /** A sound with a volume of its own: one the player added, or one without a setting elsewhere. */
    private void addSoundRow(int x, int y, String label, SoundProfile profile) {
        addSoundRow(x, y, label, profile, profile.volumePct, v -> profile.volumePct = v);
    }

    private void addSoundRow(int x, int y, String label, SoundProfile profile, int volume, IntConsumer setter) {
        addRenderableWidget(
                new CustomSliderWidget(x, y, 155, 20, label, volume, 0, 200, true, v -> setter.accept(v.intValue())));
        addRenderableWidget(new ModernButtonWidget(x + 160, y, 20, 20, Component.literal("↺"), () -> {
            setter.accept(100);
            init();
        }));
        addRenderableWidget(new ModernButtonWidget(x + 185, y, 55, 20, Component.literal("Adv..."), () -> {
            this.minecraft.setScreenAndShow(new ModernSoundPickerScreen(this, profile, label, PvpTweaksConfig::save));
        }));
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor context) {
        int mouseX = context.mouseX();
        int mouseY = context.mouseY();
        float delta = context.partialTicks();
        RenderUtils.drawGradientRect(context, 0, 0, this.width, this.height, UiPalette.GRADIENT_START,
                UiPalette.GRADIENT_END);
        RenderUtils.frame(context, 20, 20, width - 40, height - 40);

        String title = category.replace("Explosions", "Explosion").toUpperCase(Locale.ROOT) + " SOUNDS";
        context.centeredText(font, Component.literal("§l" + title), width / 2, 25, UiStyle.highlight());
        context.centeredText(font, Component.literal("Volume of each sound. Adv... changes its pitch or replaces it"),
                width / 2, 38, UiPalette.TEXT_SECONDARY);

        super.extractRenderState(context);
    }

    @Override
    public void onClose() {
        PvpTweaksConfig.save();
        this.minecraft.setScreenAndShow(parent);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double hx, double vy) {
        scroll = Math.max(0, scroll - (int) (vy * 15));
        init();
        return true;
    }
}
