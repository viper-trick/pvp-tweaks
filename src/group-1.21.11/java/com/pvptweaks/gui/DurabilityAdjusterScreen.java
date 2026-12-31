package com.pvptweaks.gui;

import com.pvptweaks.config.PvpTweaksConfig;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.lwjgl.glfw.GLFW;

public class DurabilityAdjusterScreen extends Screen {
    private final Screen parent;
    private boolean dragging = false;
    private double dragOffsetX, dragOffsetY;
    private List<ItemStack> sampleItems = null;
    private DurabilityHudRenderer.Area sampleArea;

    public DurabilityAdjusterScreen(Screen parent) {
        super(Component.literal("Durability Adjuster"));
        this.parent = parent;
        if (!PvpTweaksConfig.get().durabilityHudEnabled || DurabilityHudRenderer.drawn == null)
            sampleItems = createSampleItems(); // nothing else to show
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
        addRenderableWidget(new ModernButtonWidget(20, btnY - 23, 70, 20,
                (Component) Component.literal("Align: " + cfg.durabilityHudAlign), () -> {
                    cfg.durabilityHudAlign = "vertical".equals(cfg.durabilityHudAlign) ? "horizontal" : "vertical";
                    refresh();
                }));
        addRenderableWidget(new ModernButtonWidget(95, btnY - 23, 70, 20,
                (Component) Component.literal("Frame: " + (cfg.durabilityHudBackground ? "ON" : "OFF")), () -> {
                    cfg.durabilityHudBackground = !cfg.durabilityHudBackground;
                    refresh();
                }));
        addRenderableWidget(new ModernButtonWidget(170, btnY - 23, 70, 20,
                (Component) Component.literal("Exact: " + (cfg.durabilityHudShowExact ? "ON" : "OFF")), () -> {
                    cfg.durabilityHudShowExact = !cfg.durabilityHudShowExact;
                    refresh();
                }));
        addRenderableWidget(new ModernButtonWidget(width - 245, btnY, 75, 20,
                (Component) Component.literal(sampleItems == null ? "Armor Sample" : "✔ Sampled"), () -> {
                    if (sampleItems == null) {
                        sampleItems = createSampleItems();
                        DurabilityHudRenderer.sampleActive = true;
                    } else {
                        sampleItems = null;
                        DurabilityHudRenderer.sampleActive = false;
                    }
                    refresh();
                }));
        addRenderableWidget(
                new ModernButtonWidget(width - 160, btnY, 70, 20, (Component) Component.literal("Reset"), () -> {
                    cfg.durabilityHudX = 5f;
                    cfg.durabilityHudY = 5f;
                    cfg.durabilityHudScalePct = 100;
                }));
        addRenderableWidget(
                new ModernButtonWidget(width - 85, btnY, 70, 20, (Component) Component.literal("Done"), () -> {
                    PvpTweaksConfig.save();
                    minecraft.setScreen(parent);
                }));
    }

    static List<ItemStack> createSampleItems() {
        List<ItemStack> list = new ArrayList<>();
        ItemStack helmet = new ItemStack(Items.NETHERITE_HELMET);
        helmet.setDamageValue((int) (helmet.getMaxDamage() * 0.25));
        list.add(helmet);

        ItemStack chest = new ItemStack(Items.NETHERITE_CHESTPLATE);
        chest.setDamageValue((int) (chest.getMaxDamage() * 0.92));
        list.add(chest);

        ItemStack legs = new ItemStack(Items.NETHERITE_LEGGINGS);
        legs.setDamageValue((int) (legs.getMaxDamage() * 0.15));
        list.add(legs);

        ItemStack boots = new ItemStack(Items.NETHERITE_BOOTS);
        boots.setDamageValue((int) (boots.getMaxDamage() * 0.60));
        list.add(boots);

        ItemStack sword = new ItemStack(Items.NETHERITE_SWORD);
        sword.setDamageValue((int) (sword.getMaxDamage() * 0.35));
        list.add(sword);

        ItemStack shield = new ItemStack(Items.SHIELD);
        shield.setDamageValue((int) (shield.getMaxDamage() * 0.50));
        list.add(shield);

        return list;
    }

