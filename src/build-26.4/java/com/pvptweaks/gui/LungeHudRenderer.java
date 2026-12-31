package com.pvptweaks.gui;

import com.pvptweaks.config.PvpTweaksConfig;
import com.pvptweaks.lunge.FoodTracker;
import com.pvptweaks.lunge.LungeMath;
import com.pvptweaks.lunge.Spears;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.joml.Matrix3x2fStack;

public final class LungeHudRenderer {
    private static final int GREEN = 0xFF55FF55;
    private static final int YELLOW = 0xFFFFFF55;
    private static final int RED = 0xFFFF5555;
    private static final int HUNGER_BAR_RIGHT = 91;
    private static final int ABOVE_HUNGER_BAR = 56;
    private static final int BUBBLE_ROW = 10;
    private static final int HEIGHT = 16;

    private LungeHudRenderer() {}

    /** On-screen rectangle of the counter, already scaled. */
    public record Box(int x, int y, int width, int height) {}

    /**
     * Where the counter goes. The default spot is on top of the hunger bar, lined up with
     * its right edge (scaling keeps that corner fixed) and lifted when air bubbles show.
     * A position chosen by the player is used as is.
     */
    public static Box box(Minecraft client, PvpTweaksConfig cfg, String text, boolean bubbles) {
        int screenW = client.getWindow().getGuiScaledWidth();
        int screenH = client.getWindow().getGuiScaledHeight();
        float scale = scale(cfg);
        int w = Math.round((18 + client.font.width(text)) * scale);
        int h = Math.round(HEIGHT * scale);
        int x;
        int y;
        if (cfg.lungeCounterCustomPos) {
            x = Math.round(screenW * cfg.lungeCounterX / 100.0f);
            y = Math.round(screenH * cfg.lungeCounterY / 100.0f);
        } else {
            x = screenW / 2 + HUNGER_BAR_RIGHT - w;
            y = screenH - ABOVE_HUNGER_BAR + HEIGHT - h - (bubbles ? BUBBLE_ROW : 0);
        }
        return new Box(Math.clamp(x, 0, Math.max(0, screenW - w)), Math.clamp(y, 0, Math.max(0, screenH - h)), w, h);
    }

    private static float scale(PvpTweaksConfig cfg) {
        return Math.clamp(cfg.lungeCounterScalePct, 50, 300) / 100.0f;
    }

    public static void draw(GuiGraphicsExtractor graphics, Minecraft client, PvpTweaksConfig cfg,
                            Box box, ItemStack icon, String text, int color) {
        Matrix3x2fStack matrices = graphics.pose();
        matrices.pushMatrix();
        matrices.translate(box.x(), box.y());
        matrices.scale(scale(cfg), scale(cfg));
        graphics.item(icon, 0, 0);
        graphics.text(client.font, text, 18, 4, color, true);
        matrices.popMatrix();
    }

    /** Placeholder used by the adjuster screen. */
    public static ItemStack sampleIcon() {
        return new ItemStack(Items.IRON_SPEAR);
    }

    public static void extractRenderState(GuiGraphicsExtractor graphics, DeltaTracker delta) {
        PvpTweaksConfig cfg = PvpTweaksConfig.get();
        if (!cfg.lungeCounterEnabled) return;

        Minecraft client = Minecraft.getInstance();
        if (client.gui.screen() instanceof LungeAdjusterScreen || AllHudsScreen.isShown()) return; // it draws its own preview
        LocalPlayer player = client.player;
        if (player == null || client.gui.hud.isHidden() || player.isSpectator()
                || player.getAbilities().invulnerable) return;
        // On a mount its hearts take over this spot, and Lunge doesn't work there anyway.
        if (player.getVehicle() instanceof LivingEntity) return;

        ItemStack spear = Spears.find(player);
        if (spear.isEmpty()) return;

        int left = LungeMath.lungesLeft(FoodTracker.get(player), Spears.lungeLevel(spear));
        int color = left > 3 ? GREEN : left > 1 ? YELLOW : RED;
        String text = Integer.toString(left);
        boolean bubbles = player.isUnderWater() || player.getAirSupply() < player.getMaxAirSupply();

        draw(graphics, client, cfg, box(client, cfg, text, bubbles), spear, text, color);
    }
}
