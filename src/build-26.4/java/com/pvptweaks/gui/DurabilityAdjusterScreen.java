package com.pvptweaks.gui;

import com.pvptweaks.config.PvpTweaksConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import com.mojang.blaze3d.platform.InputConstants;
import java.util.ArrayList;
import java.util.List;

public class DurabilityAdjusterScreen extends Screen {
    private final Screen parent;
    private boolean dragging = false;
    private double dragOffsetX, dragOffsetY;
    private List<ItemStack> sampleItems = null;

    public DurabilityAdjusterScreen(Screen parent) {
        super(Component.literal("Durability Adjuster"));
        this.parent = parent;
        if (!PvpTweaksConfig.get().durabilityHudEnabled) sampleItems = createSampleItems(); // nothing else to show
        DurabilityHudRenderer.sampleActive = (sampleItems != null);
    }

    @Override
    public void removed() {
        super.removed();
        DurabilityHudRenderer.sampleActive = false;
    }

    @Override
    protected void init() {
        PvpTweaksConfig cfg = PvpTweaksConfig.get();
        int btnY = height - 35;
        addRenderableWidget(new ModernButtonWidget(20, btnY - 23, 70, 20, Component.literal("Align: " + cfg.durabilityHudAlign), () -> {
            cfg.durabilityHudAlign = "vertical".equals(cfg.durabilityHudAlign) ? "horizontal" : "vertical";
            refresh();
        }));
        addRenderableWidget(new ModernButtonWidget(95, btnY - 23, 70, 20, Component.literal("Frame: " + (cfg.durabilityHudBackground ? "ON" : "OFF")), () -> {
            cfg.durabilityHudBackground = !cfg.durabilityHudBackground;
            refresh();
        }));
        addRenderableWidget(new ModernButtonWidget(170, btnY - 23, 70, 20, Component.literal("Exact: " + (cfg.durabilityHudShowExact ? "ON" : "OFF")), () -> {
            cfg.durabilityHudShowExact = !cfg.durabilityHudShowExact;
            refresh();
        }));
        addRenderableWidget(new ModernButtonWidget(width - 245, btnY, 75, 20, Component.literal(sampleItems == null ? "Armor Sample" : "\u2714 Sampled"), () -> {
            if (sampleItems == null) {
                sampleItems = createSampleItems();
                DurabilityHudRenderer.sampleActive = true;
            } else {
                sampleItems = null;
                DurabilityHudRenderer.sampleActive = false;
            }
            refresh();
        }));
        addRenderableWidget(new ModernButtonWidget(width - 160, btnY, 70, 20, Component.literal("Reset"), () -> {
            cfg.durabilityHudX = 5f; cfg.durabilityHudY = 5f; cfg.durabilityHudScalePct = 100;
        }));
        addRenderableWidget(new ModernButtonWidget(width - 85, btnY, 70, 20, Component.literal("Done"), () -> {
            PvpTweaksConfig.save(); minecraft.setScreenAndShow(parent);
        }));
    }

    private static List<ItemStack> createSampleItems() {
        List<ItemStack> list = new ArrayList<>();
        ItemStack helmet = new ItemStack(Items.NETHERITE_HELMET);
        helmet.setDamageValue((int)(helmet.getMaxDamage() * 0.25));
        list.add(helmet);

        ItemStack chest = new ItemStack(Items.NETHERITE_CHESTPLATE);
        chest.setDamageValue((int)(chest.getMaxDamage() * 0.92));
        list.add(chest);

        ItemStack legs = new ItemStack(Items.NETHERITE_LEGGINGS);
        legs.setDamageValue((int)(legs.getMaxDamage() * 0.15));
        list.add(legs);

        ItemStack boots = new ItemStack(Items.NETHERITE_BOOTS);
        boots.setDamageValue((int)(boots.getMaxDamage() * 0.60));
        list.add(boots);

        ItemStack sword = new ItemStack(Items.NETHERITE_SWORD);
        sword.setDamageValue((int)(sword.getMaxDamage() * 0.35));
        list.add(sword);

        ItemStack shield = new ItemStack(Items.SHIELD);
        shield.setDamageValue((int)(shield.getMaxDamage() * 0.50));
        list.add(shield);

        return list;
    }

