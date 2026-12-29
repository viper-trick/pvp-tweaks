package com.pvptweaks.gui;

import com.pvptweaks.config.PvpTweaksConfig;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;

public class CrosshairAdjusterScreen extends Screen {

    private final Screen parent;
    private float fit = 1;
    private static final String[] STYLE_NAMES = { "Cross", "Dot", "T-Shape", "X-Cross" };
    private EditBox codeField;
    private String importStatus = "";
    private final java.util.IdentityHashMap<AbstractWidget, String> tooltips = new java.util.IdentityHashMap<>();
    private long flashUntil = 0;
    private ModernButtonWidget customBtn;
    private ModernButtonWidget colorBtn;

    private final java.util.Map<java.lang.reflect.Field, Object> before = new java.util.HashMap<>();

    public CrosshairAdjusterScreen(Screen parent) {
        super(Component.literal("Crosshair Adjuster"));
        this.parent = parent;
        // remembered so Cancel and Escape can put things back
        for (java.lang.reflect.Field f : PvpTweaksConfig.class.getFields()) {
            if (f.getName().startsWith("crosshair") || f.getName().equals("customCrosshairEnabled")) {
                try { before.put(f, f.get(PvpTweaksConfig.get())); } catch (IllegalAccessException ignored) {}
            }
        }
    }

