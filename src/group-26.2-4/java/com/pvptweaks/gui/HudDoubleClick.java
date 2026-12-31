package com.pvptweaks.gui;

import com.mojang.blaze3d.platform.InputConstants;
import com.pvptweaks.addon.AddonHud;
import com.pvptweaks.addon.AddonHudScreen;
import com.pvptweaks.addon.AddonSettingsScreen;
import com.pvptweaks.config.PvpTweaksConfig;
import com.pvptweaks.lunge.Spears;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.gui.screens.Screen;

/** A double click on a HUD opens the screen that moves it: in the menus that show the HUDs, and in the chat. */
public final class HudDoubleClick {
    private static final long TIME = 300;
    private static String lastHud = "";
    private static long lastClick;

    private HudDoubleClick() {}

    public static void register() {
        ScreenEvents.AFTER_INIT.register((client, screen, width, height) -> {
            if (watched(screen)) ScreenMouseEvents.allowMouseClick(screen)
                    .register((s, click) -> click(s, click.x(), click.y(), click.button()));
        });
    }

    private static boolean watched(Screen screen) {
        return screen instanceof ChatScreen || screen instanceof PvpTweaksHubScreen
                || screen instanceof AddonSettingsScreen
                || screen instanceof DurabilityScreen || screen instanceof CpsScreen || screen instanceof LungeScreen;
    }

    /** False when the click was the second one on a HUD, and the screen should not see it. */
    private static boolean click(Screen screen, double x, double y, int button) {
        // Buttons first: a HUD can be behind one
        if (button != InputConstants.MOUSE_BUTTON_LEFT || screen instanceof PvpTweaksHubScreen hub && hub.overSidebar(x)
                || screen.children().stream().anyMatch(child -> child.isMouseOver(x, y))) {
            lastHud = "";
            return true;
        }
        Screen mover = moverAt(screen, x, y);
        String hud = mover == null ? "" : mover.getTitle().getString();
        long time = System.currentTimeMillis();
        boolean second = mover != null && hud.equals(lastHud) && time - lastClick <= TIME;
        lastHud = second ? "" : hud;
        lastClick = time;
        if (second) Minecraft.getInstance().setScreenAndShow(moverAt(screen, x, y));
        return !second;
    }

    /** The move screen of the HUD that is shown here, or null. */
    private static Screen moverAt(Screen screen, double x, double y) {
        Minecraft client = Minecraft.getInstance();
        if (client.player == null || AddonHud.hudHidden(client)) return null;
        PvpTweaksConfig cfg = PvpTweaksConfig.get();
        Screen parent = screen instanceof ChatScreen ? null : screen;

        Screen addon = AddonHudScreen.at(parent, x, y, screen.width, screen.height);
        if (addon != null) return addon;
        DurabilityHudRenderer.Area items = DurabilityHudRenderer.drawn;
        if (cfg.durabilityHudEnabled && items != null
                && inside(x, y, items.left(), items.top(), items.right(), items.bottom())) {
            return new DurabilityAdjusterScreen(parent);
        }
        if (cfg.cpsEnabled) {
            double left = screen.width * cfg.cpsX / 100.0, top = screen.height * cfg.cpsY / 100.0;
            double width = client.font.width(cfg.cpsShowLabel ? "L: 0  R: 0" : "0 | 0") * cfg.cpsScale;
            if (inside(x, y, left, top, left + width, top + 9 * cfg.cpsScale)) return new CpsAdjusterScreen(parent);
        }
        if (cfg.lungeCounterEnabled && !Spears.find(client.player).isEmpty()) {
            LungeHudRenderer.Box box = LungeHudRenderer.box(client, cfg, "5", false);
            if (inside(x, y, box.x(), box.y(), box.x() + box.width(), box.y() + box.height()))
                return new LungeAdjusterScreen(parent);
        }
        return null;
    }

    private static boolean inside(double x, double y, double left, double top, double right, double bottom) {
        return x >= left - 2 && x <= right + 2 && y >= top - 2 && y <= bottom + 2;
    }
}
