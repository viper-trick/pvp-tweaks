package com.pvptweaks.sound;

import com.pvptweaks.PvpTweaksMod;
import com.pvptweaks.config.PvpTweaksConfig;
import com.pvptweaks.mixin.SoundManagerAccessor;
import com.pvptweaks.resources.PvpTweaksDynamicPack;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.Sound;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.client.sounds.WeighedSoundEvents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.IoSupplier;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.util.valueproviders.ConstantFloat;

/**
 * Manages custom sound files and performs immediate injection into the sound engine.
 */
public class CustomSoundManager {

    private static final Map<String, ResourceLocation> cache = new HashMap<>();

    public static ResourceLocation registerCustomSound(String sourcePath) {
        ResourceLocation id = cache.get(sourcePath);
        if (id == null) {
            try {
                Path src = Paths.get(sourcePath);
                if (!Files.exists(src)) {
                    // converted earlier: the original was replaced by its .ogg copy
                    String n = src.getFileName().toString();
                    Path converted = PvpTweaksConfig.SOUNDS_DIR.resolve(
                        safeId(n.contains(".") ? n.substring(0, n.lastIndexOf('.')) : n) + ".ogg");
                    if (Files.exists(converted)) src = converted;
                }
                if (!Files.exists(src)) {
                    PvpTweaksMod.LOGGER.error("[PVP Tweaks] file not found: {}", sourcePath);
                    return null;
                }

                String filename = src.getFileName().toString();
                String baseName = filename.contains(".") ? filename.substring(0, filename.lastIndexOf(".")) : filename;
                String safeId = safeId(baseName);

                Path dest = PvpTweaksConfig.SOUNDS_DIR.resolve(safeId + ".ogg");
                Files.createDirectories(PvpTweaksConfig.SOUNDS_DIR);

                // Convert/Process file
                boolean ok = Mp3Converter.convertToOgg(src, dest);
                if (!ok) {
                    PvpTweaksMod.LOGGER.error("[PVP Tweaks] Could not process/convert {}", filename);
                    return null;
                }

                // If the source was in our sounds directory, and its path is not the same as dest,
                // we should delete the original file to prevent duplicates in the list!
                if (!src.equals(dest) && src.getParent() != null && src.getParent().toAbsolutePath().equals(PvpTweaksConfig.SOUNDS_DIR.toAbsolutePath())) {
                    try {
                        Files.deleteIfExists(src);
                    } catch (IOException e) {
                        PvpTweaksMod.LOGGER.error("[PVP Tweaks] Failed to delete original file after conversion: {}", e.getMessage());
                    }
                }

                id = ResourceLocation.fromNamespaceAndPath("pvptweaks", "custom/" + safeId);
                cache.put(sourcePath, id);
                PvpTweaksMod.LOGGER.info("[PVP Tweaks] Registered {} -> {}", filename, id);
            } catch (IOException e) {
                PvpTweaksMod.LOGGER.error("[PVP Tweaks] registerCustomSound failed: {}", e.getMessage());
                return null;
            }
        }

        // ALWAYS ensure it is injected into the current manager
        injectIfMissing(id);

        return id;
    }

    public static void injectIfMissing(ResourceLocation eventId) {
        Minecraft mc = Minecraft.getInstance();
        if (mc == null) return;
        
        SoundManager manager = mc.getSoundManager();
        if (manager.getSoundEvent(eventId) != null) return; // Already there

        if (!(manager instanceof SoundManagerAccessor accessor)) {
            PvpTweaksMod.LOGGER.warn("[PVP Tweaks] SoundManager is not accessor-compatible");
            return;
        }

        try {
            String safeId = eventId.getPath().substring(eventId.getPath().lastIndexOf('/') + 1);
            Path soundFile = PvpTweaksConfig.SOUNDS_DIR.resolve(safeId + ".ogg");
            if (!Files.exists(soundFile)) {
                PvpTweaksMod.LOGGER.error("[PVP Tweaks] Injection failed: sound file missing at {}", soundFile);
                return;
            }

            // 1. Create the Sound object
            Sound sound = new Sound(
                eventId,
                ConstantFloat.of(1.0f),
                ConstantFloat.of(1.0f),
                1,
                Sound.Type.FILE,
                false, // stream
                false, // preload
                16    // attenuation
            );

            // 2. Create WeightedSoundSet
            WeighedSoundEvents soundSet = new WeighedSoundEvents(eventId, null);
            soundSet.addSound(sound);

            // 3. Inject into maps
            accessor.getSounds().put(eventId, soundSet);
            
            ResourceLocation resourceId = sound.getPath();
            IoSupplier<InputStream> supplier = () -> Files.newInputStream(soundFile);
            Resource resource = new Resource(PvpTweaksDynamicPack.INSTANCE, supplier);
            
            accessor.getSoundResources().put(resourceId, resource);
            
            PvpTweaksMod.LOGGER.info("[PVP Tweaks] Injected sound into active registry: {}", eventId);
        } catch (Exception e) {
            PvpTweaksMod.LOGGER.error("[PVP Tweaks] Injection failed for " + eventId, e);
        }
    }

    public static java.util.List<String> getAllGameSounds() {
        return net.minecraft.core.registries.BuiltInRegistries.SOUND_EVENT.keySet().stream()
            .map(id -> id.getNamespace() + ":" + id.getPath())
            .sorted().collect(java.util.stream.Collectors.toList());
    }

    /** Resource-safe id for a file name. Non-ASCII names (any non-Latin script) get a hash so they stay distinct. */
    public static String safeId(String baseName) {
        String lower = baseName.toLowerCase(java.util.Locale.ROOT);
        String safe = lower.replaceAll("[^a-z0-9_]", "_");
        return lower.chars().allMatch(c -> c < 128) ? safe : safe + "_" + Integer.toHexString(lower.hashCode());
    }
}
