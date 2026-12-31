package com.pvptweaks.addon;

import com.mojang.blaze3d.vertex.PoseStack;
import com.pvptweaks.api.HudCanvas;
import com.pvptweaks.api.PvpTweaksApi;
import com.pvptweaks.gui.AllHudsScreen;
import java.util.HashMap;
import java.util.Map;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.item.ItemStack;

/** Draws the HUD elements of addons. This file differs between Minecraft versions; the API does not. */
public final class AddonHud {
    private static final Map<String, ItemStack> ITEMS = new HashMap<>();

    private AddonHud() {}

    public static void register() { HudRenderCallback.EVENT.register((graphics, delta) -> render(graphics)); }

    public static boolean hudHidden(Minecraft client) { return client.options.hideGui; }

    static Screen screen(Minecraft client) { return client.screen; }

    public static void render(GuiGraphics graphics) {
        Minecraft client = Minecraft.getInstance();
        if (client.player == null || hudHidden(client)) return;
        if (screen(client) instanceof AddonHudScreen || AllHudsScreen.isShown()) return; // it draws its own preview
        int sw = client.getWindow().getGuiScaledWidth();
        int sh = client.getWindow().getGuiScaledHeight();
        for (HudElementImpl element : AddonManager.drawnElements()) {
            if (element.failed || !element.isEnabled() || !element.visibleNow()) continue;
            draw(graphics, element, element.box(sw, sh), false);
        }
    }

    /** Draws one element at its box. A renderer that throws is switched off for the session. */
    public static void draw(GuiGraphics graphics, HudElementImpl element, HudElementImpl.Box box, boolean preview) {
        if (element.failed) return;
        PoseStack pose = graphics.pose();
        pose.pushPose();
        try {
            pose.translate(box.x(), box.y(), 0f);
            float scale = element.scalePercent() / 100f;
            pose.scale(scale, scale, 1f);
            element.renderer().render(new Canvas(graphics, element), preview);
        } catch (Throwable t) {
            element.failed = true;
            AddonManager.LOGGER.error("[PVP Tweaks] HUD element '{}' of {} failed and was turned off until restart",
                    element.key(), element.owner().modId(), t);
        } finally {
            pose.popPose();
        }
    }

    /** Draws a stack with its durability bar, and {@code count} in place of its own count (null for none). */
    public static void drawStack(HudCanvas canvas, ItemStack stack, int x, int y, String count) {
        if (stack.isEmpty()) return;
        GuiGraphics graphics = (GuiGraphics) canvas.graphics();
        graphics.renderItem(stack, x, y);
        graphics.renderItemDecorations(Minecraft.getInstance().font, stack, x, y, count == null ? "" : count);
    }

    /**
     * Draws the off hand's slot from next to the hotbar around a 16x16 item. It is the game's own picture, so resource
     * packs change it too.
     */
    public static void drawSlot(GuiGraphics graphics, int x, int y) {
        graphics.blitSprite(RenderType::guiTextured, ResourceLocation.withDefaultNamespace("hud/hotbar_offhand_left"),
                x - 3, y - 4, 29, 24); // its right side is empty
    }

    /** Draws the 18x18 icon of an effect. */
    public static void drawEffect(HudCanvas canvas, Holder<MobEffect> holder, int x, int y) {
        GuiGraphics graphics = (GuiGraphics) canvas.graphics();
        // The texture itself: 1.21.4 and 1.21.5 keep the icons in different places, but the file is the same
        holder.unwrapKey().ifPresent(key -> graphics.blit(RenderType::guiTextured,
                key.location().withPath(path -> "textures/mob_effect/" + path + ".png"), x, y, 0, 0, 18, 18, 18, 18));
    }

    /** The effect with this id, or null when there is none. */
    public static Holder<MobEffect> effect(String id) {
        return BuiltInRegistries.MOB_EFFECT.get(ResourceLocation.parse(id)).orElse(null);
    }

    /** The item with this id, or an empty stack when it is unknown or items are not ready yet. */
    public static ItemStack stack(String id) {
        ItemStack cached = ITEMS.get(id);
        if (cached != null) return cached;
        try {
            ResourceLocation parsed = ResourceLocation.tryParse(id);
            ItemStack stack = parsed == null ? ItemStack.EMPTY
                    : BuiltInRegistries.ITEM.getOptional(parsed).map(ItemStack::new).orElse(ItemStack.EMPTY);
            ITEMS.put(id, stack);
            return stack;
        } catch (RuntimeException e) {
            return ItemStack.EMPTY; // item data may not be ready outside a world; try again next frame
        }
    }

    static int opaque(int color) { return (color >>> 24) == 0 ? color | 0xFF000000 : color; }

    private record Canvas(GuiGraphics g, HudElementImpl element) implements HudCanvas {
        private static Minecraft mc() { return Minecraft.getInstance(); }

        @Override
        public int width() { return element.baseWidth(); }

        @Override
        public int height() { return element.baseHeight(); }

        @Override
        public int screenWidth() { return mc().getWindow().getGuiScaledWidth(); }

        @Override
        public int screenHeight() { return mc().getWindow().getGuiScaledHeight(); }

        @Override
        public void text(String text, int x, int y, int color) { text(text, x, y, color, true); }

        @Override
        public void text(String text, int x, int y, int color, boolean shadow) {
            g.drawString(mc().font, text, x, y, opaque(color), shadow);
        }

        @Override
        public void centeredText(String text, int centerX, int y, int color) {
            text(text, centerX - textWidth(text) / 2, y, color, true);
        }

        @Override
        public int textWidth(String text) { return mc().font.width(text); }

        @Override
        public int lineHeight() { return mc().font.lineHeight; }

        @Override
        public void fill(int x1, int y1, int x2, int y2, int color) { g.fill(x1, y1, x2, y2, opaque(color)); }

        @Override
        public void outline(int x, int y, int width, int height, int color) {
            fill(x, y, x + width, y + 1, color);
            fill(x, y + height - 1, x + width, y + height, color);
            fill(x, y + 1, x + 1, y + height - 1, color);
            fill(x + width - 1, y + 1, x + width, y + height - 1, color);
        }

        @Override
        public void item(String itemId, int x, int y) {
            ItemStack stack = stack(itemId);
            if (!stack.isEmpty()) g.renderItem(stack, x, y);
        }

        @Override
        public int accentColor() { return PvpTweaksApi.accentColor(); }

        @Override
        public Object graphics() { return g; }
    }
}