    @Override
    protected void init() {
        String existingText = (codeField != null) ? codeField.getValue() : "";

        this.clearWidgets();
        tooltips.clear();
        PvpTweaksConfig cfg = PvpTweaksConfig.get();

        boolean customOff = !cfg.customCrosshairEnabled;

        int cx = this.width / 2;
        int btnH = 20;
        int sldH = 20;

        // ── TOP TOGGLES ROW (Y = 32) ──
        Runnable flashCustom = () -> flashUntil = System.currentTimeMillis() + 600;
        customBtn = addTooltipped(cx - 190, 32, 90, btnH,
            "Custom: " + (cfg.customCrosshairEnabled ? "§aON" : "§7OFF"),
            "Enable or disable the custom crosshair",
            () -> { cfg.customCrosshairEnabled = !cfg.customCrosshairEnabled; init(); });

        var styleBtn = addTooltipped(cx - 95, 32, 90, btnH,
            "Style: §e" + STYLE_NAMES[Math.max(0, Math.min(cfg.crosshairStyle, STYLE_NAMES.length-1))],
            "Switch crosshair shape (Cross / Dot / T / X)",
            () -> { cfg.crosshairStyle = (cfg.crosshairStyle + 1) % STYLE_NAMES.length; init(); });
        styleBtn.active = !customOff;
        if (customOff) styleBtn.setOnDisabledClick(flashCustom);

        var dotBtn = addTooltipped(cx + 5, 32, 90, btnH,
            "Dot: " + (cfg.crosshairDot ? "§aON" : "§7OFF"),
            "Toggle center dot on or off",
            () -> { cfg.crosshairDot = !cfg.crosshairDot; init(); });
        dotBtn.active = !customOff;
        if (customOff) dotBtn.setOnDisabledClick(flashCustom);

        var outlineBtn = addTooltipped(cx + 100, 32, 90, btnH,
            "Outline: " + (cfg.crosshairOutline ? "§aON" : "§7OFF"),
            "Toggle black outline around arms",
            () -> { cfg.crosshairOutline = !cfg.crosshairOutline; init(); });
        outlineBtn.active = !customOff;
        if (customOff) outlineBtn.setOnDisabledClick(flashCustom);

        // ── SLIDERS ──
        var sizeSld = addSlider(cx - 190, 56, 160, "Size", cfg.crosshairSize, 0.0, 30.0, false,
            v -> cfg.crosshairSize = v.floatValue(), "Arm length in pixels (at 1080p), or use the mouse wheel");
        sizeSld.active = !customOff;
        var sizeReset = addTooltipped(cx - 28, 56, 22, sldH, "↺",
            "Reset Size to default (3.0)",
            () -> { cfg.crosshairSize = 3.0f; init(); });
        sizeReset.active = !customOff;
        if (customOff) sizeReset.setOnDisabledClick(flashCustom);

        var gapSld = addSlider(cx - 190, 78, 160, "Gap", cfg.crosshairGap, -10.0, 30.0, false,
            v -> cfg.crosshairGap = v.floatValue(), "Arm offset from center (negative = overlap)");
        gapSld.active = !customOff;
        var gapReset = addTooltipped(cx - 28, 78, 22, sldH, "↺",
            "Reset Gap to default (-2.0)",
            () -> { cfg.crosshairGap = -2.0f; init(); });
        gapReset.active = !customOff;
        if (customOff) gapReset.setOnDisabledClick(flashCustom);

        var thickSld = addSlider(cx - 190, 100, 160, "Thickness", cfg.crosshairThickness, 0.0, 15.0, false,
            v -> cfg.crosshairThickness = v.floatValue(), "Arm width in pixels");
        thickSld.active = !customOff;
        var thickReset = addTooltipped(cx - 28, 100, 22, sldH, "↺",
            "Reset Thickness to default (1.0)",
            () -> { cfg.crosshairThickness = 1.0f; init(); });
        thickReset.active = !customOff;
        if (customOff) thickReset.setOnDisabledClick(flashCustom);

        var splitSld = addSlider(cx - 190, 122, 160, "Split", cfg.crosshairSplitDistance, 0.0, 10.0, false,
            v -> cfg.crosshairSplitDistance = v.floatValue(), "Extra outward offset for each arm");
        splitSld.active = !customOff;
        var splitReset = addTooltipped(cx - 28, 122, 22, sldH, "↺",
            "Reset Split to default (0.0)",
            () -> { cfg.crosshairSplitDistance = 0.0f; init(); });
        splitReset.active = !customOff;
        if (customOff) splitReset.setOnDisabledClick(flashCustom);

        if (cfg.crosshairOutline) {
            var outlineSld = addSlider(cx - 190, 144, 160, "Outline px", cfg.crosshairOutlineThickness, 0.5, 3.5, false,
                v -> cfg.crosshairOutlineThickness = v.floatValue(), "Outline border thickness in pixels");
            outlineSld.active = !customOff;
            var outlineReset = addTooltipped(cx - 28, 144, 22, sldH, "↺",
                "Reset Outline to default (1.0)",
                () -> { cfg.crosshairOutlineThickness = 1.0f; init(); });
            outlineReset.active = !customOff;
            if (customOff) outlineReset.setOnDisabledClick(flashCustom);
        }

        // RIGHT Column (color, with the preview below it)
        colorBtn = addTooltipped(cx + 5, 56, 160, btnH, "Color",
            "Pick the color and opacity",
            () -> minecraft.setScreen(new ColorPickerScreen(this, color(cfg), picked -> {
                cfg.crosshairAlpha = picked >>> 24;
                cfg.crosshairRed = picked >> 16 & 255;
                cfg.crosshairGreen = picked >> 8 & 255;
                cfg.crosshairBlue = picked & 255;
                importStatus = "";
            })));
        colorBtn.active = !customOff;
        var colorReset = addTooltipped(cx + 168, 56, 22, btnH, "↺",
            "Reset Color to default (green)",
            () -> {
                cfg.crosshairRed = 0;
                cfg.crosshairGreen = 255;
                cfg.crosshairBlue = 0;
                cfg.crosshairAlpha = 255;
                init();
            });
        colorReset.active = !customOff;
        if (customOff) {
            colorBtn.setOnDisabledClick(flashCustom);
            colorReset.setOnDisabledClick(flashCustom);
        }

        // ── IMPORT/EXPORT ──
        int bottomY = 190;
        codeField = new EditBox(font, cx - 190, bottomY + 2, 220, 18, Component.literal(""));
        codeField.setMaxLength(200);
        codeField.setHint(Component.literal("CS2 code (CSGO-... / CS...) or PVP1;..."));
        codeField.setValue(existingText);
        addRenderableWidget(codeField);

        int btnY = bottomY + 1;
        addTooltipped(cx + 35, btnY, 75, btnH,
            "⬇ Import",
            "Import a CS2 share code or a PVP1 string",
            () -> {
                String raw = codeField.getValue().trim();
                if (raw.isEmpty()) { importStatus = "§cNothing to import"; return; }
                boolean ok = importPvpFormat(raw, cfg);
                importStatus = ok ? "§aImported!" : "§cInvalid format";
                init();
            });

        addTooltipped(cx + 115, btnY, 75, btnH,
            "📋 Export",
            "Copy current settings as a PVP format string",
            () -> {
                String code = exportPvpFormat(cfg);
                minecraft.keyboardHandler.setClipboard(code);
                importStatus = "§aCopied to clipboard!";
            });

        addTooltipped(cx - 160, this.height - 24, 100, btnH,
            "↺ Reset All",
            "Restore all crosshair settings to defaults",
            () -> {
                cfg.crosshairSize = 3.0f;
                cfg.crosshairGap = -2.0f;
                cfg.crosshairThickness = 1.0f;
                cfg.crosshairOutlineThickness = 1.0f;
                cfg.crosshairRed = 0;
                cfg.crosshairGreen = 255;
                cfg.crosshairBlue = 0;
                cfg.crosshairAlpha = 255;
                cfg.crosshairDot = false;
                cfg.crosshairOutline = false;
                cfg.crosshairStyle = 0;
                cfg.crosshairSplitDistance = 0.0f;
                cfg.crosshairFollowRecoil = false;
                cfg.crosshairFixedGap = false;
                cfg.crosshairGapUseWeapon = false;
                cfg.crosshairSplitSizeRatio = 0.0f;
                importStatus = "§eReset crosshair settings";
                init();
            });

        // ── SAVE & CANCEL ──
        int bY = this.height - 24;
        addTooltipped(cx - 50, bY, 100, btnH,
            "Save & Close",
            "Save crosshair config to disk and close",
            () -> { PvpTweaksConfig.save(); minecraft.setScreen(parent); });
        addTooltipped(cx + 60, bY, 100, btnH,
            "Cancel",
            "Close without saving changes",
            () -> onClose());
        fit = UiFit.narrow(this);
    }

