package com.pvptweaks.gui;

import com.pvptweaks.config.PvpTweaksConfig;
import java.lang.reflect.Field;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.function.Consumer;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;

public class CrosshairAdjusterScreen extends Screen {

    private final Screen parent;
    private float fit = 1;
    private static final String[] STYLE_NAMES = {"Cross", "Dot", "T-Shape", "X-Cross"};
    private EditBox codeField;
    private String importStatus = "";
    private final IdentityHashMap<AbstractWidget, String> tooltips = new IdentityHashMap<>();
    private long flashUntil = 0;
    private ModernButtonWidget customBtn;
    private ModernButtonWidget colorBtn;

    private final Map<Field, Object> before = new HashMap<>();

    public CrosshairAdjusterScreen(Screen parent) {
        super(Component.literal("Crosshair Adjuster"));
        this.parent = parent;
        // remembered so Cancel and Escape can put things back
        for (Field f : PvpTweaksConfig.class.getFields()) {
            if (f.getName().startsWith("crosshair") || f.getName().equals("customCrosshairEnabled")) {
                try {
                    before.put(f, f.get(PvpTweaksConfig.get()));
                } catch (IllegalAccessException ignored) {}
            }
        }
    }

    @Override
    protected void init() {
        String text = (codeField != null) ? codeField.getValue() : "";

        this.clearWidgets();
        tooltips.clear();

        addToggles();
        addSliders();
        addColor();
        addCode(text);
        addBottomButtons();
        fit = UiFit.narrow(this);
    }

    private void addToggles() {
        PvpTweaksConfig cfg = PvpTweaksConfig.get();
        int cx = width / 2;
        customBtn = addTooltipped(cx - 190, 32, 90, 20,
                "Custom: " + (cfg.customCrosshairEnabled ? "§aON" : "§7OFF"),
                "Enable or disable the custom crosshair",
                () -> {
                    cfg.customCrosshairEnabled = !cfg.customCrosshairEnabled;
                    init();
                });

        var styleBtn = addTooltipped(cx - 95, 32, 90, 20,
                "Style: §e" + STYLE_NAMES[Math.max(0, Math.min(cfg.crosshairStyle, STYLE_NAMES.length - 1))],
                "Switch crosshair shape (Cross / Dot / T / X)",
                () -> {
                    cfg.crosshairStyle = (cfg.crosshairStyle + 1) % STYLE_NAMES.length;
                    init();
                });
        needsCustom(styleBtn);

        var dotBtn = addTooltipped(cx + 5, 32, 90, 20,
                "Dot: " + (cfg.crosshairDot ? "§aON" : "§7OFF"),
                "Toggle center dot on or off",
                () -> {
                    cfg.crosshairDot = !cfg.crosshairDot;
                    init();
                });
        needsCustom(dotBtn);

        var outlineBtn = addTooltipped(cx + 100, 32, 90, 20,
                "Outline: " + (cfg.crosshairOutline ? "§aON" : "§7OFF"),
                "Toggle black outline around arms",
                () -> {
                    cfg.crosshairOutline = !cfg.crosshairOutline;
                    init();
                });
        needsCustom(outlineBtn);
    }

    private void addSliders() {
        PvpTweaksConfig cfg = PvpTweaksConfig.get();
        addSliderRow(56, "Size", cfg.crosshairSize, 0.0, 30.0, 3.0f,
                v -> cfg.crosshairSize = v, "Arm length in pixels (at 1080p), or use the mouse wheel");
        addSliderRow(78, "Gap", cfg.crosshairGap, -10.0, 30.0, -2.0f,
                v -> cfg.crosshairGap = v, "Arm offset from center (negative = overlap)");
        addSliderRow(100, "Thickness", cfg.crosshairThickness, 0.0, 15.0, 1.0f,
                v -> cfg.crosshairThickness = v, "Arm width in pixels");
        addSliderRow(122, "Split", cfg.crosshairSplitDistance, 0.0, 10.0, 0.0f,
                v -> cfg.crosshairSplitDistance = v, "Extra outward offset for each arm");

        if (cfg.crosshairOutline) {
            addSliderRow(144, "Outline px", cfg.crosshairOutlineThickness, 0.5, 3.5, 1.0f,
                    v -> cfg.crosshairOutlineThickness = v, "Outline border thickness in pixels");
        }
    }

    private void addColor() {
        PvpTweaksConfig cfg = PvpTweaksConfig.get();
        int cx = width / 2;
        colorBtn = addTooltipped(cx + 5, 56, 160, 20, "Color",
                "Pick the color and opacity",
                () -> minecraft.setScreen(new ColorPickerScreen(this, color(cfg), picked -> {
                    cfg.crosshairAlpha = picked >>> 24;
                    cfg.crosshairRed = picked >> 16 & 255;
                    cfg.crosshairGreen = picked >> 8 & 255;
                    cfg.crosshairBlue = picked & 255;
                    importStatus = "";
                })));
        needsCustom(colorBtn);
        var colorReset = addTooltipped(cx + 168, 56, 22, 20, "↺",
                "Reset Color to default (green)",
                () -> {
                    cfg.crosshairRed = 0;
                    cfg.crosshairGreen = 255;
                    cfg.crosshairBlue = 0;
                    cfg.crosshairAlpha = 255;
                    init();
                });
        needsCustom(colorReset);
    }

