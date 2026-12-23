package com.pvptweaks.api;

/**
 * Creates an addon's own screen. The API does not name Minecraft classes, so one addon jar can
 * support several Minecraft versions; both values are {@code net.minecraft.client.gui.screens.Screen}.
 *
 * <pre>{@code
 * addon.screen("Edit kits...", parent -> new KitEditorScreen((Screen) parent));
 * }</pre>
 */
@FunctionalInterface
public interface ScreenFactory {
    Object create(Object parent);
}
