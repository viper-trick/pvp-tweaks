package com.pvptweaks.gui;

import com.mojang.blaze3d.platform.InputConstants;
import com.pvptweaks.PvpTweaksClient;
import com.pvptweaks.addon.AddonEntry;
import com.pvptweaks.addon.AddonHudScreen;
import com.pvptweaks.addon.AddonManager;
import com.pvptweaks.addon.AddonSettingsScreen;
import com.pvptweaks.api.PvpTweaksApi;
import com.pvptweaks.config.PvpTweaksConfig;
import com.pvptweaks.config.PvpTweaksProfiles;
import com.pvptweaks.resources.PvpTweaksDynamicPack;
import java.net.URI;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;
import java.util.function.Supplier;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.util.Util;
import org.lwjgl.glfw.GLFW;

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
    private final IdentityHashMap<AbstractWidget, String> tooltips = new IdentityHashMap<>();

    public PvpTweaksHubScreen(Screen parent) { this(parent, lastCategoryName); }

    public PvpTweaksHubScreen(Screen parent, String initialCategory) {
        super(Component.literal("PVP Tweaks Hub"));
        this.parent = parent;

        categories.add(new Category("Home", "★"));
        categories.add(new Category("Item Sizes", "💠"));
        categories.add(new Category("Visuals", "👁"));
        categories.add(new Category("HUD", "📊"));
        categories.add(new Category("Sounds", "🔊"));

        categories.add(new Category("Profiles", "📁"));
        if (AddonManager.hasAddons()) categories.add(new Category("Addons", "✦"));
        categories.add(new Category("Info", "ℹ"));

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
    protected void init() { refreshCategoryWidgets(); }

    boolean overSidebar(double x) { return x < sidebarWidth; }

    private void refreshCategoryWidgets() {
        if (!activeCategory.name.equals("Home")) presetApplied = false;
        this.clearWidgets();
        UiStyle.accent = UiStyle.categoryColor(activeCategory.name);
        tooltips.clear();

        var uiBtn = addRenderableWidget(new ModernButtonWidget(this.width - 142, 12, 72, 20,
                Component.literal("UI: " + UiStyle.label()), () -> {
                    minecraft.setScreen(new UiSettingsScreen(this));
                }));
        tooltips.put(uiBtn, "UI settings: style, colors, background and layout");

        var doneBtn = addRenderableWidget(
                new ModernButtonWidget(this.width - 65, 12, 55, 20, Component.literal("Done"), this::onClose));
        tooltips.put(doneBtn, "Save configuration and close");

        switch (activeCategory.name) {
            case "Home" -> addHomeTab();
            case "Item Sizes" -> addItemSizesTab();
            case "Visuals" -> addVisualsTab();
            case "HUD" -> addHudTab();
            case "Sounds" -> addSoundsTab();
            case "Profiles" -> addProfilesTab();
            case "Addons" -> addAddonsTab();
            case "Info" -> addInfoTab();
        }
    }

    /** Where the rows of a tab start, moved by scrolling. */
    private int contentX() { return sidebarWidth + 25; }

    private int contentY() { return 65 - (int) contentScroll; }

    /** Short windows cannot fit roomy rows. */
    private int rowSpacing() {
        return height < 360 ? 26 : UiStyle.spacing();
    }

    private int columnWidth() { return Math.min(200, (width - contentX() - 4) / 2); }

    private int buttonWidth() { return Math.min(180, columnWidth() - 4); }

    private void addHomeTab() {
        int x = contentX();
        int y = contentY() + 10;
        int spacing = rowSpacing();
        int bw = buttonWidth();

        addTooltipped(x, y, bw, 20, presetApplied ? "§a✔ Applied" : "§c⚔ Apply Competitive Preset",
                "Made for crystal PvP: clear view, quiet explosions, useful HUDs", () -> {
                    PvpTweaksProfiles.applyCompetitive();
                    presetApplied = true;
                    fireChanged = true;
                    refreshCategoryWidgets();
                });
        y += spacing;

        String keyName = PvpTweaksClient.openMenuKeyBinding.getTranslatedKeyMessage().getString();
        Component btnText = listeningForKeybind ? Component.literal("> §e???§r <")
                : Component.literal("Menu Key: " + keyName);
        String keyTip = listeningForKeybind ? "Press a key to bind, Escape to unbind"
                : "Click to rebind the menu key";
        var keyBtn = addRenderableWidget(new ModernButtonWidget(x, y, bw, 20, btnText, () -> {
            listeningForKeybind = true;
            refreshCategoryWidgets();
        }));
        tooltips.put(keyBtn, keyTip);
        y += spacing;

        addTooltipped(x, y, bw, 20, "↺ Reset to Vanilla",
                "Restore all vanilla Minecraft defaults", () -> {
                    PvpTweaksProfiles.applyVanilla();
                    presetApplied = false;
                    fireChanged = true;
                    refreshCategoryWidgets();
                });
        y += spacing;
        String profile = PvpTweaksProfiles.current();
        var profileBtn = addTooltipped(x, y, bw, 20, "⛯ Reset to Saved Profile",
                profile == null ? "Save or load a profile first, in the Profiles tab"
                        : "Go back to your profile: " + profile,
                () -> {
                    if (PvpTweaksProfiles.load(profile)) {
                        fireChanged = true;
                        presetApplied = false;
                    }
                    refreshCategoryWidgets();
                });
        if (profileBtn != null) profileBtn.active = profile != null;
        if (presetApplied) {
            int textWidth = 0;
            for (String line : PvpTweaksProfiles.competitiveSummary())
                textWidth = Math.max(textWidth, font.width(line));
            boolean beside = x + bw + 16 + textWidth <= this.width - 4;
            appliedX = beside ? x + bw + 16 : x;
            appliedY = beside ? contentY() + 10 : y + 28;
            if (!beside) y = appliedY + 12 * PvpTweaksProfiles.competitiveSummary().size();
        }
        contentHeight = y + (int) contentScroll;
    }

    private void addItemSizesTab() {
        PvpTweaksConfig cfg = PvpTweaksConfig.get();
        int x = contentX();
        int y = contentY();
        int spacing = rowSpacing();
        int colWidth = columnWidth();
        int bw = buttonWidth();

        int x1 = x;
        int x2 = x + colWidth;

        y += 5;

        String[] modes = {"listed", "unlisted", "custom", "off"};
        String[] modeLabels = {"§eListed", "§eUnlisted", "§eCustom", "§7Off"};
        int modeIdx = Arrays.asList(modes).indexOf(cfg.itemScaleGlobalMode);
        if (modeIdx < 0) modeIdx = 3;
        final int fModeIdx = modeIdx;

        addSliderWithoutReset(x1, y, sliderWidth(), "Global", cfg.itemScaleGlobalPct, 25, 300, true,
                v -> {
                    cfg.itemScaleGlobalPct = v.intValue();
                    refreshOnRelease = true;
                },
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

        addItemScaleSlider(x1, y, "Sword", "sword", cfg, v -> cfg.swordScalePct = v.intValue(), cfg.swordScalePct,
                "Scale for swords (25-300%)");
        y += spacing;
        addItemScaleSlider(x1, y, "Axe", "axe", cfg, v -> cfg.axeScalePct = v.intValue(), cfg.axeScalePct,
                "Scale for axes (25-300%)");
        y += spacing;
        addItemScaleSlider(x1, y, "Mace", "mace", cfg, v -> cfg.maceScalePct = v.intValue(), cfg.maceScalePct,
                "Scale for mace (25-300%)");
        y += spacing;
        addItemScaleSlider(x1, y, "Trident", "trident", cfg, v -> cfg.tridentScalePct = v.intValue(),
                cfg.tridentScalePct, "Scale for tridents (25-300%)");
        y += spacing;
        addItemScaleSlider(x1, y, "Shield", "shield", cfg, v -> cfg.shieldScalePct = v.intValue(),
                cfg.shieldScalePct, "Scale for shields (25-300%)");
        y += spacing;
        addItemScaleSlider(x1, y, "Armor", "armor", cfg, v -> cfg.armorScalePct = v.intValue(), cfg.armorScalePct,
                "Scale for armor pieces (25-300%)");
        y += spacing;
        int leftColEndItems = y;
        addTooltipped(x1, y, bw, 20, "🔍 Search Items...",
                "Search and customize scale for individual items", () -> {
                    PvpTweaksConfig.save();
                    minecraft.setScreen(new ItemSearchScreen(this, false));
                });

        y = firstItemRow;
        addItemScaleSlider(x2, y, "Bow", "bow", cfg, v -> cfg.bowScalePct = v.intValue(), cfg.bowScalePct,
                "Scale for bows (25-300%)");
        y += spacing;
        addItemScaleSlider(x2, y, "Crossbow", "crossbow", cfg, v -> cfg.crossbowScalePct = v.intValue(),
                cfg.crossbowScalePct, "Scale for crossbows (25-300%)");
        y += spacing;
        addItemScaleSlider(x2, y, "Totem", "totem", cfg, v -> cfg.totemScalePct = v.intValue(), cfg.totemScalePct,
                "Scale for totems (25-300%)");
        y += spacing;
        addItemScaleSlider(x2, y, "G-Apple", "goldenApple", cfg, v -> cfg.goldenAppleScalePct = v.intValue(),
                cfg.goldenAppleScalePct, "Scale for golden apples (25-300%)");
        y += spacing;
        addItemScaleSlider(x2, y, "Anchor", "anchor", cfg, v -> cfg.anchorScalePct = v.intValue(),
                cfg.anchorScalePct, "Scale for respawn anchors (25-300%)");
        y += spacing;
        addItemScaleSlider(x2, y, "Misc Items", "otherItems", cfg, v -> cfg.otherItemScalePct = v.intValue(),
                cfg.otherItemScalePct, "Scale for all other items (25-300%)");
        y += spacing;

        List<String> customs = new ArrayList<>(cfg.customItemScales.keySet());
        for (String id : customs) {
            String label = id.contains(":") ? id.substring(id.lastIndexOf(':') + 1) : id;
            addSlider(x2, y, sliderWidth() - 23, label, cfg.customItemScales.get(id), 25, 300, 100,
                    v -> cfg.customItemScales.put(id, v.intValue()), "Custom item scale (25-300%)",
                    SliderPreview.item(id));
            var delBtn = addRenderableWidget(
                    new ModernButtonWidget(x2 + sliderWidth() + 5, y, 20, 20, Component.literal("✖"), () -> {
                        cfg.customItemScales.remove(id);
                        refreshCategoryWidgets();
                    }));
            if (y < 40 || y > height - 10) removeWidget(delBtn);
            tooltips.put(delBtn, "Remove this custom item entry");
            y += spacing;
        }
        contentHeight = Math.max(leftColEndItems, y) + (int) contentScroll;
    }

    private void addVisualsTab() {
        PvpTweaksConfig cfg = PvpTweaksConfig.get();
        int x = contentX();
        int y = contentY();
        int spacing = rowSpacing();
        int colWidth = columnWidth();
        int bw = buttonWidth();

        int x1 = x;
        int x2 = x + colWidth;
        int startY = y;

        y += 5;
        if (y >= 40 && y <= height - 10) {
            String[] heights = {"vanilla", "mid", "low", "flat", "none"};
            var heightSlider = addRenderableWidget(new CustomSliderWidget(x1, y, bw, 20, "Fire Block Height",
                    Math.max(0, Arrays.asList(heights).indexOf(cfg.firePreset)), 0, 4, true, v -> {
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
            addTooltipped(x1, y, bw, 20, "§aSave Fire",
                    "Apply fire changes immediately", () -> {
                        PvpTweaksConfig.save();
                        if (minecraft.levelRenderer != null) minecraft.levelRenderer.allChanged();
                        reloadFire();
                        fireChanged = false;
                        refreshCategoryWidgets();
                    });
            y += spacing;
        }
        addSlider(x1, y, "Fire Overlay", cfg.fireOverlayScalePct, 0, 200, 100,
                v -> cfg.fireOverlayScalePct = v.intValue(), "Scale of the fire overlay effect (0-200%)",
                SliderPreview.fireOverlay());
        y += spacing;
        addLink(x1, y, bw, "💡 Fullbright...", "Open fullbright and gamma settings screen",
                () -> new FullbrightScreen(this));
        y += spacing;
        addTooltipped(x1, y, bw, 20, "Pumpkin Blur: " + (cfg.disablePumpkinBlur ? "HIDDEN" : "SHOWN"),
                "Toggle pumpkin overlay effect", () -> {
                    cfg.disablePumpkinBlur = !cfg.disablePumpkinBlur;
                    refreshCategoryWidgets();
                });
        y += spacing;
        addLink(x1, y, bw, "✨ Particles...", "Configure particle effects (crit, totem, crystal, explosions)",
                () -> new ParticlesScreen(this));
        y += spacing;
        addLink(x1, y, bw, "❖ Shield Adjuster...", "Configure shield rendering and position",
                () -> new ShieldConfigScreen(this));
        y += spacing;
        addLink(x1, y, bw, "🔎 Zoom Settings...", "Configure zoom controls and speed", () -> new ZoomScreen(this));
        int leftColEndVisuals = y;

        y = startY + 5;
        addSlider(x2, y, "Totem Anim Size", cfg.totemPopAnimScalePct, 0, 200, 100,
                v -> cfg.totemPopAnimScalePct = v.intValue(), "Size of totem pop animation (0-200%)",
                SliderPreview.totemAnimation());
        y += spacing;
        addSlider(x2, y, "Crystal Entity Size", cfg.endCrystalScalePct, 25, 300, 100,
                v -> cfg.endCrystalScalePct = v.intValue(), "Scale of end crystal entities (25-300%)",
                SliderPreview.crystal());
        y += spacing;
        addLink(x2, y, bw, "⚒ Mace Glint...", "A glint color of their own for Density and Breach maces",
                () -> new AddonSettingsScreen(this, AddonManager.maceGlintPage()));
        y += spacing;
        contentHeight = Math.max(leftColEndVisuals, y) + (int) contentScroll;
    }

    private void addHudTab() {
        PvpTweaksConfig cfg = PvpTweaksConfig.get();
        int x = contentX();
        int y = contentY() + 10;
        int spacing = rowSpacing();
        int bw = buttonWidth();

        addLink(x, y, bw, "☰ All HUDs...", "See every HUD on the screen: move, resize, turn on or off",
                () -> new AllHudsScreen(this));
        y += spacing;
        addLink(x, y, bw, "⚡ CPS...", "Open CPS HUD settings", () -> new CpsScreen(this));
        y += spacing;
        addLink(x, y, bw, "⌨ Keystrokes...", "Your movement keys and mouse buttons on the screen",
                () -> new AddonSettingsScreen(this, AddonManager.keystrokesPage()));
        y += spacing;
        addLink(x, y, bw, "⚔ Lunge Counter...", "Show how many spear lunges your hunger still allows",
                () -> new LungeScreen(this));
        y += spacing;
        addLink(x, y, bw, "❤ Durability HUD...", "Open durability HUD settings", () -> new DurabilityScreen(this));
        y += spacing;
        addLink(x, y, bw, "▦ Inventory HUD...", "Your inventory on the screen, with a warning when totems run low",
                () -> new AddonSettingsScreen(this, AddonManager.inventoryPage()));
        y += spacing;
        addLink(x, y, bw, "⚗ Potion HUD...", "Your potion effects and how long they last",
                () -> new AddonSettingsScreen(this, AddonManager.potionPage()));
        y += spacing;
        addLink(x, y, bw, "⚔ Fight HUD...", "Reach, combo and a summary after each fight",
                () -> new AddonSettingsScreen(this, AddonManager.fightPage()));
        y += spacing;
        addLink(x, y, bw, "🔍 Item Background...", "Configure item background rendering in inventory",
                () -> new ItemBackgroundScreen(this));
        y += spacing;
        addLink(x, y, bw, "✜ Crosshair...", "Open crosshair customization screen",
                () -> new CrosshairAdjusterScreen(this));
        y += spacing;
        String[] lbModes = {"keybinds", "numbers", "off"};
        String[] lbLabels = {"§eKeybinds", "§eNumbers", "§7Off"};
        int lbIdx = Arrays.asList(lbModes).indexOf(cfg.hotbarSlotLabelMode);
        if (lbIdx < 0) lbIdx = 2;
        final int fLbIdx = lbIdx;
        addTooltipped(x, y, bw, 20, "Slot Labels: " + lbLabels[fLbIdx],
                "Toggle hotbar slot label display mode", () -> {
                    int next = (fLbIdx + 1) % 3;
                    cfg.hotbarSlotLabelMode = lbModes[next];
                    refreshCategoryWidgets();
                });
        contentHeight = y + (int) contentScroll;
    }

    private void addSoundsTab() {
        int x = contentX();
        int y = contentY() + 10;
        int spacing = rowSpacing();

        addLink(x, y, 200, "💥 Explosions...", "Volume and sound of crystals, anchors, TNT and other explosions",
                () -> new SoundSubCategoryScreen(this, "Explosions"));
        y += spacing;
        addLink(x, y, 200, "⚔ Combat...", "Volume and sound of hits, totem pops, shields and low durability",
                () -> new SoundSubCategoryScreen(this, "Combat"));
        y += spacing;
        addLink(x, y, 200, "🎵 Custom...", "Add and configure custom sounds for any game event",
                () -> new SoundSubCategoryScreen(this, "Custom"));
        contentHeight = y + (int) contentScroll;
    }

    private void addProfilesTab() {
        int x = contentX();
        int y = contentY() + 10;
        int spacing = rowSpacing();
        int colWidth = columnWidth();
        int bw = buttonWidth();

        addTooltipped(x, y, Math.min(160, bw), 20, "§a+ Create Profile",
                "Save current settings as a new profile",
                () -> minecraft.setScreen(new ProfileNameScreen(this, null, name -> {
                    PvpTweaksProfiles.save(name);
                    minecraft.execute(() -> minecraft.setScreen(new PvpTweaksHubScreen(parent, "Profiles")));
                })));
        y += spacing;
        List<String> profiles = PvpTweaksProfiles.list();
        for (String p : profiles) {
            final String pn = p;
            var loadBtn = addRenderableWidget(new ModernButtonWidget(x, y, 120, 20, Component.literal(pn), () -> {
                if (PvpTweaksProfiles.load(pn)) {
                    fireChanged = true;
                    refreshCategoryWidgets();
                }
            }));
            tooltips.put(loadBtn, "Load this profile");
            var delBtn = addRenderableWidget(
                    new ModernButtonWidget(x + 125, y, 35, 20, Component.literal("§c✖"), () -> {
                        PvpTweaksProfiles.delete(pn);
                        refreshCategoryWidgets();
                    }));
            tooltips.put(delBtn, "Delete this profile");
            if (y < 40 || y > height - 25) {
                removeWidget(loadBtn);
                removeWidget(delBtn);
            }
            y += spacing;
        }

        contentHeight = y + (int) contentScroll;
        int x2 = x + colWidth;
        int y2 = contentY() + 10;
        addTooltipped(x2, y2, Math.min(160, bw), 20, "📤 Export Mod Settings",
                "Export mod settings as a shareable string", () -> promptExport(true, false));
        y2 += spacing;
        addTooltipped(x2, y2, Math.min(160, bw), 20, "📥 Import Mod Settings",
                "Import mod settings from clipboard", () -> handleImport(true, false));
        y2 += (int) (spacing * 1.5);
        addTooltipped(x2, y2, Math.min(160, bw), 20, "📤 Export Keybinds",
                "Export keybindings as a shareable string", () -> promptExport(false, true));
        y2 += spacing;
        addTooltipped(x2, y2, Math.min(160, bw), 20, "📥 Import Keybinds",
                "Import keybindings from clipboard", () -> handleImport(false, true));
        y2 += (int) (spacing * 1.5);
        addTooltipped(x2, y2, Math.min(160, bw), 20, "📁 Profiles Folder",
                "Open the profiles folder in file manager", () -> {
                    try {
                        Util.getPlatform().openFile(PvpTweaksProfiles.PROFILES_DIR.toFile());
                    } catch (Exception ignored) {}
                });
        contentHeight = Math.max(contentHeight, y2 + 20 + (int) contentScroll);
    }

    private void addAddonsTab() {
        int x = contentX();
        int y = contentY() + 10;
        int spacing = rowSpacing();
        int bw = buttonWidth();

        for (AddonEntry addon : AddonManager.addons()) {
            if (addon.error() != null) {
                addTooltipped(x, y, bw, 20, "§c" + addon.name() + " (failed to load)",
                        font.plainSubstrByWidth(addon.error(), width - 10), () -> {});
            } else {
                String about = addon.descriptionText().isBlank() ? "Settings of " + addon.name()
                        : addon.descriptionText();
                addTooltipped(x + bw - 40, y, 40, 20, addon.isEnabled() ? "§aON" : "§cOFF",
                        addon.isEnabled() ? "Turns off everything in " + addon.name()
                                : addon.name() + " is off: nothing in it runs",
                        () -> {
                            addon.setEnabled(!addon.isEnabled());
                            rebuildWidgets();
                        });
                addLink(x, y, bw - 44, addon.name() + "...", font.plainSubstrByWidth(about, width - 10),
                        () -> new AddonSettingsScreen(this, addon));
            }
            y += spacing;
        }
        if (!AddonManager.hudElements().isEmpty()) {
            y += 6;
            addLink(x, y, bw, "⛯ Move Addon HUD...", "Move and resize the HUD elements of every addon",
                    () -> new AddonHudScreen(this, null));
            y += spacing;
        }
        contentHeight = y + (int) contentScroll;
    }

    private void addInfoTab() {
        int x = contentX();
        int y = contentY() + 136;

        addTooltipped(x, y, 300, 20, "§9GitHub: §7github.com/viper-trick/pvp-tweaks",
                "Open the GitHub repository", () -> {
                    try {
                        Util.getPlatform().openUri(new URI("https://github.com/viper-trick/pvp-tweaks"));
                    } catch (Exception ignored) {}
                });
        y += 26;
        addTooltipped(x, y, 300, 20, "§9Issues: §7github.com/viper-trick/pvp-tweaks/issues",
                "Report bugs or request features", () -> {
                    try {
                        Util.getPlatform().openUri(new URI("https://github.com/viper-trick/pvp-tweaks/issues"));
                    } catch (Exception ignored) {}
                });
        y += 26;
        addTooltipped(x, y, 300, 20, "§9Modrinth: §7modrinth.com/mod/pvptweak",
                "View the mod on Modrinth", () -> {
                    try {
                        Util.getPlatform().openUri(new URI("https://modrinth.com/mod/pvptweak"));
                    } catch (Exception ignored) {}
                });

        contentHeight = 320; // where the text of drawInfo ends
    }

    private ModernButtonWidget addTooltipped(int x, int y, int w, int h, String label, String tip, Runnable action) {
        if (y < 40 || y > height) return null;
        var btn = addRenderableWidget(new ModernButtonWidget(x, y, w, h, Component.literal(label), action));
        tooltips.put(btn, tip);
        return btn;
    }

    /** A button that opens another screen. */
    private void addLink(int x, int y, int w, String label, String tip, Supplier<Screen> screen) {
        addTooltipped(x, y, w, 20, label, tip, () -> minecraft.setScreen(screen.get()));
    }

    /** The fire models are part of a resource pack, so another height needs a reload. */
    private void reloadFire() {
        if (!PvpTweaksDynamicPack.loadedFire.equals(PvpTweaksConfig.get().firePreset)) minecraft.reloadResourcePacks();
    }

    /** Sliders shrink with the window so both columns stay on screen. */
    private int sliderWidth() {
        return Math.min(155, Math.min(200, (this.width - sidebarWidth - 29) / 2) - 26);
    }

    private void addSlider(int x, int y, String label, double val, double min, double max, double defVal,
            Consumer<Double> setter, String tip, SliderPreview.Sample sample) {
        addSlider(x, y, sliderWidth(), label, val, min, max, defVal, setter, tip, sample);
    }

    private void addSlider(int x, int y, int w, String label, double val, double min, double max, double defVal,
            Consumer<Double> setter, String tip, SliderPreview.Sample sample) {
        if (y < 40 || y > height - 10) return;
        var slider = addRenderableWidget(new CustomSliderWidget(x, y, w, 20, label, val, min, max, true, setter));
        slider.sample = sample;
        tooltips.put(slider, tip);
        var resetBtn = addRenderableWidget(new ModernButtonWidget(x + w + 5, y, 20, 20, Component.literal("↺"), () -> {
            setter.accept(defVal);
            refreshCategoryWidgets();
        }));
        tooltips.put(resetBtn, "Reset " + label + " to default (" + (int) defVal + "%)");
    }

    private void addSliderWithoutReset(int x, int y, int w, String label, double val, double min, double max,
            boolean isInt, Consumer<Double> setter, String tip, SliderPreview.Sample sample) {
        if (y < 40 || y > height - 10) return;
        var slider = addRenderableWidget(new CustomSliderWidget(x, y, w, 20, label, val, min, max, isInt, setter));
        slider.sample = sample;
        tooltips.put(slider, tip);
    }

    private void addItemScaleSlider(int x, int y, String label, String key, PvpTweaksConfig cfg,
            Consumer<Double> setter, int currentVal, String tip) {
        if (y < 40 || y > height - 10) return;
        boolean linked = "custom".equals(cfg.itemScaleGlobalMode) && cfg.itemScaleGlobalLinked.contains(key);
        boolean forced = ("listed".equals(cfg.itemScaleGlobalMode) || linked
                || ("unlisted".equals(cfg.itemScaleGlobalMode) && "otherItems".equals(key)));
        int displayVal = forced ? cfg.itemScaleGlobalPct : currentVal;
        Consumer<Double> s = forced ? v -> {} : setter;
        CustomSliderWidget slider = new CustomSliderWidget(x, y,
                sliderWidth() - ("custom".equals(cfg.itemScaleGlobalMode) ? 23 : 0), 20, label, displayVal, 25, 300,
                true, s);
        slider.forced = forced;
        if (!forced) slider.sample = SliderPreview.group(key);
        addRenderableWidget(slider);
        tooltips.put(slider, forced ? "Currently controlled by Global slider" : tip);
        if ("custom".equals(cfg.itemScaleGlobalMode)) {
            var linkBtn = addRenderableWidget(new ModernButtonWidget(x + sliderWidth() - 19, y, 20, 20,
                    Component.literal(linked ? "⚡" : "⚪"), () -> {
                        if (linked) cfg.itemScaleGlobalLinked.remove(key);
                        else cfg.itemScaleGlobalLinked.add(key);
                        refreshCategoryWidgets();
                    }));
            tooltips.put(linkBtn, linked ? "Unlink from Global" : "Link to Global");
        }
        var resetBtn = addRenderableWidget(
                new ModernButtonWidget(x + sliderWidth() + 5, y, 20, 20, Component.literal("↺"), () -> {
                    setter.accept((double) 100);
                    refreshCategoryWidgets();
                }));
        tooltips.put(resetBtn, "Reset " + label + " to default (100%)");
    }

    private void promptExport(boolean cfg, boolean keys) {
        minecraft.setScreen(new ProfileNameScreen(this, null, name -> {
            try {
                String json = PvpTweaksProfiles.exportJson(name, cfg, keys);
                minecraft.keyboardHandler.setClipboard(json);
                if (minecraft.player != null)
                    minecraft.player.displayClientMessage(Component.literal("§a[PVP Tweaks] Profile copied!"), false);
            } catch (Exception ignored) {}
            minecraft.execute(() -> minecraft.setScreen(new PvpTweaksHubScreen(parent, "Profiles")));
        }));
    }

    private void handleImport(boolean cfg, boolean keys) {
        try {
            String json = minecraft.keyboardHandler.getClipboard();
            boolean ok = PvpTweaksProfiles.importPackage(json, cfg, keys);
            if (minecraft.player != null) minecraft.player.displayClientMessage(
                    Component.literal(ok ? "§a[PVP Tweaks] Imported successfully!" : "§c[PVP Tweaks] Import failed!"),
                    false);
            if (ok) {
                fireChanged |= cfg;
                refreshCategoryWidgets();
            }
        } catch (Exception ignored) {}
    }

    @Override
    public boolean keyPressed(KeyEvent input) {
        if (listeningForKeybind) {
            if (input.key() == GLFW.GLFW_KEY_ESCAPE) {
                PvpTweaksClient.openMenuKeyBinding.setKey(InputConstants.UNKNOWN);
            } else {
                PvpTweaksClient.openMenuKeyBinding.setKey(InputConstants.getKey(input));
            }
            KeyMapping.resetMapping();
            minecraft.options.save();
            listeningForKeybind = false;
            refreshCategoryWidgets();
            return true;
        }
        return super.keyPressed(input);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent click) {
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
        RenderUtils.drawGradientRect(context, 0, 0, this.width, this.height, UiPalette.GRADIENT_START,
                UiPalette.GRADIENT_END);
        RenderUtils.drawGradientRect(context, 0, 0, sidebarWidth, this.height, 0x50000000, 0x20000000);
        RenderUtils.drawOutline(context, sidebarWidth - 1, 0, 1, this.height, 1, UiPalette.BORDER);

        drawSidebar(context, mouseX, mouseY, delta);
        drawTitle(context);
        if (activeCategory.name.equals("Info")) drawInfo(context);

        super.render(context, mouseX, mouseY, delta);

        if (presetApplied) drawPresetSummary(context);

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

    private void drawSidebar(GuiGraphics context, int mouseX, int mouseY, float delta) {
        context.enableScissor(0, 40, sidebarWidth, height);
        int y = 40 - (int) sidebarScroll;
        for (Category cat : categories) {
            boolean hovered = mouseX < sidebarWidth && mouseY >= y && mouseY < y + 40;
            boolean selected = activeCategory == cat;
            int color = selected ? UiStyle.modernAccent()
                    : (hovered ? UiPalette.TEXT_PRIMARY : UiPalette.TEXT_SECONDARY);
            if (!UiStyle.isModern()) {
                ModernButtonWidget.drawCategory(context, cat.name, cat.icon, 8, y, sidebarWidth - 16, 36, selected,
                        mouseX, mouseY, delta);
                y += 44;
                continue;
            }
            if (selected) {
                RenderUtils.drawRoundedRect(context, 8, y, sidebarWidth - 16, 36, 6,
                        (UiStyle.modernAccent() & 0x00FFFFFF) | 0x40000000);
                RenderUtils.drawRoundedOutline(context, 8, y, sidebarWidth - 16, 36, 6, 1, UiStyle.modernAccent());
            } else if (hovered) RenderUtils.drawRoundedRect(context, 8, y, sidebarWidth - 16, 36, 6, 0x20FFFFFF);
            if (UiStyle.options.icons) context.drawCenteredString(font, cat.icon, sidebarWidth / 2, y + 6, color);
            context.drawCenteredString(font, cat.name, sidebarWidth / 2, y + (UiStyle.options.icons ? 20 : 14), color);
            y += 44;
        }
        context.disableScissor();
    }

    private void drawTitle(GuiGraphics context) {
        // only as much of the title as fits next to the buttons
        int titleRoom = width - 142 - 6 - (sidebarWidth + 20);
        if (font.width("§lPVP TWEAKS") <= titleRoom)
            context.drawString(font, Component.literal("§lPVP TWEAKS"), sidebarWidth + 20, 18, UiStyle.highlight());
        if (font.width("§lPVP TWEAKS") + font.width(" / " + activeCategory.name.toUpperCase(Locale.ROOT)) <= titleRoom)
            context.drawString(font, Component.literal(" / " + activeCategory.name.toUpperCase(Locale.ROOT)),
                    sidebarWidth + 20 + font.width("§lPVP TWEAKS"), 18, UiPalette.TEXT_SECONDARY);
        RenderUtils.drawOutline(context, sidebarWidth + 20, 32, width - sidebarWidth - 45, 1, 1, 0x30FFFFFF);
    }

    private void drawInfo(GuiGraphics context) {
        int textX = sidebarWidth + 25;
        int iy = 65 - (int) contentScroll;
        int lh = 12;

        context.drawString(font, Component.literal("§lℹ ABOUT PVP TWEAKS"), textX, iy, UiStyle.highlight());
        iy += 22;

        context.drawString(font, Component.literal("§7Version: §f" + PvpTweaksApi.modVersion()), textX, iy,
                0xFFAAAAAA);
        iy += lh + 2;
        context.drawString(font, Component.literal("§7Author: §fviper-trick"), textX, iy, 0xFFAAAAAA);
        iy += lh + 2;

        context.drawString(font, Component.literal("§lDescription"), textX, iy, UiStyle.highlight());
        iy += 16;
        context.drawString(font, Component.literal("§7A comprehensive PVP visual customization mod"), textX, iy,
                0xFFAAAAAA);
        iy += lh;
        context.drawString(font, Component.literal("§7for Minecraft 1.21+. Features item scaling, crosshair"),
                textX, iy, 0xFFAAAAAA);
        iy += lh;
        context.drawString(font, Component.literal("§7editor, shield adjuster, CPS counter, durability HUD,"),
                textX, iy, 0xFFAAAAAA);
        iy += lh;
        context.drawString(font, Component.literal("§7fire presets, fullbright, particle controls,"), textX, iy,
                0xFFAAAAAA);
        iy += lh;
        context.drawString(font, Component.literal("§7explosion sounds, zoom, and more."), textX, iy, 0xFFAAAAAA);
        iy += lh + 10;
        iy += 78; // the link buttons of addInfoTab

        context.drawString(font, Component.literal("§lContact"), textX, iy, UiStyle.highlight());
        iy += 16;
        context.drawString(font, Component.literal("§7Email: §fyag.fvt@gmail.com"), textX, iy, 0xFFAAAAAA);
        iy += lh + 2;
        context.drawString(font, Component.literal("§7Discord: §fvipertrick"), textX, iy, 0xFFAAAAAA);
    }

    /** What the competitive preset changed, next to its button. */
    private void drawPresetSummary(GuiGraphics context) {
        int line = appliedY;
        for (String text : PvpTweaksProfiles.competitiveSummary()) {
            if (line >= 40) context.drawString(font, Component.literal(text), appliedX, line, 0xFFDDDDDD);
            line += 12;
        }
    }

    private void renderTooltip(GuiGraphics ctx, String text, int mx, int my) {
        int tw = font.width(text);
        int tx = Math.max(3, Math.min(mx - tw / 2, width - tw - 3));
        int ty = Math.max(3, my - 22);
        RenderUtils.tooltip(ctx, tx, ty, tw);
        ctx.drawString(font, Component.literal(text), tx, ty, 0xFFFFFFFF);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent click, boolean doubled) {
        if (click.x() < sidebarWidth && click.y() >= 40) {
            int y = 40 - (int) sidebarScroll;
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

    private static class Category {
        String name, icon;

        Category(String name, String icon) {
            this.name = name;
            this.icon = icon;
        }
    }
}
