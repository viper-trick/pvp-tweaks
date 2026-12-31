package com.pvptweaks.gui;

import com.pvptweaks.addon.AddonHud;
import com.pvptweaks.config.PvpTweaksConfig;
import com.pvptweaks.config.SoundProfile;
import com.pvptweaks.sound.CustomSoundManager;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

public class DurabilityHudRenderer {
    /** When true, the real durability HUD is suppressed (sample preview active in adjuster). */
    public static boolean sampleActive = false;
    private static long lastAlertTime = 0;

    /**
     * What makes it the same item when the player comes back to it. The durability and the lore can change meanwhile.
     */
    private record Worn(Item item, Object enchantments) {}

    /** How many of each worn item the alert already sounded for. */
    private static final Map<Worn, Integer> alerted = new HashMap<>();

    public static void render(GuiGraphics context, DeltaTracker tickCounter) {
        if (sampleActive || AllHudsScreen.isShown()) return;
        PvpTweaksConfig cfg = PvpTweaksConfig.get();
        if (!cfg.durabilityHudEnabled) return;

        Minecraft client = Minecraft.getInstance();
        if (client.player == null || client.options.hideGui) return;

        List<ItemStack> items = shownItems(cfg);
        if (items.isEmpty()) {
            drawn = null;
            return;
        }

        // Worn items anywhere in the inventory, so switching to another slot and back is not a new alert.
        // One that was repaired, dropped or broken is forgotten, and can alert again.
        Map<Worn, Integer> worn = new HashMap<>();
        for (int i = 0; i < client.player.getInventory().getContainerSize(); i++)
            countWorn(client.player.getInventory().getItem(i), worn);
        countWorn(client.player.containerMenu.getCarried(), worn);
        alerted.keySet().retainAll(worn.keySet());
        alerted.replaceAll((item, count) -> Math.min(count, worn.get(item)));

        // Blinks, and the sound starts with a blink
        boolean blink = cfg.durabilityHudLowAlert && System.currentTimeMillis() % 1000 < 500;
        if (blink) for (ItemStack stack : items) if (isLow(stack)) alert(stack, worn, cfg);
        drawn = draw(context, client.font, items, cfg, client.getWindow().getGuiScaledWidth(),
                client.getWindow().getGuiScaledHeight(), blink);
    }

    /** The items of the player that the HUD shows now. */
    static List<ItemStack> shownItems(PvpTweaksConfig cfg) {
        Minecraft client = Minecraft.getInstance();
        List<ItemStack> items = new ArrayList<>();
        if (cfg.durabilityHudShowArmor) {
            EquipmentSlot[] slots = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
            for (EquipmentSlot slot : slots) {
                ItemStack stack = client.player.getItemBySlot(slot);
                if (stack != null && !stack.isEmpty()) items.add(stack);
            }
        }
        if (cfg.durabilityHudShowMainHand) {
            ItemStack stack = client.player.getMainHandItem();
            if (stack != null && !stack.isEmpty()) items.add(stack);
        }
        if (cfg.durabilityHudShowOffHand) {
            ItemStack stack = client.player.getOffhandItem();
            if (stack != null && !stack.isEmpty()) items.add(stack);
        }
        return items;
    }

    private static void alert(ItemStack stack, Map<Worn, Integer> worn, PvpTweaksConfig cfg) {
        Worn item = worn(stack);
        int count = worn.getOrDefault(item, 1);
        boolean play = cfg.durabilityAlertSoundOnce
                ? count > alerted.getOrDefault(item, 0)
                : System.currentTimeMillis() - lastAlertTime >= 5000;
        if (!play) return;
        playSound(cfg.soundDurabilityLow);
        lastAlertTime = System.currentTimeMillis();
        alerted.put(item, count);
    }

    /** Where the HUD is on the screen: x and y are the first item, the rest is the edge of everything drawn. */
    record Area(int x, int y, int left, int top, int right, int bottom) {}