    /** The field for a crosshair code, with Import and Export. */
    private void addCode(String text) {
        PvpTweaksConfig cfg = PvpTweaksConfig.get();
        int cx = width / 2;
        codeField = new EditBox(font, cx - 190, 192, 220, 18, Component.literal(""));
        codeField.setMaxLength(200);
        codeField.setHint(Component.literal("CS2 code (CSGO-... / CS...) or PVP1;..."));
        codeField.setValue(text);
        addRenderableWidget(codeField);

        addTooltipped(cx + 35, 191, 75, 20,
                "⬇ Import",
                "Import a CS2 share code or a PVP1 string",
                () -> {
                    String raw = codeField.getValue().trim();
                    if (raw.isEmpty()) {
                        importStatus = "§cNothing to import";
                        return;
                    }
                    boolean ok = importCode(raw, cfg);
                    importStatus = ok ? "§aImported!" : "§cInvalid format";
                    init();
                });

        addTooltipped(cx + 115, 191, 75, 20,
                "📋 Export",
                "Copy current settings as a PVP format string",
                () -> {
                    String code = exportPvpFormat(cfg);
                    minecraft.keyboardHandler.setClipboard(code);
                    importStatus = "§aCopied to clipboard!";
                });
    }

    private void addBottomButtons() {
        PvpTweaksConfig cfg = PvpTweaksConfig.get();
        int cx = width / 2;
        addTooltipped(cx - 160, height - 24, 100, 20,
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
        addTooltipped(cx - 50, height - 24, 100, 20,
                "Save & Close",
                "Save crosshair config to disk and close",
                () -> {
                    PvpTweaksConfig.save();
                    minecraft.setScreen(parent);
                });
        addTooltipped(cx + 60, height - 24, 100, 20,
                "Cancel",
                "Close without saving changes",
                this::onClose);
    }

    /** A slider with its reset button. */
    private void addSliderRow(int y, String label, float value, double min, double max, float normal,
            Consumer<Float> setter, String tip) {
        int cx = width / 2;
        addSlider(cx - 190, y, 160, label, value, min, max, false, v -> setter.accept(v.floatValue()),
                tip).active = PvpTweaksConfig.get().customCrosshairEnabled;
        needsCustom(addTooltipped(cx - 28, y, 22, 20, "↺",
                "Reset " + label.replace(" px", "") + " to default (" + normal + ")", () -> {
                    setter.accept(normal);
                    init();
                }));
    }

    /** Gray while the custom crosshair is off. A click on it then points at the button that turns it on. */
    private void needsCustom(ModernButtonWidget button) {
        button.active = PvpTweaksConfig.get().customCrosshairEnabled;
        if (!button.active) button.setOnDisabledClick(() -> flashUntil = System.currentTimeMillis() + 600);
    }

    private ModernButtonWidget addTooltipped(int x, int y, int w, int h, String label, String tip, Runnable action) {
        var btn = addRenderableWidget(new ModernButtonWidget(x, y, w, h, Component.literal(label), action));
        tooltips.put(btn, tip);
        return btn;
    }

    private CustomSliderWidget addSlider(int x, int y, int w, String label, double val, double min, double max,
            boolean isInt, Consumer<Double> setter, String tip) {
        var slider = addRenderableWidget(new CustomSliderWidget(x, y, w, 20, label, val, min, max, isInt, setter));
        tooltips.put(slider, tip);
        return slider;
    }

    private static boolean importCode(String text, PvpTweaksConfig cfg) {
        return CrosshairCodes.looksLikeShareCode(text) ? importShareCode(text, cfg) : importPvpFormat(text, cfg);
    }

    /** A crosshair code of CS2 or CS:GO. */
    private static boolean importShareCode(String text, PvpTweaksConfig cfg) {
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

    private static boolean importPvpFormat(String text, PvpTweaksConfig cfg) {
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
        return String.format(Locale.ROOT, "PVP1;%s;%s;%s;%s;%d;%d;%d;%d;%d;%d;%s;%d",
                fmt(cfg.crosshairSize), fmt(cfg.crosshairGap), fmt(cfg.crosshairThickness),
                fmt(cfg.crosshairOutlineThickness),
                cfg.crosshairRed, cfg.crosshairGreen, cfg.crosshairBlue, cfg.crosshairAlpha,
                cfg.crosshairStyle, cfg.crosshairDot ? 1 : 0, fmt(cfg.crosshairSplitDistance),
                cfg.crosshairOutline ? 1 : 0);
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
            int flashColor = ((int) (flashAlpha * 160) << 24) | 0xFFFF00;
            RenderUtils.drawRoundedOutline(ctx, customBtn.getX() - 2, customBtn.getY() - 2,
                    customBtn.getWidth() + 4, customBtn.getHeight() + 4, 10, 3, flashColor);
        }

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
        before.forEach((f, v) -> {
            try {
                f.set(PvpTweaksConfig.get(), v);
            } catch (IllegalAccessException ignored) {}
        });
        minecraft.setScreen(parent);
    }
}
