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

    private static final Map<String, ResourceLocation> cache = new java.util.concurrent.ConcurrentHashMap<>();
    /** Files that could not be used and when they were last changed, so they are not converted again at every hit. */
    private static final Map<String, Long> failed = new java.util.concurrent.ConcurrentHashMap<>();
    /** Sounds whose file is gone, so the log says it once and not at every hit. */
    private static final java.util.Set<ResourceLocation> missing = java.util.concurrent.ConcurrentHashMap.newKeySet();
    /** Sounds the menus play as they are, without the player's replacements and volumes. */
    private static final java.util.Set<net.minecraft.client.resources.sounds.SoundInstance> plain =
        java.util.Collections.synchronizedSet(java.util.Collections.newSetFromMap(new java.util.WeakHashMap<>()));
    /** Sound files that were written again since the game last read them. */
    private static final java.util.Set<ResourceLocation> replaced = java.util.concurrent.ConcurrentHashMap.newKeySet();

    /** Call after a file in the sounds folder was written again, so the new version is the one that plays. */
    public static void fileReplaced(Path file) {
        String name = file.getFileName().toString();
        String safe = safeId(name.contains(".") ? name.substring(0, name.lastIndexOf('.')) : name);
        cache.values().removeIf(id -> id.getPath().equals("custom/" + safe));
        failed.clear();
        missing.clear();
        replaced.add(ResourceLocation.fromNamespaceAndPath("pvptweaks", "sounds/custom/" + safe + ".ogg"));
    }

    /** Call after a sound was removed from the sounds folder, so it stops playing. */
    public static void forget(Path file) {
        fileReplaced(file);
        String name = file.getFileName().toString();
        String safe = safeId(name.contains(".") ? name.substring(0, name.lastIndexOf('.')) : name);
        if (Minecraft.getInstance().getSoundManager() instanceof SoundManagerAccessor accessor) {
            accessor.getSounds().remove(ResourceLocation.fromNamespaceAndPath("pvptweaks", "custom/" + safe));
            accessor.getSoundResources().remove(ResourceLocation.fromNamespaceAndPath("pvptweaks", "sounds/custom/" + safe + ".ogg"));
        }
    }

    /**
     * Converts a sound into the sounds folder, in place of an older one with the same name.
     * Returns the new file, or null when the game cannot play it. Can take a while, so not for the game's own thread.
     */
    public static Path importFile(Path src, String fileName) throws IOException {
        String name = safeId(fileName.replaceFirst("(?i)\\.(ogg|mp3|wav)$", ""));
        Path dest = PvpTweaksConfig.SOUNDS_DIR.resolve(name + ".ogg");
        Files.createDirectories(PvpTweaksConfig.SOUNDS_DIR);
        boolean same = Files.exists(dest) && Files.isSameFile(src, dest);
        if (!Mp3Converter.convertToOgg(src, dest)) return null;
        if (!same) {
            // the edits of the older sound
            Files.deleteIfExists(PvpTweaksConfig.SOUNDS_DIR.resolve(name + ".orig"));
            Files.deleteIfExists(PvpTweaksConfig.SOUNDS_DIR.resolve(name + ".json"));
        }
        fileReplaced(dest);
        return dest;
    }

    private static long lastChanged(String path) {
        try {
            return Files.getLastModifiedTime(Paths.get(path)).toMillis();
        } catch (Exception e) {
            return -1;
        }
    }

    /** Whether the game must read this file again. Answers yes only once per change. */
    public static boolean wasReplaced(ResourceLocation resource) {
        return replaced.remove(resource);
    }

    public static ResourceLocation registerCustomSound(String sourcePath) {
        ResourceLocation id = cache.get(sourcePath);
        if (id == null) {
            long changed = lastChanged(sourcePath);
            Long before = failed.put(sourcePath, changed); // taken back below when it works
            if (before != null && before == changed) return null;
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
                if (Files.exists(src) && !Files.isSameFile(src, dest) && src.getParent() != null && src.getParent().toAbsolutePath().equals(PvpTweaksConfig.SOUNDS_DIR.toAbsolutePath())) {
                    try {
                        Files.deleteIfExists(src);
                    } catch (IOException e) {
                        PvpTweaksMod.LOGGER.error("[PVP Tweaks] Failed to delete original file after conversion: {}", e.getMessage());
                    }
                }

                id = ResourceLocation.fromNamespaceAndPath("pvptweaks", "custom/" + safeId);
                cache.put(sourcePath, id);
                failed.remove(sourcePath);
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
                if (missing.add(eventId)) PvpTweaksMod.LOGGER.error("[PVP Tweaks] Injection failed: sound file missing at {}", soundFile);
                return;
            }

            inject(accessor, eventId, soundFile);
            PvpTweaksMod.LOGGER.info("[PVP Tweaks] Injected sound into active registry: {}", eventId);
        } catch (Exception e) {
            PvpTweaksMod.LOGGER.error("[PVP Tweaks] Injection failed for " + eventId, e);
        }
    }

    private static void inject(SoundManagerAccessor accessor, ResourceLocation eventId, Path soundFile) {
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
    }

    /** Plays a WAV file right away through the game, so it follows the game's volume. */
    public static net.minecraft.client.resources.sounds.SoundInstance play(Path file) {
        SoundManager manager = Minecraft.getInstance().getSoundManager();
        // A dot never appears in the name of an imported sound, so this one cannot replace it
        ResourceLocation id = ResourceLocation.fromNamespaceAndPath("pvptweaks", "custom/.preview");
        inject((SoundManagerAccessor) manager, id, file);
        replaced.add(ResourceLocation.fromNamespaceAndPath("pvptweaks", "sounds/custom/.preview.ogg"));
        var sound = net.minecraft.client.resources.sounds.SimpleSoundInstance.forUI(
            net.minecraft.sounds.SoundEvent.createVariableRangeEvent(id), 1.0f, 1.0f);
        manager.play(sound);
        return sound;
    }

    /** Plays a sound as it is, even when the player replaced it or turned it down. */
    public static void playPlain(ResourceLocation id, float pitch, float volume) {
        if ("pvptweaks".equals(id.getNamespace())) injectIfMissing(id);
        var sound = net.minecraft.client.resources.sounds.SimpleSoundInstance.forUI(
            net.minecraft.sounds.SoundEvent.createVariableRangeEvent(id), pitch, volume);
        plain.add(sound);
        Minecraft.getInstance().getSoundManager().play(sound);
    }

    public static boolean isPlain(Object sound) {
        return plain.contains(sound);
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
