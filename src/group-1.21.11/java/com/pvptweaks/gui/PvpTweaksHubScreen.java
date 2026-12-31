package com.pvptweaks.gui;

import com.pvptweaks.config.PvpTweaksConfig;
import com.pvptweaks.config.PvpTweaksProfiles;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;

public class PvpTweaksHubScreen extends Screen {
    private final Screen parent;
    private final List<Category> categories = new ArrayList<>();
    private Category activeCategory;
    private boolean listeningForKeybind = false;
    
    private int sidebarWidth = 95;
    private double sidebarScroll = 0;
    private double contentScroll = 0;
    private boolean refreshOnRelease = false;
    private static boolean fireChanged = false;
    /** The competitive preset was just applied: the Home tab says so, with what it set. */
    private boolean presetApplied = false;
    private int appliedX, appliedY;
    private static String lastCategoryName = "Home";
    private int contentHeight = 300;
    private final java.util.IdentityHashMap<AbstractWidget, String> tooltips = new java.util.IdentityHashMap<>();

    public PvpTweaksHubScreen(Screen parent) {
        this(parent, lastCategoryName);
    }

    public PvpTweaksHubScreen(Screen parent, String initialCategory) {
        super(Component.literal("PVP Tweaks Hub"));
        this.parent = parent;
        
        categories.add(new Category("Home", "\u2605"));
        categories.add(new Category("Item Sizes", "\ud83d\udca0"));
        categories.add(new Category("Visuals", "\ud83d\udc41"));
        categories.add(new Category("HUD", "\ud83d\udcca"));
        categories.add(new Category("Sounds", "\ud83d\udd0a"));

        categories.add(new Category("Profiles", "\ud83d\udcc1"));
        if (com.pvptweaks.addon.AddonManager.hasAddons()) categories.add(new Category("Addons", "\u2726"));
        categories.add(new Category("Info", "\u2139"));
        
        lastCategoryName = initialCategory;
        for (Category cat : categories) {
            if (cat.name.equalsIgnoreCase(initialCategory)) {
                activeCategory = cat;
                break;
            }
        }
        if (activeCategory == null) activeCategory = categories.get(0);
    }

    @Override
    protected void init() {
        refreshCategoryWidgets();
    }

    boolean overSidebar(double x) { return x < sidebarWidth; }