    private ModernButtonWidget addTooltipped(int x, int y, int w, int h, String label, String tip, Runnable action) {
        var btn = addRenderableWidget(new ModernButtonWidget(x, y, w, h, Component.literal(label), action));
        tooltips.put(btn, tip);
        return btn;
    }

    private CustomSliderWidget addSlider(int x, int y, int w, String label, double val, double min, double max,
                                         boolean isInt, java.util.function.Consumer<Double> setter, String tip) {
        var slider = addRenderableWidget(new CustomSliderWidget(x, y, w, 20, label, val, min, max, isInt, setter));
        tooltips.put(slider, tip);
        return slider;
    }

    private static boolean importPvpFormat(String text, PvpTweaksConfig cfg) {
        if (CrosshairCodes.looksLikeShareCode(text)) {
            CrosshairCodes.Result r = CrosshairCodes.decode(text);
            if (r == null) return false;
            cfg.crosshairSize = Math.min(r.size, 30f);
            cfg.crosshairGap = Math.max(-10f, Math.min(r.gap, 30f));
            cfg.crosshairThickness = Math.min(r.thickness, 15f);
            cfg.crosshairOutline = r.outline;
            cfg.crosshairOutlineThickness = Math.max(0.5f, Math.min(r.outlineThickness, 3.5f));
            cfg.crosshairRed = r.red;
            cfg.crosshairGreen = r.green;
            cfg.crosshairBlue = r.blue;
            cfg.crosshairAlpha = r.alpha;
            cfg.crosshairDot = r.dot;
            cfg.crosshairStyle = r.tShape ? 2 : 0;
            cfg.crosshairSplitDistance = 0f;
            cfg.crosshairSplitSizeRatio = 0f;
            cfg.crosshairFollowRecoil = r.followRecoil;
            cfg.crosshairFixedGap = false;
            cfg.crosshairGapUseWeapon = false;
            cfg.customCrosshairEnabled = true;
            return true;
        }
        String[] parts = text.trim().split(";");
        if (parts.length < 12 || !parts[0].equals("PVP1")) return false;
        try {
            // the whole code is checked first, so a broken one changes nothing
            for (int i = 1; i < 12; i++) {
                if (i >= 5 && i <= 10) Integer.parseInt(parts[i]);
                else if (!Float.isFinite(Float.parseFloat(parts[i]))) return false;
            }
            cfg.crosshairSize = Float.parseFloat(parts[1]);
            cfg.crosshairGap = Float.parseFloat(parts[2]);
            cfg.crosshairThickness = Float.parseFloat(parts[3]);
            cfg.crosshairOutlineThickness = Float.parseFloat(parts[4]);
            cfg.crosshairRed = Integer.parseInt(parts[5]);
            cfg.crosshairGreen = Integer.parseInt(parts[6]);
            cfg.crosshairBlue = Integer.parseInt(parts[7]);
            cfg.crosshairAlpha = Integer.parseInt(parts[8]);
            cfg.crosshairStyle = Integer.parseInt(parts[9]);
            cfg.crosshairDot = Integer.parseInt(parts[10]) != 0;
            cfg.crosshairSplitDistance = Float.parseFloat(parts[11]);
            if (parts.length > 12) cfg.crosshairOutline = parts[12].equals("1");
            cfg.crosshairSize = Math.max(0f, Math.min(cfg.crosshairSize, 30f));
            cfg.crosshairGap = Math.max(-10f, Math.min(cfg.crosshairGap, 30f));
            cfg.crosshairThickness = Math.max(0f, Math.min(cfg.crosshairThickness, 15f));
            cfg.crosshairOutlineThickness = Math.max(0.5f, Math.min(cfg.crosshairOutlineThickness, 3.5f));
            cfg.crosshairSplitDistance = Math.max(0f, Math.min(cfg.crosshairSplitDistance, 10f));
            cfg.crosshairRed = Math.max(0, Math.min(cfg.crosshairRed, 255));
            cfg.crosshairGreen = Math.max(0, Math.min(cfg.crosshairGreen, 255));
            cfg.crosshairBlue = Math.max(0, Math.min(cfg.crosshairBlue, 255));
            cfg.crosshairAlpha = Math.max(0, Math.min(cfg.crosshairAlpha, 255));
            cfg.crosshairStyle = Math.max(0, Math.min(cfg.crosshairStyle, STYLE_NAMES.length - 1));
            cfg.customCrosshairEnabled = true;
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    private static String exportPvpFormat(PvpTweaksConfig cfg) {
        return String.format(java.util.Locale.ROOT, "PVP1;%s;%s;%s;%s;%d;%d;%d;%d;%d;%d;%s;%d",
            fmt(cfg.crosshairSize), fmt(cfg.crosshairGap), fmt(cfg.crosshairThickness),
            fmt(cfg.crosshairOutlineThickness),
            cfg.crosshairRed, cfg.crosshairGreen, cfg.crosshairBlue, cfg.crosshairAlpha,
            cfg.crosshairStyle, cfg.crosshairDot ? 1 : 0, fmt(cfg.crosshairSplitDistance), cfg.crosshairOutline ? 1 : 0);
    }

    private static int color(PvpTweaksConfig cfg) {
        return cfg.crosshairAlpha << 24 | cfg.crosshairRed << 16 | cfg.crosshairGreen << 8 | cfg.crosshairBlue;
    }

    private static String fmt(float v) {
        if (v == (int) v) return String.valueOf((int) v);
        return String.valueOf(v);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontal, double vertical) {
        if (vertical == 0) return false;
        PvpTweaksConfig cfg = PvpTweaksConfig.get();
        if (!cfg.customCrosshairEnabled) {
            flashUntil = System.currentTimeMillis() + 600;
            return true;
        }
        cfg.crosshairSize = Math.clamp(Math.round(cfg.crosshairSize * 2 + (vertical > 0 ? 1 : -1)) / 2f, 0f, 30f);
        init();
        return true;
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == GLFW.GLFW_KEY_ESCAPE) {
            if (codeField != null && codeField.isFocused()) {
                codeField.setFocused(false);
                return true;
            }
            onClose();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    /** Part of the background, so 1.21.4-1.21.5 does not blur it. */
    @Override
    public void renderBackground(GuiGraphics ctx, int mouseX, int mouseY, float delta) {
        super.renderBackground(ctx, mouseX, mouseY, delta);
        RenderUtils.drawGradientRect(ctx, 0, 0, this.width, this.height,
            UiPalette.GRADIENT_START, UiPalette.GRADIENT_END);

        ctx.drawCenteredString(font,
            Component.literal("§lCrosshair Adjuster"), this.width / 2, 10, UiStyle.highlight());

        if (!importStatus.isEmpty()) {
            ctx.drawCenteredString(font,
                Component.literal(importStatus), this.width / 2, 22, 0xFFFFFFFF);
        }

        int prevW = (int) (185 * fit), prevH = 106;
        int px = this.width / 2 + Math.round(5 * fit);
        int py = 80;
        RenderUtils.list(ctx, px, py, prevW, prevH);
    }

    @Override
    public void render(GuiGraphics ctx, int mouseX, int mouseY, float delta) {
        super.render(ctx, mouseX, mouseY, delta);

        int prevW = (int) (185 * fit), prevH = 106;
        int px = this.width / 2 + Math.round(5 * fit);
        int py = 80;
        PvpTweaksConfig cfg = PvpTweaksConfig.get();
        float s = (float) this.minecraft.getWindow().getGuiScale();
        ctx.enableScissor(px + 1, py + 1, px + prevW - 1, py + prevH - 1);
        ctx.pose().pushPose();
        ctx.pose().scale(1.0f / s, 1.0f / s, 1.0f);
        int cx = Math.round((px + prevW / 2.0f) * s);
        int cy = Math.round((py + prevH / 2.0f) * s);
        float pixelScale = (float) minecraft.getWindow().getHeight() / 1080.0f;
        CrosshairRenderer.drawNative(ctx, cx, cy, cfg, pixelScale);
        ctx.pose().popPose();
        ctx.disableScissor();

        int sx = colorBtn.getX() + colorBtn.getWidth() - 17, sy = colorBtn.getY() + 4;
        ctx.fill(sx, sy, sx + 12, sy + 12, 0xFF000000);
        ctx.fill(sx + 1, sy + 1, sx + 11, sy + 11, color(cfg));

        if (flashUntil > System.currentTimeMillis()) {
            float flashAlpha = Math.min(1f, (flashUntil - System.currentTimeMillis()) / 600f);
            int flashColor = ((int)(flashAlpha * 160) << 24) | 0xFFFF00;
            RenderUtils.drawRoundedOutline(ctx, customBtn.getX() - 2, customBtn.getY() - 2,
                customBtn.getWidth() + 4, customBtn.getHeight() + 4, 10, 3, flashColor);
        }

        // ── TOOLTIP ON HOVER ──
        AbstractWidget hovered = null;
        for (AbstractWidget cw : tooltips.keySet()) {
            if (cw.isHovered()) {
                hovered = cw;
                break;
            }
        }
        if (hovered != null && !importStatus.contains("Imported") && !importStatus.contains("Reset")) {
            renderTooltip(ctx, tooltips.get(hovered), mouseX, mouseY);
        }
    }

    private void renderTooltip(GuiGraphics ctx, String text, int mx, int my) {
        int tw = font.width(text);
        int tx = Math.max(3, Math.min(mx - tw / 2, width - tw - 3));
        int ty = Math.max(3, my - 22);
        RenderUtils.tooltip(ctx, tx, ty, tw);
        ctx.drawString(font, Component.literal(text), tx, ty, 0xFFFFFFFF);
    }

    @Override
    public void onClose() {
        before.forEach((f, v) -> { try { f.set(PvpTweaksConfig.get(), v); } catch (IllegalAccessException ignored) {} });
        minecraft.setScreen(parent);
    }
}
