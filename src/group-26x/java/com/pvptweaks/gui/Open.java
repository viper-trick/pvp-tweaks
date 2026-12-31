package com.pvptweaks.gui;

import com.pvptweaks.PvpTweaksMod;
import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;
import net.minecraft.util.Util;

/** Opens folders and web pages the way the game does. Java's own Desktop class is switched off in Minecraft. */
public final class Open {
    private Open() {}

    public static void folder(Path dir) {
        try {
            Files.createDirectories(dir);
            Util.getPlatform().openPath(dir);
        } catch (Exception e) {
            PvpTweaksMod.LOGGER.warn("[PVP Tweaks] Could not open {}: {}", dir, e.toString());
        }
    }

    public static void link(String url) {
        try {
            Util.getPlatform().openUri(URI.create(url));
        } catch (Exception e) {
            PvpTweaksMod.LOGGER.warn("[PVP Tweaks] Could not open {}: {}", url, e.toString());
        }
    }
}