    private void refreshCategoryWidgets() {
        if (!activeCategory.name.equals("Home")) presetApplied = false;
        this.clearWidgets();
        UiStyle.accent = UiStyle.categoryColor(activeCategory.name);
        tooltips.clear();
        
        var uiBtn = addRenderableWidget(new ModernButtonWidget(this.width - 142, 12, 72, 20, Component.literal("UI: " + UiStyle.label()), () -> {
            minecraft.setScreen(new UiSettingsScreen(this));
        }));
        tooltips.put(uiBtn, "UI settings: style, colors, background and layout");

        var doneBtn = addRenderableWidget(new ModernButtonWidget(this.width - 65, 12, 55, 20, Component.literal("Done"), this::onClose));
        tooltips.put(doneBtn, "Save configuration and close");

        PvpTweaksConfig cfg = PvpTweaksConfig.get();
        int x = sidebarWidth + 25;
        int y = 65 - (int)contentScroll;
        int spacing = this.height < 360 ? 26 : UiStyle.spacing(); // short windows cannot fit roomy rows
        int colWidth = Math.min(200, (this.width - x - 4) / 2);
        int bw = Math.min(180, colWidth - 4);

        if (activeCategory.name.equals("Home")) {
            y += 10;
            addTooltipped(x, y, bw, 20, presetApplied ? "\u00a7a\u2714 Applied" : "\u00a7c\u2694 Apply Competitive Preset",
                "Made for crystal PvP: clear view, quiet explosions, useful HUDs", () -> { PvpTweaksProfiles.applyCompetitive(); presetApplied = true; fireChanged = true; refreshCategoryWidgets(); });
            y += spacing;
            
            String keyName = com.pvptweaks.PvpTweaksClient.openMenuKeyBinding.getTranslatedKeyMessage().getString();
            Component btnText = listeningForKeybind ? Component.literal("> \u00a7e???\u00a7r <") : Component.literal("Menu Key: " + keyName);
            String keyTip = listeningForKeybind ? "Press a key to bind, Escape to unbind" : "Click to rebind the menu key";
            var keyBtn = addRenderableWidget(new ModernButtonWidget(x, y, bw, 20, btnText, () -> {
                listeningForKeybind = true;
                refreshCategoryWidgets();
            }));
            tooltips.put(keyBtn, keyTip);
            y += spacing;
            
            addTooltipped(x, y, bw, 20, "\u21ba Reset to Vanilla",
                "Restore all vanilla Minecraft defaults", () -> { PvpTweaksProfiles.applyVanilla(); presetApplied = false; fireChanged = true; refreshCategoryWidgets(); });
            y += spacing;
            String profile = PvpTweaksProfiles.current();
            var profileBtn = addTooltipped(x, y, bw, 20, "\u26ef Reset to Saved Profile",
                profile == null ? "Save or load a profile first, in the Profiles tab" : "Go back to your profile: " + profile,
                () -> { if (PvpTweaksProfiles.load(profile)) { fireChanged = true; presetApplied = false; } refreshCategoryWidgets(); });
            if (profileBtn != null) profileBtn.active = profile != null;
            if (presetApplied) {
                int textWidth = 0;
                for (String line : PvpTweaksProfiles.competitiveSummary()) textWidth = Math.max(textWidth, font.width(line));
                boolean beside = x + bw + 16 + textWidth <= this.width - 4;
                appliedX = beside ? x + bw + 16 : x;
                appliedY = beside ? 75 - (int)contentScroll : y + 28;
                if (!beside) y = appliedY + 12 * PvpTweaksProfiles.competitiveSummary().size();
            }
            this.contentHeight = y + (int)contentScroll;
        } else if (activeCategory.name.equals("Item Sizes")) {
            int x1 = x;
            int x2 = x + colWidth;

            y += 5;

            String[] modes = {"listed", "unlisted", "custom", "off"};
            String[] modeLabels = {"\u00a7eListed", "\u00a7eUnlisted", "\u00a7eCustom", "\u00a77Off"};
            int modeIdx = java.util.Arrays.asList(modes).indexOf(cfg.itemScaleGlobalMode);
            if (modeIdx < 0) modeIdx = 3;
            final int fModeIdx = modeIdx;

            addTooltippedSlider(x1, y, sliderWidth(), "Global", cfg.itemScaleGlobalPct, 25, 300, true,
                v -> { cfg.itemScaleGlobalPct = v.intValue(); refreshOnRelease = true; },
                "Master scale for all items (25-300%)", SliderPreview.global(cfg));
            y += spacing;

            addTooltipped(x1, y, bw, 20, "Mode: " + modeLabels[fModeIdx],
                "Switch item scaling mode (Listed/Unlisted/Custom/Off)", () -> {
                int next = (fModeIdx + 1) % 4;
                cfg.itemScaleGlobalMode = modes[next];
                refreshCategoryWidgets();
            });
            y += spacing;

            int firstItemRow = y;

            addItemScaleSlider(x1, y, "Sword", "sword", cfg, v -> cfg.swordScalePct = v.intValue(), cfg.swordScalePct, "Scale for swords (25-300%)"); y += spacing;
            addItemScaleSlider(x1, y, "Axe", "axe", cfg, v -> cfg.axeScalePct = v.intValue(), cfg.axeScalePct, "Scale for axes (25-300%)"); y += spacing;
            addItemScaleSlider(x1, y, "Mace", "mace", cfg, v -> cfg.maceScalePct = v.intValue(), cfg.maceScalePct, "Scale for mace (25-300%)"); y += spacing;
            addItemScaleSlider(x1, y, "Trident", "trident", cfg, v -> cfg.tridentScalePct = v.intValue(), cfg.tridentScalePct, "Scale for tridents (25-300%)"); y += spacing;
            addItemScaleSlider(x1, y, "Shield", "shield", cfg, v -> cfg.shieldScalePct = v.intValue(), cfg.shieldScalePct, "Scale for shields (25-300%)"); y += spacing;
            addItemScaleSlider(x1, y, "Armor", "armor", cfg, v -> cfg.armorScalePct = v.intValue(), cfg.armorScalePct, "Scale for armor pieces (25-300%)"); y += spacing;
            int leftColEndItems = y;
            addTooltipped(x1, y, bw, 20, "\ud83d\udd0d Search Items...",
                "Search and customize scale for individual items", () -> {
                PvpTweaksConfig.save();
                minecraft.setScreen(new com.pvptweaks.gui.ItemSearchScreen(this, false));
            });
            
            y = firstItemRow;
            addItemScaleSlider(x2, y, "Bow", "bow", cfg, v -> cfg.bowScalePct = v.intValue(), cfg.bowScalePct, "Scale for bows (25-300%)"); y += spacing;
            addItemScaleSlider(x2, y, "Crossbow", "crossbow", cfg, v -> cfg.crossbowScalePct = v.intValue(), cfg.crossbowScalePct, "Scale for crossbows (25-300%)"); y += spacing;
            addItemScaleSlider(x2, y, "Totem", "totem", cfg, v -> cfg.totemScalePct = v.intValue(), cfg.totemScalePct, "Scale for totems (25-300%)"); y += spacing;
            addItemScaleSlider(x2, y, "G-Apple", "goldenApple", cfg, v -> cfg.goldenAppleScalePct = v.intValue(), cfg.goldenAppleScalePct, "Scale for golden apples (25-300%)"); y += spacing;
            addItemScaleSlider(x2, y, "Anchor", "anchor", cfg, v -> cfg.anchorScalePct = v.intValue(), cfg.anchorScalePct, "Scale for respawn anchors (25-300%)"); y += spacing;
            addItemScaleSlider(x2, y, "Misc Items", "otherItems", cfg, v -> cfg.otherItemScalePct = v.intValue(), cfg.otherItemScalePct, "Scale for all other items (25-300%)"); y += spacing;
            
            List<String> customs = new ArrayList<>(cfg.customItemScales.keySet());
            for (String id : customs) {
                String label = id.contains(":") ? id.substring(id.lastIndexOf(':') + 1) : id;
                addSlider(x2, y, sliderWidth() - 23, label, cfg.customItemScales.get(id), 25, 300, 100, v -> cfg.customItemScales.put(id, v.intValue()), "Custom item scale (25-300%)", SliderPreview.item(id));
                var delBtn = addRenderableWidget(new ModernButtonWidget(x2 + sliderWidth() + 5, y, 20, 20, Component.literal("\u2716"), () -> { cfg.customItemScales.remove(id); refreshCategoryWidgets(); }));
                if (y < 40 || y > height - 10) removeWidget(delBtn);
                tooltips.put(delBtn, "Remove this custom item entry");
                y += spacing;
            }
            this.contentHeight = Math.max(leftColEndItems, y) + (int)contentScroll;
        } else if (activeCategory.name.equals("Visuals")) {
            int x1 = x;
            int x2 = x + colWidth;
            int startY = y;

            y += 5;
            if (y >= 40 && y <= height - 10) {
                String[] heights = {"vanilla", "mid", "low", "flat", "none"};
                var heightSlider = addRenderableWidget(new CustomSliderWidget(x1, y, bw, 20, "Fire Block Height",
                    Math.max(0, java.util.Arrays.asList(heights).indexOf(cfg.firePreset)), 0, 4, true, v -> {
                    if (heights[v.intValue()].equals(cfg.firePreset)) return;
                    cfg.firePreset = heights[v.intValue()];
                    fireChanged = true;
                    refreshOnRelease = true;
                }).names("VANILLA", "MID", "LOW", "FLAT", "NONE"));
                heightSlider.sample = SliderPreview.fireBlock();
                tooltips.put(heightSlider, "Height of fire on blocks (vanilla/mid/low/flat/none)");
            }
            y += spacing;

            if (fireChanged) {
                addTooltipped(x1, y, bw, 20, "\u00a7aSave Fire",
                    "Apply fire changes immediately", () -> {
                    PvpTweaksConfig.save();
                    if (minecraft.levelRenderer != null) minecraft.levelRenderer.allChanged();
                    reloadFire();
                    fireChanged = false;
                    refreshCategoryWidgets();
                }); y += spacing;
            }
            addSlider(x1, y, "Fire Overlay", cfg.fireOverlayScalePct, 0, 200, 100, v -> cfg.fireOverlayScalePct = v.intValue(), "Scale of the fire overlay effect (0-200%)", SliderPreview.fireOverlay()); y += spacing;
            addTooltipped(x1, y, bw, 20, "\ud83d\udca1 Fullbright...",
                "Open fullbright and gamma settings screen", () -> minecraft.setScreen(new FullbrightScreen(this))); y += spacing;
            addTooltipped(x1, y, bw, 20, "Pumpkin Blur: " + (cfg.disablePumpkinBlur ? "HIDDEN" : "SHOWN"),
                "Toggle pumpkin overlay effect", () -> { cfg.disablePumpkinBlur = !cfg.disablePumpkinBlur; refreshCategoryWidgets(); }); y += spacing;
            addTooltipped(x1, y, bw, 20, "\u2728 Particles...",
                "Configure particle effects (crit, totem, crystal, explosions)", () -> minecraft.setScreen(new ParticlesScreen(this))); y += spacing;
            addTooltipped(x1, y, bw, 20, "\u2756 Shield Adjuster...",
                "Configure shield rendering and position", () -> minecraft.setScreen(new ShieldConfigScreen(this))); y += spacing;
            addTooltipped(x1, y, bw, 20, "\ud83d\udd0e Zoom Settings...",
                "Configure zoom controls and speed", () -> minecraft.setScreen(new ZoomScreen(this)));
            int leftColEndVisuals = y;

            y = startY + 5;
            addSlider(x2, y, "Totem Anim Size", cfg.totemPopAnimScalePct, 0, 200, 100, v -> cfg.totemPopAnimScalePct = v.intValue(), "Size of totem pop animation (0-200%)", SliderPreview.totemAnimation()); y += spacing;
            addSlider(x2, y, "Crystal Entity Size", cfg.endCrystalScalePct, 25, 300, 100, v -> cfg.endCrystalScalePct = v.intValue(), "Scale of end crystal entities (25-300%)", SliderPreview.crystal()); y += spacing;
            addTooltipped(x2, y, bw, 20, "\u2692 Mace Glint...",
                "A glint color of their own for Density and Breach maces", () -> minecraft.setScreen(
                    new com.pvptweaks.addon.AddonSettingsScreen(this, com.pvptweaks.addon.AddonManager.maceGlintPage()))); y += spacing;
            this.contentHeight = Math.max(leftColEndVisuals, y) + (int)contentScroll;
        } else if (activeCategory.name.equals("HUD")) {
            y += 10;
            addTooltipped(x, y, bw, 20, "\u2630 All HUDs...",
                "See every HUD on the screen: move, resize, turn on or off", () -> minecraft.setScreen(
                    new AllHudsScreen(this))); y += spacing;
            addTooltipped(x, y, bw, 20, "\u26a1 CPS...",
                "Open CPS HUD settings", () -> minecraft.setScreen(new CpsScreen(this))); y += spacing;
            addTooltipped(x, y, bw, 20, "\u2328 Keystrokes...",
                "Your movement keys and mouse buttons on the screen", () -> minecraft.setScreen(
                    new com.pvptweaks.addon.AddonSettingsScreen(this, com.pvptweaks.addon.AddonManager.keystrokesPage()))); y += spacing;
            addTooltipped(x, y, bw, 20, "\u2694 Lunge Counter...",
                "Show how many spear lunges your hunger still allows", () -> minecraft.setScreen(new LungeScreen(this))); y += spacing;
            addTooltipped(x, y, bw, 20, "\u2764 Durability HUD...",
                "Open durability HUD settings", () -> minecraft.setScreen(new DurabilityScreen(this))); y += spacing;
            addTooltipped(x, y, bw, 20, "\u25a6 Inventory HUD...",
                "Your inventory on the screen, with a warning when totems run low", () -> minecraft.setScreen(
                    new com.pvptweaks.addon.AddonSettingsScreen(this, com.pvptweaks.addon.AddonManager.inventoryPage()))); y += spacing;
            addTooltipped(x, y, bw, 20, "\u2697 Potion HUD...",
                "Your potion effects and how long they last", () -> minecraft.setScreen(
                    new com.pvptweaks.addon.AddonSettingsScreen(this, com.pvptweaks.addon.AddonManager.potionPage()))); y += spacing;
            addTooltipped(x, y, bw, 20, "\u2694 Fight HUD...",
                "Reach, combo and a summary after each fight", () -> minecraft.setScreen(
                    new com.pvptweaks.addon.AddonSettingsScreen(this, com.pvptweaks.addon.AddonManager.fightPage()))); y += spacing;
            addTooltipped(x, y, bw, 20, "\ud83d\udd0d Item Background...",
                "Configure item background rendering in inventory", () -> minecraft.setScreen(new ItemBackgroundScreen(this))); y += spacing;
            addTooltipped(x, y, bw, 20, "\u271c Crosshair...",
                "Open crosshair customization screen", () -> minecraft.setScreen(new CrosshairAdjusterScreen(this))); y += spacing;
            String[] lbModes = {"keybinds", "numbers", "off"};
            String[] lbLabels = {"\u00a7eKeybinds", "\u00a7eNumbers", "\u00a77Off"};
            int lbIdx = java.util.Arrays.asList(lbModes).indexOf(cfg.hotbarSlotLabelMode);
            if (lbIdx < 0) lbIdx = 2;
            final int fLbIdx = lbIdx;
            addTooltipped(x, y, bw, 20, "Slot Labels: " + lbLabels[fLbIdx],
                "Toggle hotbar slot label display mode", () -> {
                int next = (fLbIdx + 1) % 3;
                cfg.hotbarSlotLabelMode = lbModes[next];
                refreshCategoryWidgets();
            });
            this.contentHeight = y + (int)contentScroll;
        } else if (activeCategory.name.equals("Sounds")) {
            y += 10;
            addTooltipped(x, y, 200, 20, "\ud83d\udca5 Explosions...",
                "Volume and sound of crystals, anchors, TNT and other explosions", () -> minecraft.setScreen(new SoundSubCategoryScreen(this, "Explosions")));
            y += spacing;
            addTooltipped(x, y, 200, 20, "\u2694 Combat...",
                "Volume and sound of hits, totem pops, shields and low durability", () -> minecraft.setScreen(new SoundSubCategoryScreen(this, "Combat")));
            y += spacing;
            addTooltipped(x, y, 200, 20, "\ud83c\udfb5 Custom...",
                "Add and configure custom sounds for any game event", () -> minecraft.setScreen(new SoundSubCategoryScreen(this, "Custom")));
            this.contentHeight = y + (int)contentScroll;
        } else if (activeCategory.name.equals("Profiles")) {
            y += 10;
            addTooltipped(x, y, Math.min(160, bw), 20, "\u00a7a+ Create Profile",
                "Save current settings as a new profile", () -> minecraft.setScreen(new ProfileNameScreen(this, null, name -> { PvpTweaksProfiles.save(name); minecraft.execute(() -> minecraft.setScreen(new PvpTweaksHubScreen(parent, "Profiles"))); })));
            y += spacing;
            List<String> profiles = PvpTweaksProfiles.list();
            for (String p : profiles) {
                final String pn = p;
                var loadBtn = addRenderableWidget(new ModernButtonWidget(x, y, 120, 20, Component.literal(pn), () -> { if (PvpTweaksProfiles.load(pn)) { fireChanged = true; refreshCategoryWidgets(); } }));
                tooltips.put(loadBtn, "Load this profile");
                var delBtn = addRenderableWidget(new ModernButtonWidget(x + 125, y, 35, 20, Component.literal("\u00a7c\u2716"), () -> { PvpTweaksProfiles.delete(pn); refreshCategoryWidgets(); }));
                tooltips.put(delBtn, "Delete this profile");
                if (y < 40 || y > height - 25) { removeWidget(loadBtn); removeWidget(delBtn); }
                y += spacing;
            }
            
            this.contentHeight = y + (int)contentScroll;
            int x2 = x + colWidth;
            int y2 = 65 + 10 - (int)contentScroll;
            addTooltipped(x2, y2, Math.min(160, bw), 20, "\ud83d\udce4 Export Mod Settings",
                "Export mod settings as a shareable string", () -> promptExport(true, false)); y2 += spacing;
            addTooltipped(x2, y2, Math.min(160, bw), 20, "\ud83d\udce5 Import Mod Settings",
                "Import mod settings from clipboard", () -> handleImport(true, false)); y2 += (int)(spacing * 1.5);
            addTooltipped(x2, y2, Math.min(160, bw), 20, "\ud83d\udce4 Export Keybinds",
                "Export keybindings as a shareable string", () -> promptExport(false, true)); y2 += spacing;
            addTooltipped(x2, y2, Math.min(160, bw), 20, "\ud83d\udce5 Import Keybinds",
                "Import keybindings from clipboard", () -> handleImport(false, true)); y2 += (int)(spacing * 1.5);
            addTooltipped(x2, y2, Math.min(160, bw), 20, "\ud83d\udcc1 Profiles Folder",
                "Open the profiles folder in file manager", () -> {
                try { net.minecraft.util.Util.getPlatform().openFile(PvpTweaksProfiles.PROFILES_DIR.toFile()); } catch (Exception ignored) {}
            });
            this.contentHeight = Math.max(this.contentHeight, y2 + 20 + (int)contentScroll);
        } else if (activeCategory.name.equals("Addons")) {
            y += 10;
            for (com.pvptweaks.addon.AddonEntry addon : com.pvptweaks.addon.AddonManager.addons()) {
                if (addon.error() != null) {
                    addTooltipped(x, y, bw, 20, "\u00a7c" + addon.name() + " (failed to load)",
                        font.plainSubstrByWidth(addon.error(), width - 10), () -> {});
                } else {
                    String about = addon.descriptionText().isBlank() ? "Settings of " + addon.name() : addon.descriptionText();
                    addTooltipped(x + bw - 40, y, 40, 20, addon.isEnabled() ? "\u00a7aON" : "\u00a7cOFF",
                        addon.isEnabled() ? "Turns off everything in " + addon.name() : addon.name() + " is off: nothing in it runs",
                        () -> { addon.setEnabled(!addon.isEnabled()); rebuildWidgets(); });
                    addTooltipped(x, y, bw - 44, 20, addon.name() + "...", font.plainSubstrByWidth(about, width - 10),
                        () -> minecraft.setScreen(new com.pvptweaks.addon.AddonSettingsScreen(this, addon)));
                }
                y += spacing;
            }
            if (!com.pvptweaks.addon.AddonManager.hudElements().isEmpty()) {
                y += 6;
                addTooltipped(x, y, bw, 20, "\u26ef Move Addon HUD...",
                    "Move and resize the HUD elements of every addon",
                    () -> minecraft.setScreen(new com.pvptweaks.addon.AddonHudScreen(this, null)));
                y += spacing;
            }
            this.contentHeight = y + (int)contentScroll;
        } else if (activeCategory.name.equals("Info")) {
            int lx = sidebarWidth + 25;
            int ly = 65 - (int)contentScroll;
            ly += 136;

            addTooltipped(lx, ly, 300, 20, "\u00a79GitHub: \u00a77github.com/viper-trick/pvp-tweaks",
                "Open the GitHub repository", () -> {
                try { net.minecraft.util.Util.getPlatform().openUri(new java.net.URI("https://github.com/viper-trick/pvp-tweaks")); } catch (Exception ignored) {}
            }); ly += 26;
            addTooltipped(lx, ly, 300, 20, "\u00a79Issues: \u00a77github.com/viper-trick/pvp-tweaks/issues",
                "Report bugs or request features", () -> {
                try { net.minecraft.util.Util.getPlatform().openUri(new java.net.URI("https://github.com/viper-trick/pvp-tweaks/issues")); } catch (Exception ignored) {}
            }); ly += 26;
            addTooltipped(lx, ly, 300, 20, "\u00a79Modrinth: \u00a77modrinth.com/mod/pvptweak",
                "View the mod on Modrinth", () -> {
                try { net.minecraft.util.Util.getPlatform().openUri(new java.net.URI("https://modrinth.com/mod/pvptweak")); } catch (Exception ignored) {}
            });

            this.contentHeight = 320; // where the contact lines below end
        }
    }

