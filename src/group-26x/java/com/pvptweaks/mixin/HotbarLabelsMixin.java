package com.pvptweaks.mixin;

import com.pvptweaks.config.PvpTweaksConfig;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Gui.class)
public class HotbarLabelsMixin {

    @Inject(method = "extractRenderState", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/Gui;extractHotbarAndDecorations(Lnet/minecraft/client/gui/GuiGraphicsExtractor;Lnet/minecraft/client/DeltaTracker;)V",
            shift = At.Shift.AFTER), require = 0)
    private void pvptweaks$hotbarLabels(GuiGraphicsExtractor context, DeltaTracker tickCounter, CallbackInfo ci) {
        Minecraft client = Minecraft.getInstance();
        PvpTweaksConfig cfg = PvpTweaksConfig.get();
        String mode = cfg.hotbarSlotLabelMode;
        if ("off".equals(mode)) return;
        if (client.player == null || client.player.isSpectator()) return; // no hotbar to label

        int centerX = context.guiWidth() / 2;
        // Inside the slot, so it does not cover the XP bar
        int slotY = context.guiHeight() - 21;
        Font font = client.font;

        for (int slot = 0; slot < 9; slot++) {
            int slotX = centerX - 90 + slot * 20 + 10;
            Component label;
            if ("numbers".equals(mode)) {
                label = Component.literal(String.valueOf(slot + 1));
            } else {
                label = Component.literal(shortenKeyName(client.options.keyHotbarSlots[slot]));
            }

            int textWidth = font.width(label);
            context.text(font, label, slotX - textWidth / 2, slotY, 0xFFFFFFFF, true);
        }
    }

    private static String shortenKeyName(KeyMapping key) {
        if (key.isUnbound()) return "";
        // The id is the same in every game language
        String id = key.saveString();
        if (id.startsWith("key.mouse.")) {
            String button = id.substring("key.mouse.".length());
            return switch (button) {
                case "left" -> "M1";
                case "right" -> "M2";
                case "middle" -> "M3";
                default -> "M" + button;
            };
        }
        if (id.startsWith("key.keyboard.keypad.")) {
            String rest = id.substring("key.keyboard.keypad.".length());
            return "N" + switch (rest) {
                case "add" -> "+";
                case "subtract" -> "-";
                case "multiply" -> "*";
                case "divide" -> "/";
                case "decimal" -> ".";
                case "equal" -> "=";
                case "enter" -> "E";
                default -> rest;
            };
        }
        switch (id) {
            case "key.keyboard.left.shift":
                return "LS";
            case "key.keyboard.right.shift":
                return "RS";
            case "key.keyboard.left.control":
                return "LC";
            case "key.keyboard.right.control":
                return "RC";
            case "key.keyboard.left.alt":
                return "LA";
            case "key.keyboard.right.alt":
                return "RA";
            case "key.keyboard.caps.lock":
                return "CAPS";
            case "key.keyboard.space":
                return "SPC";
            case "key.keyboard.backspace":
                return "BS";
            case "key.keyboard.delete":
                return "DEL";
            case "key.keyboard.insert":
                return "INS";
            case "key.keyboard.page.up":
                return "PU";
            case "key.keyboard.page.down":
                return "PD";
            case "key.keyboard.home":
                return "HM";
            case "key.keyboard.end":
                return "END";
            case "key.keyboard.escape":
                return "ESC";
            case "key.keyboard.enter":
                return "ENT";
            case "key.keyboard.tab":
                return "TAB";
            case "key.keyboard.up":
                return "UP";
            case "key.keyboard.down":
                return "DN";
            case "key.keyboard.left":
                return "LF";
            case "key.keyboard.right":
                return "RT";
        }
        String name = key.getTranslatedKeyMessage().getString();
        return name.length() > 5 ? name.substring(0, 4) : name;
    }
}
