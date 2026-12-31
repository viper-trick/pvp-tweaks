package com.pvptweaks.glint;

import com.pvptweaks.addon.AddonManager;
import com.pvptweaks.addon.SettingImpl;
import com.pvptweaks.api.AddonContext;
import com.pvptweaks.api.Setting;
import net.minecraft.client.Minecraft;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.item.enchantment.ItemEnchantments;

/** Gives your Density and Breach maces an enchantment glint in their own color. */
public final class MaceGlint {
    public static final int NONE = 0;
    public static final int DENSITY = 1;
    public static final int BREACH = 2;

    /** The glint of the item whose model is being put together right now. */
    public static int building = NONE;
    /** The glint of the item being drawn right now. */
    public static int drawing = NONE;

    private static final ResourceLocation[] TEXTURES = {
        null,
        ResourceLocation.fromNamespaceAndPath("pvptweaks", "glint/density"),
        ResourceLocation.fromNamespaceAndPath("pvptweaks", "glint/breach"),
    };
    /** The color each texture was made with; 0 while it does not exist yet. */
    private static final int[] LOADED = new int[3];

    private static Setting<Boolean> enabled;
    private static Setting<Integer> density;
    private static Setting<Integer> breach;

    private MaceGlint() {}

    public static void register(AddonContext page) {
        page.description("Tell your Density and Breach maces apart by the color of their glint.");
        enabled = page.toggle("enabled", "Colored Mace Glint", false)
                .tooltip(
                        "Density and Breach maces get an enchantment glint in their own color. Only your own maces change");
        density = page.color("density", "Density", 0xFFFF7A00).enabledWhen(enabled::get)
                .tooltip("The glint of maces with Density");
        breach = page.color("breach", "Breach", 0xFF00D5FF).enabledWhen(enabled::get)
                .tooltip("The glint of maces with Breach");
        ((SettingImpl.Color) density).icon(() -> sample(Enchantments.DENSITY));
        ((SettingImpl.Color) breach).icon(() -> sample(Enchantments.BREACH));
        AddonManager.onTick(MaceGlint::tick);
    }

    /** Makes the glint textures, and makes them again when a color changes. */
    private static void tick() {
        if (!enabled.get()) return;
        update(DENSITY, density.get() | 0xFF000000);
        update(BREACH, breach.get() | 0xFF000000);
    }

    private static void update(int kind, int color) {
        if (LOADED[kind] == color) return;
        GlintTextures.load(TEXTURES[kind], color);
        LOADED[kind] = color;
    }

    public static ResourceLocation texture(int kind) { return TEXTURES[kind]; }

    /** Which glint an item gets. Other players' maces always keep Minecraft's own. */
    public static int of(ItemStack stack, ItemDisplayContext context, Object owner) {
        if (!stack.is(Items.MACE) || enabled == null || !enabled.get()) return NONE;
        boolean mine = context == ItemDisplayContext.GUI || context.firstPerson()
                || owner != null && owner == Minecraft.getInstance().player;
        if (!mine) return NONE;
        ItemEnchantments enchantments = stack.getEnchantments();
        int densityLevel = 0;
        int breachLevel = 0;
        for (Holder<Enchantment> enchantment : enchantments.keySet()) {
            if (enchantment.is(Enchantments.DENSITY)) densityLevel = enchantments.getLevel(enchantment);
            else if (enchantment.is(Enchantments.BREACH)) breachLevel = enchantments.getLevel(enchantment);
        }
        if (densityLevel == 0 && breachLevel == 0) return NONE;
        int kind = densityLevel >= breachLevel ? DENSITY : BREACH;
        return LOADED[kind] == 0 ? NONE : kind;
    }

    /** A mace to show next to its color. Enchantments only exist inside a world. */
    private static ItemStack sample(ResourceKey<Enchantment> enchantment) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return ItemStack.EMPTY;
        ItemStack mace = new ItemStack(Items.MACE);
        mc.level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).get(enchantment)
                .ifPresent(holder -> mace.enchant(holder, 1));
        return mace;
    }

    /** Minecraft squares the glint when it adds it, so the root keeps the color you picked. */
    static int recolor(int pixel, int color) {
        int light = Math.max(pixel >> 16 & 255, Math.max(pixel >> 8 & 255, pixel & 255));
        return pixel & 0xFF000000 | channel(light, color >> 16) << 16 | channel(light, color >> 8) << 8
                | channel(light, color);
    }

    private static int channel(int light, int color) {
        return (int) Math.round(light * Math.sqrt((color & 255) / 255.0));
    }
}