    private ModernButtonWidget addTooltipped(int x, int y, int w, int h, String label, String tip, Runnable action) {
        if (y < 40 || y > height) return null;
        var btn = addRenderableWidget(new ModernButtonWidget(x, y, w, h, Component.literal(label), action));
        tooltips.put(btn, tip);
        return btn;
    }

    /** The fire models are part of a resource pack, so another height needs a reload. */
    private void reloadFire() {
        if (!com.pvptweaks.resources.PvpTweaksDynamicPack.loadedFire.equals(PvpTweaksConfig.get().firePreset)) minecraft.reloadResourcePacks();
    }

    /** Sliders shrink with the window so both columns stay on screen. */
    private int sliderWidth() {
        return Math.min(155, Math.min(200, (this.width - sidebarWidth - 29) / 2) - 26);
    }

    private void addSlider(int x, int y, String label, double val, double min, double max, double defVal, java.util.function.Consumer<Double> setter, String tip, SliderPreview.Sample sample) {
        addSlider(x, y, sliderWidth(), label, val, min, max, defVal, setter, tip, sample);
    }

    private void addSlider(int x, int y, int w, String label, double val, double min, double max, double defVal, java.util.function.Consumer<Double> setter, String tip, SliderPreview.Sample sample) {
        if (y < 40 || y > height - 10) return;
        var slider = addRenderableWidget(new CustomSliderWidget(x, y, w, 20, label, val, min, max, true, setter));
        slider.sample = sample;
        tooltips.put(slider, tip);
        var resetBtn = addRenderableWidget(new ModernButtonWidget(x + w + 5, y, 20, 20, Component.literal("\u21ba"), () -> {
            setter.accept(defVal);
            refreshCategoryWidgets();
        }));
        tooltips.put(resetBtn, "Reset " + label + " to default (" + (int)defVal + "%)");
    }

