package com.pvptweaks.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.pvptweaks.PvpTweaksMod;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.KeyMapping;
import com.mojang.blaze3d.platform.InputConstants;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Manages named profiles - snapshots of the full PvpTweaksConfig and Minecraft Keybinds.
 * Each profile is stored as a separate JSON file in:
 *   config/pvptweaks/profiles/<name>.json
 */
public class PvpTweaksProfiles {

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    public static final Path PROFILES_DIR = FabricLoader.getInstance()
            .getConfigDir().resolve("pvptweaks/profiles");

    /** Data structure for sharing and saving profiles. */
    public static class ExportPackage {
        public String name;
        public PvpTweaksConfig config;
        public Map<String, String> keybinds;

        public ExportPackage() {}
        public ExportPackage(String name, PvpTweaksConfig config, Map<String, String> keybinds) {
            this.name = name;
            this.config = config;
            this.keybinds = keybinds;
        }
    }

    /** Capture all current game keybinds, including hotbar slots and mod keys. */
    public static Map<String, String> getCurrentKeybinds() {
        Map<String, String> keys = new HashMap<>();
        Minecraft mc = Minecraft.getInstance();
        if (mc == null) return keys;
        for (KeyMapping kb : mc.options.keyMappings) {
            keys.put(kb.getName(), kb.saveString());
        }
        return keys;
    }

