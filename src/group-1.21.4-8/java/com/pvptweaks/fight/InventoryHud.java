package com.pvptweaks.fight;

import com.pvptweaks.addon.AddonHud;
import com.pvptweaks.api.AddonContext;
import com.pvptweaks.api.ChoiceSetting;
import com.pvptweaks.api.HudAnchor;
import com.pvptweaks.api.HudCanvas;
import com.pvptweaks.api.HudElement;
import com.pvptweaks.api.PvpTweaksApi;
import com.pvptweaks.api.Setting;
import com.pvptweaks.api.SliderSetting;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** The inventory on the HUD, with the same items added up into one cell, and a warning when totems run low. */
public final class InventoryHud {
    private static final String COMPACT = "Compact";
    private static final String GRID = "Full Grid";
    private static final int CELL = 18;
    private static final int RED = 0xFFFF4B4B;
    private static final int YELLOW = 0xFFFFD84A;
    private static final String[][] SAMPLE = {
        {"minecraft:totem_of_undying", "2"}, {"minecraft:end_crystal", "128"}, {"minecraft:obsidian", "192"},
        {"minecraft:golden_apple", "64"}, {"minecraft:ender_pearl", "32"}, {"minecraft:experience_bottle", "128"}
    };

    private static final class Cell {
        final ItemStack stack;
        int count;

        Cell(ItemStack stack, int count) {
            this.stack = stack;
            this.count = count;
        }
    }

    private static HudElement hud;
    private static ChoiceSetting layout;
    private static SliderSetting columns;
    private static Setting<Boolean> hotbar;
    private static Setting<Boolean> background;
    private static Setting<Boolean> warn;
    private static SliderSetting warnCount;
    private static Setting<Boolean> warnHand;
    private static Setting<Boolean> warnSound;

    /** Updated every tick. In the grid an empty slot is an empty stack. */
    private static List<Cell> cells = List.of();
    private static boolean hadTotem;
    private static String warning;
    private static int warningColor;

    private InventoryHud() {}

    public static void register(AddonContext page) {
        page.description("Your inventory on the screen, without opening it.");

        hud = page.hud("inventory", "Inventory HUD", InventoryHud::render)
            .size(InventoryHud::width, InventoryHud::height)
            .defaultPosition(HudAnchor.BOTTOM_RIGHT, -4, -4)
            .defaultEnabled(false)
            .tooltip("Shows what is in your inventory while it is closed")
            .visibleWhen(() -> !cells.isEmpty() || warning != null);
        layout = page.choice("layout", "Layout", COMPACT, COMPACT, GRID)
            .tooltip("Compact adds the same items up into one cell. Full Grid shows every slot.");
        columns = page.slider("columns", "Items per Row", 1, 12, 6)
            .enabledWhen(() -> layout.is(COMPACT));
        hotbar = page.toggle("hotbar", "Include Hotbar", false);
        background = page.toggle("background", "Background", true);

        page.section("Low Totem Warning");
        warn = page.toggle("totem_warning", "Low Totem Warning", true)
            .tooltip("Warns you under the inventory when totems run low. It never moves items for you.");
        warnCount = page.slider("totem_warning_count", "Warn at Totems Left", 0, 10, 2).enabledWhen(warn::get);
        warnHand = page.toggle("totem_warning_hand", "Warn When Not in Hand", true)
            .tooltip("Also warn when you have totems, but none in either hand").enabledWhen(warn::get);
        warnSound = page.toggle("totem_warning_sound", "Warning Sound", false).enabledWhen(warn::get);

        PvpTweaksApi.onTick(InventoryHud::tick);
    }

    private static void tick() {
        Player self = Minecraft.getInstance().player;
        if (self == null) {
            cells = List.of();
            hadTotem = false;
            warning = null;
            return;
        }
        if (!hud.isEnabled()) {
            cells = List.of();
            warning = null;
            return;
        }
        int totems = 0;
        for (int i = 0; i < self.getInventory().getContainerSize(); i++) {
            ItemStack stack = self.getInventory().getItem(i);
            if (stack.is(Items.TOTEM_OF_UNDYING)) totems += stack.getCount();
        }
        checkTotems(self, totems);
        cells = layout.is(GRID) ? grid(self) : compact(self, totems);
    }

    /** Slots 9-35 are the inventory, 0-8 the hotbar. */
    private static List<Cell> grid(Player self) {
        List<Cell> result = new ArrayList<>();
        for (int i = 9; i < 36; i++) add(result, self.getInventory().getItem(i));
        if (hotbar.get()) for (int i = 0; i < 9; i++) add(result, self.getInventory().getItem(i));
        return result;
    }