    private void refresh() {
        this.clearWidgets();
        this.init();
    }

    /** Where the HUD or its sample is now, or null when there is nothing to move. */
    private DurabilityHudRenderer.Area area() {
        return sampleItems != null ? sampleArea : DurabilityHudRenderer.drawn;
    }

    /** Puts the first item at this place. What does not fit moves back onto the screen when it is drawn. */
    private void moveTo(double x, double y) {
        PvpTweaksConfig cfg = PvpTweaksConfig.get();
        cfg.durabilityHudX = (float) Math.max(0, Math.min(x * 100 / width, 100));
        cfg.durabilityHudY = (float) Math.max(0, Math.min(y * 100 / height, 100));
    }

    @Override
    public void render(GuiGraphics context, int mouseX, int mouseY, float delta) {
        RenderUtils.drawGradientRect(context, 0, 0, width, 40, 0x88000000, 0x00000000);
        RenderUtils.drawGradientRect(context, 0, height - 50, width, 50, 0x00000000, 0x88000000);
        context.drawCenteredString(font, Component.literal("§lDURABILITY HUD ADJUSTER"), width / 2, 10,
                UiStyle.highlight());
        context.drawCenteredString(font, Component.literal("Drag to move, scroll to resize ("
                + PvpTweaksConfig.get().durabilityHudScalePct + "%), arrows to nudge"), width / 2, 22,
                UiPalette.TEXT_SECONDARY);
        PvpTweaksConfig cfg = PvpTweaksConfig.get();
        if (sampleItems != null)
            sampleArea = DurabilityHudRenderer.draw(context, font, sampleItems, cfg, width, height, true);
        DurabilityHudRenderer.Area a = area();
        if (a != null) {
            int left = Math.max(0, a.left() - 2), top = Math.max(0, a.top() - 2);
            RenderUtils.drawOutline(context, left, top, Math.min(width, a.right() + 2) - left,
                    Math.min(height, a.bottom() + 2) - top, 1, dragging ? UiStyle.highlight() : 0x80FFFFFF);
        }

        super.render(context, mouseX, mouseY, delta);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent click, boolean doubled) {
        if (super.mouseClicked(click, doubled)) return true; // buttons first
        DurabilityHudRenderer.Area a = area();
        if (a != null && click.x() >= a.left() - 5 && click.x() <= a.right() + 5 && click.y() >= a.top() - 5
                && click.y() <= a.bottom() + 5) {
            dragging = true;
            dragOffsetX = click.x() - a.x();
            dragOffsetY = click.y() - a.y();
            return true;
        }
        return false;
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent click, double deltaX, double deltaY) {
        if (dragging) {
            moveTo(click.x() - dragOffsetX, click.y() - dragOffsetY);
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
    public boolean mouseReleased(MouseButtonEvent click) {
        dragging = false;
        return super.mouseReleased(click);
    }

    @Override
    public boolean keyPressed(KeyEvent input) {
        int dx = 0, dy = 0;
        if (input.key() == GLFW.GLFW_KEY_UP) {
            dy = -1;
        } else if (input.key() == GLFW.GLFW_KEY_DOWN) {
            dy = 1;
        } else if (input.key() == GLFW.GLFW_KEY_LEFT) {
            dx = -1;
        } else if (input.key() == GLFW.GLFW_KEY_RIGHT) {
            dx = 1;
        } else if (input.key() == GLFW.GLFW_KEY_ESCAPE || input.key() == GLFW.GLFW_KEY_H) {
            PvpTweaksConfig.save();
            minecraft.setScreen(parent);
            return true;
        } else return super.keyPressed(input);
        if (area() != null) moveTo(area().x() + dx, area().y() + dy);
        return true;
    }

    @Override
    public void renderBackground(GuiGraphics context, int mouseX, int mouseY, float delta) {
        // No blur and no shading, so the game view stays clear
    }

    @Override
    public boolean isPauseScreen() { return false; }
}
