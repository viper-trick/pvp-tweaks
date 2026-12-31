package com.pvptweaks.addon;

import com.pvptweaks.config.PvpTweaksConfig;
import com.pvptweaks.gui.ColorPickerScreen;
import com.pvptweaks.gui.ModernButtonWidget;
import com.pvptweaks.gui.RenderUtils;
import com.pvptweaks.gui.UiPalette;
import com.pvptweaks.gui.UiStyle;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** The page of one addon, built from what it registered. */
public class AddonSettingsScreen extends Screen {
    private static final int COLUMN = 224;
    private static final int ROW = 24;
    private static final int SECTION = 22;
    private static final int TOP = 50;

    private final Screen parent;
    private final AddonEntry addon;
    private double scroll;
    private final List<Label> labels = new ArrayList<>();
    private final List<Swatch> swatches = new ArrayList<>();
    private final Map<AbstractWidget, String> tooltips = new IdentityHashMap<>();

    private record Label(String text, int y) {}
    private record Swatch(int x, int y, SettingImpl.Color setting) {}

    public AddonSettingsScreen(Screen parent, AddonEntry addon) {
        super(Component.literal(addon.name()));
        this.parent = parent;
        this.addon = addon;
    }

    private int bottom() { return height - 36; }

    private int contentHeight() {
        int h = addon.isSwitchable() ? ROW + 6 : 0;
        for (AddonEntry.Row row : addon.rows()) h += row instanceof AddonEntry.Section ? SECTION : ROW;
        return h;
    }

    @Override
    protected void init() {
        labels.clear();
        swatches.clear();
        tooltips.clear();
        int maxScroll = Math.max(0, contentHeight() - (bottom() - TOP));
        scroll = Math.max(0, Math.min(scroll, maxScroll));

        int x = width / 2 - COLUMN / 2;
        int y = TOP - (int) scroll;
        if (addon.isSwitchable()) {
            if (y >= TOP - 2 && y + 20 <= bottom()) {
                tip(button(x, y, COLUMN, addon.name() + ": " + (addon.isEnabled() ? "§aON" : "§cOFF"),
                        () -> addon.setEnabled(!addon.isEnabled())),
                        addon.isEnabled() ? "Turns off everything in this addon" : "Everything in this addon is off");
            }
            y += ROW + 6;
        }
        for (AddonEntry.Row row : addon.rows()) {
            if (row instanceof AddonEntry.Section section) {
                if (y + 10 >= TOP && y + 14 <= bottom()) labels.add(new Label(section.title(), y + 8));
                y += SECTION;
                continue;
            }
            if (y >= TOP - 2 && y + 20 <= bottom()) {
                int first = children().size();
                addRow(row, x, y);
                if (!addon.isEnabled()) children().subList(first, children().size()).forEach(AddonSettingsScreen::gray);
            }
            y += ROW;
        }

        int by = height - 28;
        tip(addRenderableWidget(
                new ModernButtonWidget(x, by, COLUMN / 2 - 4, 20, Component.literal("Reset all"), () -> {
                    AddonManager.resetAddon(addon);
                    AddonManager.checkChanges();
                    rebuildWidgets();
                })), "Every setting of " + addon.name() + " back to its default");
        addRenderableWidget(new ModernButtonWidget(x + COLUMN / 2 + 4, by, COLUMN / 2 - 4, 20,
                Component.literal("Done"), this::onClose));
    }

    /** A row of an addon that is off: still readable, but it does nothing. */
    private static void gray(Object child) {
        if (!(child instanceof AbstractWidget widget)) return;
        widget.active = false;
        widget.setMessage(Component.literal(widget.getMessage().getString().replaceAll("§.", "")).withColor(0x888888));
    }

    private void addRow(AddonEntry.Row row, int x, int y) {
        switch (row) {
            case AddonEntry.SettingRow r -> addSetting(r.setting(), x, y);
            case AddonEntry.ButtonRow b ->
                tip(button(x, y, COLUMN, b.label(), () -> run(b.label(), b.action())), b.tooltip());
            case AddonEntry.ScreenRow s -> button(x, y, COLUMN, s.label(), () -> openAddonScreen(s));
            case AddonEntry.HudRow h -> addHud(h.element(), x, y);
            case AddonEntry.Section ignored -> {}
        }
    }

    private void addSetting(SettingImpl<?> setting, int x, int y) {
        int w = COLUMN - 24;
        boolean enabled = setting.isEnabled();
        ModernButtonWidget[] reset = new ModernButtonWidget[1];
        AbstractWidget widget;
        if (setting instanceof SettingImpl.Toggle t) {
            widget = button(x, y, w, t.label() + ": " + (t.stored() ? "§aON" : "§cOFF"),
                    () -> t.setWithoutSaving(!t.stored()));
        } else if (setting instanceof SettingImpl.Choice c) {
            widget = button(x, y, w, c.label() + ": §e" + c.stored(), () -> c.setWithoutSaving(c.next()));
        } else if (setting instanceof SettingImpl.Slider s) {
            widget = addRenderableWidget(new AddonSliderWidget(x, y, w, s, () -> {
                if (reset[0] != null) reset[0].active = !s.isDefault();
            }));
        } else if (setting instanceof SettingImpl.Color c) {
            widget = button(x, y, w, c.label(), () -> minecraft.setScreenAndShow(
                    new ColorPickerScreen(this, c.stored(), c::setWithoutSaving)));
            swatches.add(new Swatch(x + w - 22, y + 5, c));
        } else {
            return;
        }
        widget.active = enabled;
        if (!enabled) widget.setMessage(
                Component.literal(widget.getMessage().getString().replaceAll("§.", "")).withColor(0x888888));
        tip(widget, setting.tooltipText());
        reset[0] = button(x + w + 4, y, 20, "↺", () -> resetToDefault(setting));
        reset[0].active = enabled && !setting.isDefault();
        tip(reset[0], "Reset " + setting.label() + " to default");
    }