    private void addTooltippedSlider(int x, int y, int w, String label, double val, double min, double max, boolean isInt, java.util.function.Consumer<Double> setter, String tip, SliderPreview.Sample sample) {
        if (y < 40 || y > height - 10) return;
        var slider = addRenderableWidget(new CustomSliderWidget(x, y, w, 20, label, val, min, max, isInt, setter));
        slider.sample = sample;
        tooltips.put(slider, tip);
    }

    private void addItemScaleSlider(int x, int y, String label, String key, PvpTweaksConfig cfg, java.util.function.Consumer<Double> setter, int currentVal, String tip) {
        if (y < 40 || y > height - 10) return;
        boolean linked = "custom".equals(cfg.itemScaleGlobalMode) && cfg.itemScaleGlobalLinked.contains(key);
        boolean forced = ("listed".equals(cfg.itemScaleGlobalMode) || linked
            || ("unlisted".equals(cfg.itemScaleGlobalMode) && "otherItems".equals(key)));
        int displayVal = forced ? cfg.itemScaleGlobalPct : currentVal;
        java.util.function.Consumer<Double> s = forced ? v -> {} : setter;
        CustomSliderWidget slider = new CustomSliderWidget(x, y, sliderWidth() - ("custom".equals(cfg.itemScaleGlobalMode) ? 23 : 0), 20, label, displayVal, 25, 300, true, s);
        slider.forced = forced;
        if (!forced) slider.sample = SliderPreview.group(key);
        addRenderableWidget(slider);
        tooltips.put(slider, forced ? "Currently controlled by Global slider" : tip);
        if ("custom".equals(cfg.itemScaleGlobalMode)) {
            var linkBtn = addRenderableWidget(new ModernButtonWidget(x + sliderWidth() - 19, y, 20, 20,
                Component.literal(linked ? "\u26a1" : "\u26aa"), () -> {
                if (linked) cfg.itemScaleGlobalLinked.remove(key);
                else cfg.itemScaleGlobalLinked.add(key);
                refreshCategoryWidgets();
            }));
            tooltips.put(linkBtn, linked ? "Unlink from Global" : "Link to Global");
            var resetBtn = addRenderableWidget(new ModernButtonWidget(x + sliderWidth() + 5, y, 20, 20, Component.literal("\u21ba"), () -> {
                setter.accept((double)100);
                refreshCategoryWidgets();
            }));
            tooltips.put(resetBtn, "Reset " + label + " to default (100%)");
        } else {
            var resetBtn = addRenderableWidget(new ModernButtonWidget(x + sliderWidth() + 5, y, 20, 20, Component.literal("\u21ba"), () -> {
                setter.accept((double)100);
                refreshCategoryWidgets();
            }));
            tooltips.put(resetBtn, "Reset " + label + " to default (100%)");
        }
    }

