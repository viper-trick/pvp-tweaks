package com.pvptweaks.gui;

import net.minecraft.util.Util;

import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;

/** Opens folders and web pages the way the game does. Java's own Desktop class is switched off in Minecraft. */
public final class Open {
    private Open() {}

    public static void folder(Path dir) {
        try {
            Files.createDirectories(dir);
            Util.getPlatform().openPath(dir);
        } catch (Exception e) {
            com.pvptweaks.PvpTweaksMod.LOGGER.warn("[PVP Tweaks] Could not open {}: {}", dir, e.toString());
        }
    }

    public static void link(String url) {
        try {
            Util.getPlatform().openUri(URI.create(url));
        } catch (Exception e) {
            com.pvptweaks.PvpTweaksMod.LOGGER.warn("[PVP Tweaks] Could not open {}: {}", url, e.toString());
        }
    }
}