    private static <T> void resetToDefault(SettingImpl<T> setting) { setting.setWithoutSaving(setting.defaultValue()); }

    private void addHud(HudElementImpl element, int x, int y) {
        int w = COLUMN - 24 - 64;
        tip(button(x, y, w, element.label() + ": " + (element.isSwitchedOn() ? "§aON" : "§cOFF"),
                () -> element.setEnabledWithoutSaving(!element.isSwitchedOn())), element.tooltipText());
        tip(button(x + w + 4, y, 60, "Move...", () -> minecraft.setScreenAndShow(new AddonHudScreen(this, addon))),
                "Drag the HUD elements of " + addon.name()
                        + " to move them, scroll to resize. Or double-click one on the screen");
        ModernButtonWidget reset = button(x + COLUMN - 20, y, 20, "↺", element::resetPlacement);
        reset.active = !element.isDefaultPlacement();
        tip(reset, "Put " + element.label() + " back in its default spot and size");
    }

    private ModernButtonWidget button(int x, int y, int w, String label, Runnable action) {
        return addRenderableWidget(new ModernButtonWidget(x, y, w, 20, Component.literal(label), () -> {
            action.run();
            rebuildWidgets();
        }));
    }

    private void tip(AbstractWidget widget, String text) {
        if (widget != null && text != null && !text.isBlank()) tooltips.put(widget, text);
    }

    private void run(String what, Runnable action) {
        try {
            action.run();
        } catch (Throwable t) {
            AddonManager.LOGGER.error("[PVP Tweaks] Button '{}' of {} failed", what, addon.modId(), t);
        }
    }

    private void openAddonScreen(AddonEntry.ScreenRow row) {
        try {
            Object screen = row.factory().create(this);
            if (screen instanceof Screen s) {
                minecraft.setScreenAndShow(s);
            } else {
                AddonManager.LOGGER.error("[PVP Tweaks] '{}' of {} did not return a Screen", row.label(),
                        addon.modId());
            }
        } catch (Throwable t) {
            AddonManager.LOGGER.error("[PVP Tweaks] Could not open '{}' of {}", row.label(), addon.modId(), t);
        }
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontal, double vertical) {
        if (super.mouseScrolled(mouseX, mouseY, horizontal, vertical)) return true;
        scroll -= vertical * ROW;
        rebuildWidgets();
        return true;
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor ctx) {
        int mx = ctx.mouseX();
        int my = ctx.mouseY();
        RenderUtils.drawGradientRect(ctx, 0, 0, width, height, UiPalette.GRADIENT_START, UiPalette.GRADIENT_END);
        ctx.centeredText(font, Component.literal("§l" + addon.name().toUpperCase(Locale.ROOT)), width / 2, 12,
                UiStyle.highlight());
        String about = addon.descriptionText().isBlank() ? "Version " + addon.version() : addon.descriptionText();
        ctx.centeredText(font, Component.literal(font.plainSubstrByWidth(about, width - 40)), width / 2, 26,
                UiPalette.TEXT_SECONDARY);
        for (Label label : labels) {
            ctx.text(font, Component.literal("§l" + label.text()), width / 2 - COLUMN / 2, label.y(),
                    addon.isEnabled() ? UiStyle.highlight() : 0xFF888888);
        }
        super.extractRenderState(ctx);
        for (Swatch swatch : swatches) {
            int color = swatch.setting().stored();
            ctx.fill(swatch.x() - 1, swatch.y() - 1, swatch.x() + 17, swatch.y() + 11, 0xFF000000);
            ctx.fill(swatch.x(), swatch.y(), swatch.x() + 16, swatch.y() + 10, color | 0xFF000000);
            if (swatch.setting().icon != null) ctx.item(swatch.setting().icon.get(), swatch.x() - 22, swatch.y() - 3);
        }
        if (scroll < contentHeight() - (bottom() - TOP)) {
            ctx.text(font, Component.literal("§7Scroll for more"), width / 2 + COLUMN / 2 + 8, bottom() - 10,
                    UiPalette.TEXT_SECONDARY);
        }
        for (Map.Entry<AbstractWidget, String> entry : tooltips.entrySet()) {
            if (entry.getKey().isHovered()) {
                drawTooltip(ctx, entry.getValue(), mx, my);
                break;
            }
        }
    }

    private void drawTooltip(GuiGraphicsExtractor ctx, String text, int mx, int my) {
        int tw = font.width(text);
        int tx = Math.max(3, Math.min(mx - tw / 2, width - tw - 3));
        int ty = Math.max(3, my - 22);
        RenderUtils.tooltip(ctx, tx, ty, tw);
        ctx.text(font, Component.literal(text), tx, ty, 0xFFFFFFFF);
    }

    @Override
    public void onClose() {
        PvpTweaksConfig.save();
        AddonManager.checkChanges();
        minecraft.setScreenAndShow(parent);
    }
}