    private void promptExport(boolean cfg, boolean keys) { minecraft.setScreen(new ProfileNameScreen(this, null, name -> { try { String json = PvpTweaksProfiles.exportJson(name, cfg, keys); minecraft.keyboardHandler.setClipboard(json); if (minecraft.player != null) minecraft.player.displayClientMessage(Component.literal("\u00a7a[PVP Tweaks] Profile copied!"), false); } catch (Exception ignored) {} minecraft.execute(() -> minecraft.setScreen(new PvpTweaksHubScreen(parent, "Profiles"))); })); }
    private void handleImport(boolean cfg, boolean keys) { try { String json = minecraft.keyboardHandler.getClipboard(); boolean ok = PvpTweaksProfiles.importPackage(json, cfg, keys); if (minecraft.player != null) minecraft.player.displayClientMessage(Component.literal(ok ? "\u00a7a[PVP Tweaks] Imported successfully!" : "\u00a7c[PVP Tweaks] Import failed!"), false); if (ok) { fireChanged |= cfg; refreshCategoryWidgets(); } } catch (Exception ignored) {} }

    @Override
    public boolean keyPressed(KeyEvent input) {
        if (listeningForKeybind) {
            if (input.key() == GLFW.GLFW_KEY_ESCAPE) {
                com.pvptweaks.PvpTweaksClient.openMenuKeyBinding.setKey(com.mojang.blaze3d.platform.InputConstants.UNKNOWN);
            } else {
                com.pvptweaks.PvpTweaksClient.openMenuKeyBinding.setKey(com.mojang.blaze3d.platform.InputConstants.getKey(input));
            }
            net.minecraft.client.KeyMapping.resetMapping();
            minecraft.options.save();
            listeningForKeybind = false;
            refreshCategoryWidgets();
            return true;
        }
        return super.keyPressed(input);
    }