    private static void add(List<Cell> list, ItemStack stack) {
        list.add(new Cell(stack.copy(), stack.getCount()));
    }

    /** Totems come first and count every totem the player has, also in the hotbar and the hands. */
    private static List<Cell> compact(Player self, int totems) {
        List<Cell> result = new ArrayList<>();
        if (totems > 0 || warning != null) result.add(new Cell(new ItemStack(Items.TOTEM_OF_UNDYING), totems));
        for (int i = hotbar.get() ? 0 : 9; i < 36; i++) {
            ItemStack stack = self.getInventory().getItem(i);
            if (stack.isEmpty() || stack.is(Items.TOTEM_OF_UNDYING)) continue;
            Cell same = null;
            for (Cell cell : result) {
                if (ItemStack.isSameItemSameComponents(cell.stack, stack)) same = cell;
            }
            if (same == null) add(result, stack);
            else same.count += stack.getCount();
        }
        return result;
    }

    private static void checkTotems(Player self, int count) {
        String before = warning;
        warning = null;
        if (self.isDeadOrDying()) {
            hadTotem = false;
            return;
        }
        if (count > 0) hadTotem = true;
        if (!warn.get() || !hadTotem || self.isSpectator()) return; // never had one: nothing to warn about

        boolean held = self.getMainHandItem().is(Items.TOTEM_OF_UNDYING) || self.getOffhandItem().is(Items.TOTEM_OF_UNDYING);
        if (count == 0) {
            warning = "No totems left!";
            warningColor = RED;
        } else if (!held && warnHand.get()) {
            warning = "No totem in hand!";
            warningColor = RED;
        } else if (count <= warnCount.getInt()) {
            warning = count + (count == 1 ? " totem left" : " totems left");
            warningColor = YELLOW;
        }
        if (warning != null && !warning.equals(before) && warnSound.get()) {
            self.playSound(SoundEvents.NOTE_BLOCK_PLING.value(), 1f, warningColor == RED ? 0.7f : 1.2f);
        }
    }

    // ── Drawing ───────────────────────────────────────────────────────────

    private static int cellCount() {
        return cells.isEmpty() && warning == null ? SAMPLE.length : cells.size();
    }

    private static int perRow() {
        return layout.is(GRID) && !cells.isEmpty() ? 9 : Math.max(1, Math.min(columns.getInt(), cellCount()));
    }

    /** Wider when a number needs it, so it does not touch the one next to it. */
    private static int cellWidth() {
        int width = CELL;
        if (cells.isEmpty() && warning == null) {
            for (String[] item : SAMPLE) width = Math.max(width, PvpTweaksApi.textWidth(item[1]) + 3);
        }
        for (Cell cell : cells) {
            if (cell.count > 99) width = Math.max(width, PvpTweaksApi.textWidth(String.valueOf(cell.count)) + 3);
        }
        return width;
    }

    private static int rows() {
        return (cellCount() + perRow() - 1) / perRow();
    }

    private static int width() {
        return Math.max(perRow() * cellWidth() + 2, warning == null ? 0 : PvpTweaksApi.textWidth(warning) + 6);
    }

    private static int height() {
        return rows() * CELL + 2 + (warning == null ? 0 : 11);
    }

    private static void render(HudCanvas canvas, boolean preview) {
        boolean sample = cells.isEmpty() && warning == null;
        if (sample && !preview) return;
        int perRow = perRow();
        int cellWidth = cellWidth();
        if (background.get()) canvas.fill(0, 0, canvas.width(), canvas.height(), 0x80101014);
        for (int i = 0; i < cellCount(); i++) {
            int x = 2 + i % perRow * cellWidth + cellWidth - CELL;
            int y = 2 + i / perRow * CELL;
            if (sample) {
                AddonHud.drawStack(canvas, AddonHud.stack(SAMPLE[i][0]), x, y, SAMPLE[i][1]);
                continue;
            }
            Cell cell = cells.get(i);
            if (cell.stack.isEmpty()) continue;
            boolean low = warning != null && cell.stack.is(Items.TOTEM_OF_UNDYING);
            if (low) canvas.fill(x - 1, y - 1, x + 17, y + 17, warningColor & 0x00FFFFFF | 0x70000000);
            AddonHud.drawStack(canvas, cell.stack, x, y, cell.count == 1 ? null : (low ? "\u00a7c" : "") + cell.count);
        }
        if (warning != null) canvas.centeredText(warning, canvas.width() / 2, canvas.height() - 10, warningColor);
    }
}
