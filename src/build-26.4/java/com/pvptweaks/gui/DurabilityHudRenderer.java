package com.pvptweaks.gui;

import com.pvptweaks.config.PvpTweaksConfig;
import com.pvptweaks.config.SoundProfile;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.DeltaTracker;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.sounds.SoundSource;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.resources.Identifier;

import net.minecraft.client.resources.sounds.SimpleSoundInstance;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class DurabilityHudRenderer {
    /** When true, the real durability HUD is suppressed (sample preview active in adjuster). */
    public static boolean sampleActive = false;
    private static long lastAlertTime = 0;

    /** Tracks which items were already "low" so we can detect new low events. */
    private static final Set<String> previouslyLow = new HashSet<>();
    /** True once we've played the sound; reset when ALL previously-low items recover. */
    private static boolean alertPlayed = false;

    public static void extractRenderState(GuiGraphicsExtractor context, DeltaTracker tickCounter) {
        if (sampleActive) return;
        PvpTweaksConfig cfg = PvpTweaksConfig.get();
        if (!cfg.durabilityHudEnabled) return;

        Minecraft client = Minecraft.getInstance();
        if (client.player == null || client.gui.hud.isHidden()) return;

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

        if (items.isEmpty()) {
            drawnCount = 6;
            drawnStep = 20;
            return;
        }

        // ── Durability alert sound-once logic ────────────────────────────────
        Set<String> currentlyLow = new HashSet<>();
        for (ItemStack stack : items) {
            boolean low = stack.isDamageableItem() && stack.getDamageValue() > (stack.getMaxDamage() * 0.9);
            if (low) currentlyLow.add(stack.getItem().toString());
        }

        // Detect any item that newly entered "low" state
        boolean anyNewLow = false;
        for (String key : currentlyLow) {
            if (!previouslyLow.contains(key)) { anyNewLow = true; break; }
        }
        if (anyNewLow) alertPlayed = false;  // reset on new low item

        // If ALL items recovered from low, also reset
        if (currentlyLow.isEmpty() && !previouslyLow.isEmpty()) alertPlayed = false;

        previouslyLow.clear();
        previouslyLow.addAll(currentlyLow);
        // ─────────────────────────────────────────────────────────────────────

        int width = client.getWindow().getGuiScaledWidth();
        int height = client.getWindow().getGuiScaledHeight();

        int x = (int) (width * (cfg.durabilityHudX / 100.0f));
        int y = (int) (height * (cfg.durabilityHudY / 100.0f));

        HudScale.push(context, x, y, cfg.durabilityHudScalePct / 100.0f);
        int step = step(client.font, items, cfg);
        drawnCount = items.size();
        drawnStep = step;
        int offset = 0;
        for (ItemStack stack : items) {
            int ix = 0;
            int iy = 0;
            if ("vertical".equals(cfg.durabilityHudAlign)) iy += offset;
            else ix += offset;

            // Background slot
            if (cfg.durabilityHudBackground) {
                context.fill(ix, iy, ix + 16, iy + 16, 0x55000000);
                context.fill(ix, iy, ix + 16, iy + 1, 0x88FFFFFF);
                context.fill(ix, iy + 15, ix + 16, iy + 16, 0x88000000);
                context.fill(ix, iy, ix + 1, iy + 16, 0x88FFFFFF);
                context.fill(ix + 15, iy, ix + 16, iy + 16, 0x88000000);
            }

            // Low durability check
            boolean low = stack.isDamageableItem() && stack.getDamageValue() > (stack.getMaxDamage() * 0.9);
            boolean blink = cfg.durabilityHudLowAlert && low && (System.currentTimeMillis() % 1000 < 500);

            if (blink) {
                context.fill(ix, iy, ix + 16, iy + 16, 0x66FF0000);

                // Trigger alert sound
                boolean shouldPlay;
                if (cfg.durabilityAlertSoundOnce) {
                    // Play once only - stop repeating after first play
                    shouldPlay = !alertPlayed;
                } else {
                    // Original behaviour: repeat every 5 seconds
                    shouldPlay = System.currentTimeMillis() - lastAlertTime >= 5000;
                }

                if (shouldPlay) {
                    playSound(cfg.soundDurabilityLow);
                    lastAlertTime = System.currentTimeMillis();
                    alertPlayed = true;
                }
            }

            context.item(stack, ix, iy);
            context.itemDecorations(client.font, stack, ix, iy);

            if (cfg.durabilityHudShowExact && stack.isDamageableItem()) {
                int dur = stack.getMaxDamage() - stack.getDamageValue();
                String text = String.valueOf(dur);
                int col = low ? 0xFFFF5555 : 0xFFFFFFFF;
                int tw = client.font.width(text);
                int tx, ty;
                if ("vertical".equals(cfg.durabilityHudAlign)) {
                    tx = ix + 18;
                    ty = iy + 4;
                } else {
                    tx = ix + 8 - tw / 2;
                    ty = iy - 10;
                }
                context.text(client.font, text, tx, ty, col);
            }

            offset += step;
        }
        HudScale.pop(context);
    }

    /** What was drawn last, so the adjuster can frame it. */
    static int drawnCount = 6, drawnStep = 20;

    /** Distance between two items. In a row it grows with the numbers, so four digits do not touch the next item's. */
    static int step(net.minecraft.client.gui.Font font, List<ItemStack> items, PvpTweaksConfig cfg) {
        int step = 20;
        if ("vertical".equals(cfg.durabilityHudAlign) || !cfg.durabilityHudShowExact) return step;
        for (ItemStack stack : items) {
            if (stack.isDamageableItem()) step = Math.max(step, font.width(String.valueOf(stack.getMaxDamage() - stack.getDamageValue())) + 3);
        }
        return step;
    }

    private static void playSound(SoundProfile p) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;

        SoundEvent ev = null;
        if (p.isDefault()) {
            ev = net.minecraft.sounds.SoundEvents.UI_BUTTON_CLICK.value();
        } else if (p.isCustom()) {
            Identifier id = com.pvptweaks.sound.CustomSoundManager.registerCustomSound(p.customPath);
            if (id != null) ev = SoundEvent.createVariableRangeEvent(id);
        } else if (p.isPreset()) {
            Identifier id = Identifier.tryParse(p.presetId);
            if (id != null) {
                if ("pvptweaks".equals(id.getNamespace())) {
                    com.pvptweaks.sound.CustomSoundManager.injectIfMissing(id);
                }
                ev = SoundEvent.createVariableRangeEvent(id);
            }
        }

        if (ev != null) {
            SimpleSoundInstance inst = SimpleSoundInstance.forUI(net.minecraft.core.Holder.direct(ev), p.pitchPct / 100f, p.volumePct / 100f);
            mc.getSoundManager().play(inst);
        }
    }
}
