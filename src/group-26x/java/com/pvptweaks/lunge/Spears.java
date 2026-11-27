package com.pvptweaks.lunge;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.Holder;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.item.enchantment.ItemEnchantments;

public final class Spears {
    private Spears() {}

    public static int lungeLevel(ItemStack stack) {
        ItemEnchantments enchantments = stack.getEnchantments();
        for (Holder<Enchantment> enchantment : enchantments.keySet()) {
            if (enchantment.is(Enchantments.LUNGE)) return enchantments.getLevel(enchantment);
        }
        return 0;
    }

    /** The Lunge spear in your hand, or else the first one in the hotbar (so it stays visible on the mace). */
    public static ItemStack find(LocalPlayer player) {
        ItemStack held = player.getMainHandItem();
        if (lungeLevel(held) > 0) return held;
        for (int slot = 0; slot < 9; slot++) {
            ItemStack stack = player.getInventory().getItem(slot);
            if (lungeLevel(stack) > 0) return stack;
        }
        return ItemStack.EMPTY;
    }
}