    /**
     * Draws the items and says where they ended up. The slots always stay on the screen and can touch every edge of it.
     * Numbers without room above or to the right of the items go to the other side.
     */
    static Area draw(GuiGraphics context, Font font, List<ItemStack> items, PvpTweaksConfig cfg, int screenW,
            int screenH, boolean blink) {
        boolean column = "vertical".equals(cfg.durabilityHudAlign);
        float scale = cfg.durabilityHudScalePct / 100.0f;
        int pad = cfg.durabilityHudBackground ? 3 : 0; // from an item to the edge of its slot
        int step = step(font, items, cfg);
        int length = (items.size() - 1) * step + 16;
        int w = column ? 16 : length;
        int h = column ? length : 16;
        int x = inside(screenW * cfg.durabilityHudX / 100.0f, pad * scale, w * scale, screenW);
        int y = inside(screenH * cfg.durabilityHudY / 100.0f, pad * scale, h * scale, screenH);
        boolean otherSide = column ? x + (w + pad + 26) * scale > screenW : y - (pad + 10) * scale < 0;
        int left = -pad, top = -pad, right = w + pad, bottom = h + pad;

        HudScale.push(context, x, y, scale);
        for (int i = 0; i < items.size(); i++) {
            ItemStack stack = items.get(i);
            int ix = column ? 0 : i * step;
            int iy = column ? i * step : 0;
            if (cfg.durabilityHudBackground) AddonHud.drawSlot(context, ix, iy);
            boolean low = isLow(stack);
            if (low && blink) context.fill(ix, iy, ix + 16, iy + 16, 0x66FF0000);
            context.renderItem(stack, ix, iy);
            context.renderItemDecorations(font, stack, ix, iy);

            if (!cfg.durabilityHudShowExact || !stack.isDamageableItem()) continue;
            String text = String.valueOf(stack.getMaxDamage() - stack.getDamageValue());
            int tw = font.width(text);
            int tx, ty;
            if (column) {
                tx = otherSide ? -pad - 2 - tw : 16 + pad + 2;
                ty = iy + 4;
            } else {
                // wider than its slot, so the first and the last one may need to move in a little
                tx = (int) Math.max(Math.ceil(-x / scale),
                        Math.min(ix + 8 - tw / 2, Math.floor((screenW - x) / scale) - tw));
                ty = otherSide ? 16 + pad + 2 : -pad - 10;
            }
            context.drawString(font, text, tx, ty, low ? 0xFFFF5555 : 0xFFFFFFFF);
            left = Math.min(left, tx);
            right = Math.max(right, tx + tw);
            top = Math.min(top, ty);
            bottom = Math.max(bottom, ty + 8);
        }
        HudScale.pop(context);
        return new Area(x, y, x + Math.round(left * scale), y + Math.round(top * scale), x + Math.round(right * scale),
                y + Math.round(bottom * scale));
    }

    private static int inside(float position, float pad, float size, int screen) {
        int min = (int) Math.ceil(pad);
        return Math.max(min, Math.min(Math.round(position), (int) (screen - size - pad)));
    }

    private static boolean isLow(ItemStack stack) {
        return stack.isDamageableItem() && stack.getDamageValue() > stack.getMaxDamage() * 0.9;
    }

    private static Worn worn(ItemStack stack) { return new Worn(stack.getItem(), stack.getEnchantments()); }

    private static void countWorn(ItemStack stack, Map<Worn, Integer> into) {
        if (isLow(stack)) into.merge(worn(stack), 1, Integer::sum);
    }

    /** What was drawn last, for the adjuster. Null when there was nothing to draw. */
    static Area drawn;

    /**
     * Distance between two items. Slots share a border, like in the hotbar. In a row it grows with the numbers, so four
     * digits do not touch the next item's.
     */
    static int step(Font font, List<ItemStack> items, PvpTweaksConfig cfg) {
        int step = 20;
        if ("vertical".equals(cfg.durabilityHudAlign) || !cfg.durabilityHudShowExact) return step;
        for (ItemStack stack : items) {
            if (stack.isDamageableItem())
                step = Math.max(step, font.width(String.valueOf(stack.getMaxDamage() - stack.getDamageValue())) + 3);
        }
        return step;
    }

    private static void playSound(SoundProfile p) {
        if (Minecraft.getInstance().player == null) return;
        ResourceLocation id = p.isCustom() ? CustomSoundManager.registerCustomSound(p.customPath)
                : p.isPreset() ? ResourceLocation.tryParse(p.presetId)
                        : ResourceLocation.withDefaultNamespace("ui.button.click");
        if (id != null) CustomSoundManager.playPlain(id, p.pitchPct / 100f, p.volumePct / 100f);
    }
}