    private void refresh() { this.clearWidgets(); this.init(); }

    private int hudItemCount() {
        return sampleItems != null ? sampleItems.size() : DurabilityHudRenderer.drawnCount;
    }

    private int hudStep(PvpTweaksConfig cfg) {
        return sampleItems != null ? DurabilityHudRenderer.step(font, sampleItems, cfg) : DurabilityHudRenderer.drawnStep;
    }

    /** How far the numbers may stick out next to the first and last item of a row. */
    private int hudSide(PvpTweaksConfig cfg) {
        return hudTop(cfg) == 0 ? 0 : 4 * cfg.durabilityHudScalePct / 100;
    }

    private int hudWidth(PvpTweaksConfig cfg) {
        int w = "vertical".equals(cfg.durabilityHudAlign) ? 44 : (hudItemCount() - 1) * hudStep(cfg) + 16;
        return w * cfg.durabilityHudScalePct / 100;
    }

    private int hudHeight(PvpTweaksConfig cfg) {
        int h = "vertical".equals(cfg.durabilityHudAlign) ? hudItemCount() * 20 - 4 : 16;
        return h * cfg.durabilityHudScalePct / 100;
    }

    /** Height of the numbers above the items when they are in a row. */
    private int hudTop(PvpTweaksConfig cfg) {
        return "vertical".equals(cfg.durabilityHudAlign) || !cfg.durabilityHudShowExact ? 0 : 10 * cfg.durabilityHudScalePct / 100;
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor context) {
        int mouseX = context.mouseX();
        int mouseY = context.mouseY();
        float delta = context.partialTicks();
        RenderUtils.drawGradientRect(context, 0, 0, width, 40, 0x88000000, 0x00000000);
        RenderUtils.drawGradientRect(context, 0, height - 50, width, 50, 0x00000000, 0x88000000);
        context.centeredText(font, Component.literal("\u00a7lDURABILITY HUD ADJUSTER"), width / 2, 10, UiPalette.ACCENT_BLUE);
        context.centeredText(font, Component.literal("Drag to move, scroll to resize (" + PvpTweaksConfig.get().durabilityHudScalePct + "%), arrows to nudge"), width / 2, 22, UiPalette.TEXT_SECONDARY);
        PvpTweaksConfig cfg = PvpTweaksConfig.get();
        int hudX = (int) (width * (cfg.durabilityHudX / 100.0f));
        int hudY = (int) (height * (cfg.durabilityHudY / 100.0f));
        int hw = hudWidth(cfg);
        int hh = hudHeight(cfg);
        int top = hudTop(cfg);
        int side = hudSide(cfg);
        RenderUtils.drawOutline(context, hudX - side - 5, hudY - top - 5, hw + side * 2 + 10, hh + top + 10, 1, dragging ? UiPalette.ACCENT_BLUE : 0x80FFFFFF);

        if (sampleItems != null) {
            HudScale.push(context, hudX, hudY, cfg.durabilityHudScalePct / 100.0f);
            renderSampleItems(context, 0, 0, cfg);
            HudScale.pop(context);
        }

        super.extractRenderState(context);
    }