    @Override
    public boolean mouseReleased(net.minecraft.client.input.MouseButtonEvent click) {
        boolean handled = super.mouseReleased(click);
        if (refreshOnRelease) {
            refreshOnRelease = false;
            refreshCategoryWidgets();
        }
        return handled;
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double hx, double vy) {
        if (mx < sidebarWidth) {
            int totalH = categories.size() * 44;
            sidebarScroll = Mth.clamp(sidebarScroll - vy * 15, 0, Math.max(0, totalH - (height - 40)));
            return true;
        } else {
            contentScroll = Mth.clamp(contentScroll - vy * 15, 0, Math.max(0, contentHeight - height + 35));
            refreshCategoryWidgets();
            return true;
        }
    }

    @Override
    public void render(GuiGraphics context, int mouseX, int mouseY, float delta) {
        RenderUtils.drawGradientRect(context, 0, 0, this.width, this.height, UiPalette.GRADIENT_START, UiPalette.GRADIENT_END);
        RenderUtils.drawGradientRect(context, 0, 0, sidebarWidth, this.height, 0x50000000, 0x20000000);
        RenderUtils.drawOutline(context, sidebarWidth - 1, 0, 1, this.height, 1, UiPalette.BORDER);
        
        int startY = 40;
        context.enableScissor(0, 40, sidebarWidth, height);
        int y = startY - (int)sidebarScroll;
        for (Category cat : categories) {
            boolean hovered = mouseX < sidebarWidth && mouseY >= y && mouseY < y + 40;
            boolean selected = activeCategory == cat;
            int color = selected ? UiStyle.modernAccent() : (hovered ? UiPalette.TEXT_PRIMARY : UiPalette.TEXT_SECONDARY);
            if (!UiStyle.isModern()) {
                ModernButtonWidget.drawCategory(context, cat.name, cat.icon, 8, y, sidebarWidth - 16, 36, selected, mouseX, mouseY, delta);
                y += 44;
                continue;
            }
            if (selected) { RenderUtils.drawRoundedRect(context, 8, y, sidebarWidth - 16, 36, 6, (UiStyle.modernAccent() & 0x00FFFFFF) | 0x40000000); RenderUtils.drawRoundedOutline(context, 8, y, sidebarWidth - 16, 36, 6, 1, UiStyle.modernAccent()); }
            else if (hovered) RenderUtils.drawRoundedRect(context, 8, y, sidebarWidth - 16, 36, 6, 0x20FFFFFF);
            if (UiStyle.options.icons) context.drawCenteredString(font, cat.icon, sidebarWidth / 2, y + 6, color);
            context.drawCenteredString(font, cat.name, sidebarWidth / 2, y + (UiStyle.options.icons ? 20 : 14), color);
            y += 44;
        }
        context.disableScissor();

        // only as much of the title as fits next to the buttons
        int titleRoom = width - 142 - 6 - (sidebarWidth + 20);
        if (font.width("\u00a7lPVP TWEAKS") <= titleRoom)
            context.drawString(font, Component.literal("\u00a7lPVP TWEAKS"), sidebarWidth + 20, 18, UiStyle.highlight());
        if (font.width("\u00a7lPVP TWEAKS") + font.width(" / " + activeCategory.name.toUpperCase(java.util.Locale.ROOT)) <= titleRoom)
            context.drawString(font, Component.literal(" / " + activeCategory.name.toUpperCase(java.util.Locale.ROOT)), sidebarWidth + 20 + font.width("\u00a7lPVP TWEAKS"), 18, UiPalette.TEXT_SECONDARY);
        RenderUtils.drawOutline(context, sidebarWidth + 20, 32, width - sidebarWidth - 45, 1, 1, 0x30FFFFFF);
        
        if (activeCategory.name.equals("Info")) {
            int textX = sidebarWidth + 25;
            int iy = 65 - (int)contentScroll;
            int lh = 12;

            context.drawString(font, Component.literal("\u00a7l\u2139 ABOUT PVP TWEAKS"), textX, iy, UiStyle.highlight());
            iy += 22;

            context.drawString(font, Component.literal("\u00a77Version: \u00a7f" + com.pvptweaks.api.PvpTweaksApi.modVersion()), textX, iy, 0xFFAAAAAA);
            iy += lh + 2;
            context.drawString(font, Component.literal("\u00a77Author: \u00a7fviper-trick"), textX, iy, 0xFFAAAAAA);
            iy += lh + 2;

            context.drawString(font, Component.literal("\u00a7lDescription"), textX, iy, UiStyle.highlight());
            iy += 16;
            context.drawString(font, Component.literal("\u00a77A comprehensive PVP visual customization mod"), textX, iy, 0xFFAAAAAA);
            iy += lh;
            context.drawString(font, Component.literal("\u00a77for Minecraft 1.21+. Features item scaling, crosshair"), textX, iy, 0xFFAAAAAA);
            iy += lh;
            context.drawString(font, Component.literal("\u00a77editor, shield adjuster, CPS counter, durability HUD,"), textX, iy, 0xFFAAAAAA);
            iy += lh;
            context.drawString(font, Component.literal("\u00a77fire presets, fullbright, particle controls,"), textX, iy, 0xFFAAAAAA);
            iy += lh;
            context.drawString(font, Component.literal("\u00a77explosion sounds, zoom, and more."), textX, iy, 0xFFAAAAAA);
            iy += lh + 10;

            iy += 78;

            context.drawString(font, Component.literal("\u00a7lContact"), textX, iy, UiStyle.highlight());
            iy += 16;
            context.drawString(font, Component.literal("\u00a77Email: \u00a7fyag.fvt@gmail.com"), textX, iy, 0xFFAAAAAA);
            iy += lh + 2;
            context.drawString(font, Component.literal("\u00a77Discord: \u00a7fvipertrick"), textX, iy, 0xFFAAAAAA);
        }

        super.render(context, mouseX, mouseY, delta);

        if (presetApplied) {
            int line = appliedY;
            for (String text : PvpTweaksProfiles.competitiveSummary()) {
                if (line >= 40) context.drawString(font, Component.literal(text), appliedX, line, 0xFFDDDDDD);
                line += 12;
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

    private void renderTooltip(GuiGraphics ctx, String text, int mx, int my) {
        int tw = font.width(text);
        int tx = Math.max(3, Math.min(mx - tw / 2, width - tw - 3));
        int ty = Math.max(3, my - 22);
        RenderUtils.tooltip(ctx, tx, ty, tw);
        ctx.drawString(font, Component.literal(text), tx, ty, 0xFFFFFFFF);
    }

    @Override public boolean mouseClicked(MouseButtonEvent click, boolean doubled) {
        if (click.x() < sidebarWidth && click.y() >= 40) {
            int y = 40 - (int)sidebarScroll;
            for (Category cat : categories) {
                if (click.y() >= y && click.y() < y + 40) { 
                    activeCategory = cat; 
                    lastCategoryName = cat.name;
                    contentScroll = 0;
                    refreshCategoryWidgets(); 
                    return true; 
                }
                y += 44;
            }
        }
        return super.mouseClicked(click, doubled);
    }

    @Override
    public void onClose() {
        PvpTweaksConfig.save();
        if (fireChanged) {
            if (minecraft.levelRenderer != null) minecraft.levelRenderer.allChanged();
            reloadFire();
            fireChanged = false;
        }
        this.minecraft.setScreen(parent);
    }

    private static class Category { String name, icon; Category(String name, String icon) { this.name = name; this.icon = icon; } }
}