    /** Apply keybinds to Minecraft options. */
    public static void applyKeybinds(Map<String, String> keybinds) {
        if (keybinds == null || keybinds.isEmpty()) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc == null) return;
        for (KeyMapping kb : mc.options.keyMappings) {
            String bound = keybinds.get(kb.getName());
            if (bound == null) continue;
            try {
                kb.setKey(InputConstants.getKey(bound));
            } catch (IllegalArgumentException ignored) {} // unknown key name in a shared string
        }
        KeyMapping.resetMapping();
        mc.options.save();
    }

    /** Save the current config and keybinds as a named profile, which becomes the current one. */
    public static boolean save(String name) {
        if (!write(name)) return false;
        PvpTweaksConfig.get().lastSettingsProfile = name;
        PvpTweaksConfig.save();
        return true;
    }

    /** The profile that was saved or loaded last, or null if there is none or it was deleted. */
    public static String current() {
        String name = PvpTweaksConfig.get().lastSettingsProfile;
        if (name == null || name.isBlank()) return null;
        return Files.exists(PROFILES_DIR.resolve(safeName(name) + ".json")) ? name : null;
    }

    private static boolean write(String name) {
        if (name == null || name.isBlank()) return false;
        String safe = safeName(name);
        try {
            Files.createDirectories(PROFILES_DIR);
            Path file = PROFILES_DIR.resolve(safe + ".json");
            
            ExportPackage pkg = new ExportPackage(name, PvpTweaksConfig.get(), getCurrentKeybinds());
            
            try (Writer w = Files.newBufferedWriter(file)) {
                GSON.toJson(pkg, w);
            }
            PvpTweaksMod.LOGGER.info("[PVP Tweaks] Profile saved: {}", safe);
            return true;
        } catch (IOException e) {
            PvpTweaksMod.LOGGER.error("[PVP Tweaks] Profile save failed: {}", e.getMessage());
            return false;
        }
    }

    /** Reads a profile or a shared string. The oldest profiles are only the settings, without a package around them. */
    private static ExportPackage parse(String json, boolean maybeOld) {
        com.google.gson.JsonObject root = com.google.gson.JsonParser.parseString(json).getAsJsonObject();
        boolean packed = root.has("config") || root.has("keybinds");
        ExportPackage pkg = new ExportPackage();
        if (root.has("name") && root.get("name").isJsonPrimitive()) pkg.name = root.get("name").getAsString();
        com.google.gson.JsonElement config = packed ? root.get("config") : maybeOld ? root : null;
        if (config != null && config.isJsonObject()) pkg.config = PvpTweaksConfig.fromSaved(config.getAsJsonObject());
        com.google.gson.JsonElement keys = root.get("keybinds");
        if (packed && keys != null && keys.isJsonObject()) {
            pkg.keybinds = new HashMap<>();
            keys.getAsJsonObject().entrySet().forEach(e -> {
                if (e.getValue().isJsonPrimitive()) pkg.keybinds.put(e.getKey(), e.getValue().getAsString());
            });
        }
        return pkg;
    }

    /** Load a profile by name, replacing the current config and keybinds. */
    public static boolean load(String name) {
        if (name == null || name.isBlank()) return false;
        Path file = PROFILES_DIR.resolve(safeName(name) + ".json");
        if (!Files.exists(file)) return false;
        try {
            ExportPackage pkg = parse(Files.readString(file), true);
            if (pkg.config == null) return false;

            // Apply mod config
            PvpTweaksConfig updated = pkg.config;
            updated.lastSettingsProfile = name; // Update current name in the loaded config

            PvpTweaksConfig.set(updated);
            PvpTweaksConfig.save();

            // Apply keybinds if present
            if (pkg.keybinds != null) {
                applyKeybinds(pkg.keybinds);
                PvpTweaksConfig.get().lastKeybindsProfile = name;
                PvpTweaksConfig.save();
            }

            PvpTweaksMod.LOGGER.info("[PVP Tweaks] Profile loaded: {}", name);
            com.pvptweaks.addon.AddonManager.fireProfileLoaded(name);
            return true;
        } catch (Exception e) {
            PvpTweaksMod.LOGGER.error("[PVP Tweaks] Profile load failed: {}", e.getMessage());
            return false;
        }
    }

    /** Export current data as a JSON string. */
    public static String exportJson(String name, boolean includeConfig, boolean includeKeys) {
        PvpTweaksConfig config = null;
        if (includeConfig) {
            PvpTweaksConfig current = PvpTweaksConfig.get();
            config = GSON.fromJson(GSON.toJson(current), PvpTweaksConfig.class);
            // Strip sounds (they point at local files)
            resetSounds(config);
        }

        Map<String, String> keys = includeKeys ? getCurrentKeybinds() : null;
        ExportPackage pkg = new ExportPackage(name, config, keys);
        return GSON.toJson(pkg);
    }

    /** Import from JSON, apply components, and save as an "Imported" profile. */
    public static boolean importPackage(String json, boolean applyConfig, boolean applyKeys) {
        if (json == null || json.isBlank()) return false;
        try {
            ExportPackage pkg = parse(json, false);
            if (!(applyConfig && pkg.config != null || applyKeys && pkg.keybinds != null)) return false;

            // Save as a new profile with "(Imported)" suffix
            String importedName = (pkg.name != null ? pkg.name : "Unknown") + " (Imported)";
            
            if (applyConfig && pkg.config != null) {
                // Preserve local sound settings during import
                PvpTweaksConfig current = PvpTweaksConfig.get();
                copySounds(current, pkg.config);
                pkg.config.lastSettingsProfile = importedName;

                PvpTweaksConfig.set(pkg.config);
                PvpTweaksConfig.save();
            }

            if (applyKeys && pkg.keybinds != null) {
                applyKeybinds(pkg.keybinds);
                PvpTweaksConfig.get().lastKeybindsProfile = importedName;
                PvpTweaksConfig.save();
            }

            write(importedName);
            if (applyConfig && pkg.config != null) com.pvptweaks.addon.AddonManager.fireProfileLoaded(importedName);

            PvpTweaksMod.LOGGER.info("[PVP Tweaks] Package imported and saved as profile: {}", importedName);
            return true;
        } catch (Exception e) {
            PvpTweaksMod.LOGGER.error("[PVP Tweaks] Import failed: {}", e.getMessage());
            return false;
        }
    }

    /** Delete a profile by name. */
    public static boolean delete(String name) {
        Path file = PROFILES_DIR.resolve(safeName(name) + ".json");
        try {
            return Files.deleteIfExists(file);
        } catch (IOException e) {
            return false;
        }
    }

    /** List all saved profile names (without extension). */
    public static List<String> list() {
        List<String> names = new ArrayList<>();
        if (!Files.exists(PROFILES_DIR)) return names;
        try (var files = Files.list(PROFILES_DIR)) {
            files
                .filter(p -> p.getFileName().toString().endsWith(".json"))
                .forEach(p -> {
                    String fn = p.getFileName().toString();
                    names.add(fn.substring(0, fn.length() - 5)); // strip .json
                });
        } catch (IOException e) {
            PvpTweaksMod.LOGGER.error("[PVP Tweaks] Profile list error: {}", e.getMessage());
        }
        names.sort(String::compareTo);
        return names;
    }

    /** Import config from a JSON string, saving and reloading. */
    public static boolean importJson(String json) {
        return importPackage(json, true, false);
    }

    /**
     * A clear view, explosions that are quieter but still heard, and the HUDs that matter in a fight.
     * What the player made (sounds, sizes of single items, crosshair, HUD positions, addons) stays.
     */
    /** Items to find at a glance in crystal PvP. Totems and crystals have their own setting. */
    private static final java.util.Map<String, Integer> COMPETITIVE_BACKGROUNDS = java.util.Map.of(
        "minecraft:golden_apple", 0x80FFD700,
        "minecraft:enchanted_golden_apple", 0x80FF7AF0,
        "minecraft:obsidian", 0x803C3CFF,
        "minecraft:respawn_anchor", 0x80FF7A00,
        "minecraft:glowstone", 0x80FFFFB0,
        "minecraft:ender_pearl", 0x8000C8A0,
        "minecraft:experience_bottle", 0x8055FF55);

    public static void applyCompetitive() {
        PvpTweaksConfig c = PvpTweaksConfig.get();

        // Made for crystal PvP: items stay out of the way, so blocks, crystals and the other player are in view
        c.itemScaleGlobalMode = "off";
        c.swordScalePct       = 70;
        c.axeScalePct         = 80;
        c.maceScalePct        = 80;
        c.tridentScalePct     = 100;
        c.bowScalePct         = 100;
        c.crossbowScalePct    = 100;
        c.goldenAppleScalePct = 70;
        c.anchorScalePct      = 80;
        c.armorScalePct       = 100;
        c.otherItemScalePct   = 80;
        c.shieldScalePct      = 60;
        c.totemScalePct       = 60;
        c.shieldOffsetX       = 0;
        c.shieldOffsetY       = -5;
        c.shieldOffsetZ       = 0;
        c.shieldRotX          = 0;
        c.shieldRotY          = 0;
        c.shieldRotZ          = 0;
        c.endCrystalScalePct  = 100;

        // Clear view
        c.fireOverlayScalePct  = 50; // still shows that you burn
        c.firePreset           = "flat";
        c.hideFireOnGround     = false; // seeing where the fire is matters
        c.disablePumpkinBlur   = true;
        c.totemPopAnimScalePct = 20;
        c.totemPopScalePct     = 10; // totem particles: enough to see that somebody popped

        // No explosion particles: the next crystal and the player are right behind them
        c.crystalParticlePct          = 0;
        c.explosionParticlePct        = 0;
        c.enderExplosionParticlePct   = 0; // crystals
        c.anchorExplosionParticlePct  = 0;
        c.tntExplosionParticlePct     = 0;
        c.creeperExplosionParticlePct = 0;
        c.bedExplosionParticlePct     = 0;
        c.ghastExplosionParticlePct   = 0;
        c.showHitParticles            = true;

        // Crystals explode many times a second, so they are only a quiet click. A pop is louder than they are
        c.hitVolumePct              = 100;
        c.totemPopVolumePct         = 30;
        c.explosionVolumePct        = 10;
        c.crystalPopVolumePct       = 10;
        c.respawnAnchorExplosionPct = 10;
        c.tntExplosionVolumePct     = 10;
        c.creeperExplosionVolumePct = 10;
        c.bedExplosionVolumePct     = 10;
        c.ghastExplosionVolumePct   = 10;
        c.windChargeVolumePct       = 100;
        c.windChargeParticlePct     = 30;

        // HUDs, where the player put them
        c.durabilityHudEnabled     = true;
        c.lungeCounterEnabled = true; // only shows while the player has a Lunge spear
        c.totemBackgroundEnabled   = true;
        c.crystalBackgroundEnabled = true;
        if ("off".equals(c.itemBackgroundMode)) c.itemBackgroundMode = "both";
        COMPETITIVE_BACKGROUNDS.forEach(c.customItemBackgrounds::putIfAbsent); // a color the player picked stays
        com.pvptweaks.addon.AddonManager.applyCompetitive();

        PvpTweaksConfig.save();
    }

    /** What the competitive preset set, in short lines for the menu. */
    public static java.util.List<String> competitiveSummary() {
        PvpTweaksConfig c = PvpTweaksConfig.get();
        return java.util.List.of(
            "Sword " + c.swordScalePct + "%, totem " + c.totemScalePct + "%, shield " + c.shieldScalePct + "%",
            "Fire: " + c.fireOverlayScalePct + "% on screen, " + c.firePreset + " on blocks",
            "Explosion particles: " + (c.enderExplosionParticlePct == 0 ? "off" : c.enderExplosionParticlePct + "%"),
            "Volume: explosions " + c.crystalPopVolumePct + "%, totem pop " + c.totemPopVolumePct + "%",
            "Totem pop animation: " + c.totemPopAnimScalePct + "%",
            "HUDs: keystrokes, durability, potions,",
            "  inventory, fight",
            "Slot colors: totem, crystal, gapple, pearl...",
            "Kept: your crosshair and sounds");
    }

    /** Reset everything to vanilla Minecraft values. */
    public static void applyVanilla() {
        PvpTweaksConfig cfg = PvpTweaksConfig.get();
        com.pvptweaks.addon.AddonManager.applyVanilla();
        cfg.swordScalePct = 100;
        cfg.axeScalePct = 100;
        cfg.shieldScalePct = 100;
        cfg.shieldOffsetX = 0;
        cfg.shieldOffsetY = 0;
        cfg.shieldOffsetZ = 0;
        cfg.shieldRotX = 0;
        cfg.shieldRotY = 0;
        cfg.shieldRotZ = 0;
        cfg.totemScalePct = 100;
        cfg.goldenAppleScalePct = 100;
        cfg.anchorScalePct = 100;
        cfg.bowScalePct = 100;
        cfg.crossbowScalePct = 100;
        cfg.tridentScalePct = 100;
        cfg.maceScalePct = 100;
        cfg.armorScalePct = 100;
        cfg.otherItemScalePct = 100;
        cfg.customItemScales.clear();

        cfg.totemPopScalePct = 100;
        cfg.totemPopVolumePct = 100;
        cfg.totemPopAnimScalePct = 100;

        cfg.fireOverlayScalePct = 100;
        cfg.firePreset = "vanilla";
        cfg.hideFireOnGround = false;
        cfg.endCrystalScalePct = 100;

        cfg.cpsEnabled = false;

        cfg.lungeCounterEnabled = false;
        cfg.durabilityHudEnabled = false;

        cfg.explosionVolumePct = 100;
        cfg.hitVolumePct = 100;
        cfg.crystalPopVolumePct = 100;

        cfg.explosionParticlePct = 100;
        cfg.crystalParticlePct = 100;
        cfg.enderExplosionParticlePct = 100;
        cfg.respawnAnchorExplosionPct = 100;
        cfg.anchorExplosionParticlePct = 100;
        cfg.showHitParticles = true;

        cfg.tntExplosionVolumePct = 100;
        cfg.tntExplosionParticlePct = 100;
        cfg.creeperExplosionVolumePct = 100;
        cfg.creeperExplosionParticlePct = 100;
        cfg.bedExplosionVolumePct = 100;
        cfg.bedExplosionParticlePct = 100;
        cfg.ghastExplosionVolumePct = 100;
        cfg.ghastExplosionParticlePct = 100;
        cfg.windChargeVolumePct = 100;
        cfg.windChargeParticlePct = 100;

        cfg.disablePumpkinBlur = false;
        cfg.fullbright = false;
        cfg.fullbrightGamma = 5.0f; // only applies once fullbright is switched on

        cfg.itemScaleGlobalPct = 100;
        cfg.itemScaleGlobalMode = "off";
        cfg.itemScaleGlobalLinked.clear();
        cfg.fireEntityScalePct = 100;
        cfg.customCrosshairEnabled = false;
        cfg.hotbarSlotLabelMode = "off";
        cfg.totemBackgroundEnabled = false;
        cfg.crystalBackgroundEnabled = false;
        cfg.itemBackgroundMode = "off";
        resetSounds(cfg);

        PvpTweaksConfig.save();
    }

    private static String safeName(String name) {
        return name.toLowerCase(java.util.Locale.ROOT).replaceAll("[^\\p{L}\\p{N}_\\-]", "_");
    }

    private static void resetSounds(PvpTweaksConfig c) {
        c.soundShieldBreak = new SoundProfile();
        c.soundTotem = new SoundProfile();
        c.soundCrystal = new SoundProfile();
        c.soundExplosion = new SoundProfile();
        c.soundHit = new SoundProfile();
        c.soundAnchor = new SoundProfile();
        c.soundDurabilityLow = new SoundProfile();
        c.soundTnt = new SoundProfile();
        c.soundCreeper = new SoundProfile();
        c.soundBed = new SoundProfile();
        c.soundGhast = new SoundProfile();
        c.soundWindCharge = new SoundProfile();
        c.extraSounds = new java.util.LinkedHashMap<>();
    }

    private static void copySounds(PvpTweaksConfig from, PvpTweaksConfig to) {
        to.soundShieldBreak = from.soundShieldBreak;
        to.soundTotem = from.soundTotem;
        to.soundCrystal = from.soundCrystal;
        to.soundExplosion = from.soundExplosion;
        to.soundHit = from.soundHit;
        to.soundAnchor = from.soundAnchor;
        to.soundDurabilityLow = from.soundDurabilityLow;
        to.soundTnt = from.soundTnt;
        to.soundCreeper = from.soundCreeper;
        to.soundBed = from.soundBed;
        to.soundGhast = from.soundGhast;
        to.soundWindCharge = from.soundWindCharge;
        to.extraSounds = from.extraSounds;
    }
}