    private void renderSampleItems(GuiGraphicsExtractor context, int x, int y, PvpTweaksConfig cfg) {
        int step = hudStep(cfg);
        int offset = 0;
        for (ItemStack stack : sampleItems) {
            int ix = x;
            int iy = y;
            if ("vertical".equals(cfg.durabilityHudAlign)) iy += offset;
            else ix += offset;

            if (cfg.durabilityHudBackground) {
                context.fill(ix, iy, ix + 16, iy + 16, 0x55000000);
                context.fill(ix, iy, ix + 16, iy + 1, 0x88FFFFFF);
                context.fill(ix, iy + 15, ix + 16, iy + 16, 0x88000000);
                context.fill(ix, iy, ix + 1, iy + 16, 0x88FFFFFF);
                context.fill(ix + 15, iy, ix + 16, iy + 16, 0x88000000);
            }

            boolean low = stack.isDamageableItem() && stack.getDamageValue() > (stack.getMaxDamage() * 0.9);
            if (low) {
                context.fill(ix, iy, ix + 16, iy + 16, 0x33FF0000);
            }

            context.item(stack, ix, iy);
            context.itemDecorations(minecraft.font, stack, ix, iy);

            if (cfg.durabilityHudShowExact && stack.isDamageableItem()) {
                int dur = stack.getMaxDamage() - stack.getDamageValue();
                String text = String.valueOf(dur);
                int col = low ? 0xFFFF5555 : 0xFFFFFFFF;
                int tw = minecraft.font.width(text);
                int tx, ty;
                if ("vertical".equals(cfg.durabilityHudAlign)) {
                    tx = ix + 18;
                    ty = iy + 4;
                } else {
                    tx = ix + 8 - tw / 2;
                    ty = iy - 10;
                }
                context.text(minecraft.font, text, tx, ty, col);
            }

            offset += step;
        }
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent click, boolean doubled) {
        if (super.mouseClicked(click, doubled)) return true; // buttons first
        PvpTweaksConfig cfg = PvpTweaksConfig.get();
        int hudX = (int) (width * (cfg.durabilityHudX / 100.0f));
        int hudY = (int) (height * (cfg.durabilityHudY / 100.0f));
        int hw = hudWidth(cfg);
        int hh = hudHeight(cfg);
        if (click.x() >= hudX - 10 && click.x() <= hudX + hw + 10 && click.y() >= hudY - hudTop(cfg) - 10 && click.y() <= hudY + hh + 10) {
            dragging = true;
            dragOffsetX = click.x() - hudX;
            dragOffsetY = click.y() - hudY;
            return true;
        }
        return false;
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent click, double deltaX, double deltaY) {
        if (dragging) {
            PvpTweaksConfig cfg = PvpTweaksConfig.get();
            cfg.durabilityHudX = (float) Math.clamp(((click.x() - dragOffsetX) * 100.0) / width, 0, 95);
            cfg.durabilityHudY = (float) Math.clamp(((click.y() - dragOffsetY) * 100.0) / height, 0, 95);
            return true;
        }
        return super.mouseDragged(click, deltaX, deltaY);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontal, double vertical) {
        if (vertical == 0) return false;
        PvpTweaksConfig cfg = PvpTweaksConfig.get();
        cfg.durabilityHudScalePct = Math.clamp(cfg.durabilityHudScalePct + (vertical > 0 ? 10 : -10), 50, 300);
        return true;
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent click) { dragging = false; return super.mouseReleased(click); }

    @Override
    public boolean keyPressed(KeyEvent input) {
        PvpTweaksConfig cfg = PvpTweaksConfig.get();
        float step = 0.1f;
        if (input.key() == InputConstants.KEY_UP) { cfg.durabilityHudY -= step; }
        else if (input.key() == InputConstants.KEY_DOWN) { cfg.durabilityHudY += step; }
        else if (input.key() == InputConstants.KEY_LEFT) { cfg.durabilityHudX -= step; }
        else if (input.key() == InputConstants.KEY_RIGHT) { cfg.durabilityHudX += step; }
        else if (input.key() == InputConstants.KEY_ESCAPE || input.key() == InputConstants.KEY_H) {
            PvpTweaksConfig.save(); minecraft.setScreenAndShow(parent); return true;
        }
        cfg.durabilityHudX = Math.clamp(cfg.durabilityHudX, 0, 100);
        cfg.durabilityHudY = Math.clamp(cfg.durabilityHudY, 0, 100);
        return super.keyPressed(input);
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor context) {
        // Empty override to remove background blur/shading
    }

    @Override public boolean isPauseScreen() { return false; }
}
