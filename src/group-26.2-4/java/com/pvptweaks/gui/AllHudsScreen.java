package com.pvptweaks.gui;

import com.mojang.blaze3d.platform.InputConstants;
import com.pvptweaks.addon.AddonEntry;
import com.pvptweaks.addon.AddonHud;
import com.pvptweaks.addon.AddonManager;
import com.pvptweaks.addon.AddonSettingsScreen;
import com.pvptweaks.addon.HudElementImpl;
import com.pvptweaks.config.PvpTweaksConfig;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/**
 * Every HUD of the mod and of its addons where it is on the screen, the ones that are off in gray.
 * Drag to move, scroll to resize, right-click for a menu, double-click to turn on or off.
 */
public class AllHudsScreen extends Screen {
    private static final long DOUBLE_CLICK = 300;
    private static final int BAR = 58; // the title and the buttons
    private static final int BAR_Y = 34;
    private static final int MENU_W = 100, MENU_ROW = 22;

    /** What "Turn All Off" turned off, so the same button can bring it back. */
    private static final Set<String> turnedOff = new HashSet<>();
    private static boolean shown;

    private final Screen parent;
    private final List<Hud> huds = new ArrayList<>();
    private final List<ModernButtonWidget> bar = new ArrayList<>(), menuButtons = new ArrayList<>();
    private final Deque<Runnable> undo = new ArrayDeque<>();
    private Object lastChange;
    private long lastChangeTime;

    private Hud selected, menu;
    private int menuX, menuY, barY = BAR_Y;
    private boolean dragging, moved, unsaved;
    private double dragX, dragY;
    private Hud lastClicked;
    private long lastClick;

    /** True while this screen is open: it draws every HUD itself. */
    public static boolean isShown() { return shown; }

    private record Box(int x, int y, int w, int h) {
        boolean contains(double px, double py) {
            return px >= x - 2 && px <= x + w + 2 && py >= y - 2 && py <= y + h + 2;
        }
    }

    private abstract static class Hud {
        final String id, name, about;
        /** Part of PvP Tweaks and not of an addon. */
        boolean own = true;
        /** Where it was drawn last. Null while it cannot be drawn. */
        Box box;

        Hud(String id, String name, String about) {
            this.id = id;
            this.name = name;
            this.about = about == null ? "" : about;
        }

        abstract boolean on();

        abstract void set(boolean on);

        abstract Screen settings(Screen parent);

        abstract Box draw(GuiGraphicsExtractor ctx, int width, int height);

        /** The point that {@link #moveTo} places. */
        int x() { return box.x; }
        int y() { return box.y; }

        abstract void moveTo(int x, int y, int width, int height);

        abstract int size();

        abstract void resize(int percent);

        abstract boolean isMoved();

        abstract void reset();

        /** Brings back what it is now. Nothing to do for the ones stored with the addon settings. */
        Runnable save() {
            return () -> {};
        }
    }

    public AllHudsScreen(Screen parent) {
        super(Component.literal("All HUDs"));
        this.parent = parent;
        huds.add(new Cps());
        addPage(AddonManager.keystrokesPage(), true);
        huds.add(new Lunge());
        huds.add(new Durability());
        addPage(AddonManager.inventoryPage(), true);
        addPage(AddonManager.potionPage(), true);
        addPage(AddonManager.fightPage(), true);
        for (AddonEntry addon : AddonManager.addons()) if (addon.isEnabled()) addPage(addon, false);
    }

    private void addPage(AddonEntry page, boolean own) {
        for (HudElementImpl element : page.huds()) {
            Hud hud = new Element(page, element);
            hud.own = own;
            huds.add(hud);
        }
    }

    // The HUDs
    /** A place in percent that is this exact pixel again after rounding. */
    private static float percent(int pixel, int screen) {
        return Math.max(0, pixel + 0.25f) * 100f / screen;
    }

    private static final class Element extends Hud {
        private final AddonEntry page;
        private final HudElementImpl element;

        Element(AddonEntry page, HudElementImpl element) {
            super(page.modId() + "/" + element.key(), element.label(), element.tooltipText());
            this.page = page;
            this.element = element;
        }

        @Override
        boolean on() { return element.isEnabled(); }

        @Override
        void set(boolean on) { element.setEnabledWithoutSaving(on); }

        @Override
        Screen settings(Screen parent) { return new AddonSettingsScreen(parent, page); }

        @Override
        Box draw(GuiGraphicsExtractor ctx, int width, int height) {
            HudElementImpl.Box b = element.box(width, height);
            AddonHud.draw(ctx, element, b, true);
            return element.failed ? null : new Box(b.x(), b.y(), b.width(), b.height());
        }

        @Override
        void moveTo(int x, int y, int width, int height) { element.moveTo(x, y, width, height); }

        @Override
        int size() { return element.scalePercent(); }

        @Override
        void resize(int percent) { element.setScalePercent(percent); }

        @Override
        boolean isMoved() { return !element.isDefaultPlacement(); }

        @Override
        void reset() { element.resetPlacement(); }
    }

    private static final class Cps extends Hud {
        private static final PvpTweaksConfig NORMAL = new PvpTweaksConfig();

        Cps() { super("cps", "CPS", "Your clicks per second"); }

        private static String text() { return PvpTweaksConfig.get().cpsShowLabel ? "L: 0  R: 0" : "0 | 0"; }
        private static int textWidth() {
            return Math.round(Minecraft.getInstance().font.width(text()) * PvpTweaksConfig.get().cpsScale);
        }

        /** The game draws it wherever it is, so growing at the edge would push it off the screen. */
        void keepInside(int width, int height) {
            PvpTweaksConfig cfg = PvpTweaksConfig.get();
            int maxX = Math.max(0, width - textWidth()), maxY = Math.max(0, height - Math.round(8 * cfg.cpsScale));
            if ((int) (width * cfg.cpsX / 100f) > maxX) cfg.cpsX = percent(maxX, width);
            if ((int) (height * cfg.cpsY / 100f) > maxY) cfg.cpsY = percent(maxY, height);
        }

        @Override
        boolean on() { return PvpTweaksConfig.get().cpsEnabled; }

        @Override
        void set(boolean on) { PvpTweaksConfig.get().cpsEnabled = on; }

        @Override
        Screen settings(Screen parent) { return new CpsScreen(parent); }

        @Override
        Box draw(GuiGraphicsExtractor ctx, int width, int height) {
            PvpTweaksConfig cfg = PvpTweaksConfig.get();
            var font = Minecraft.getInstance().font;
            String text = text();
            int w = textWidth(), h = Math.round(8 * cfg.cpsScale);
            int x = (int) (width * cfg.cpsX / 100f), y = (int) (height * cfg.cpsY / 100f);
            HudScale.push(ctx, x, y, cfg.cpsScale);
            ctx.text(font, text, 0, 0, cfg.cpsRainbow ? CpsHudRenderer.getRainbowColor() : cfg.cpsColor, cfg.cpsShadow);
            HudScale.pop(ctx);
            return new Box(x, y, w, h);
        }

        @Override
        void moveTo(int x, int y, int width, int height) {
            PvpTweaksConfig cfg = PvpTweaksConfig.get();
            cfg.cpsX = percent(Math.max(0, Math.min(x, width - box.w)), width);
            cfg.cpsY = percent(Math.max(0, Math.min(y, height - box.h)), height);
        }

        @Override
        int size() { return Math.round(PvpTweaksConfig.get().cpsScale * 100); }

        @Override
        void resize(int percent) { PvpTweaksConfig.get().cpsScale = Math.max(50, Math.min(300, percent)) / 100f; }

        @Override
        boolean isMoved() {
            PvpTweaksConfig cfg = PvpTweaksConfig.get();
            return cfg.cpsX != NORMAL.cpsX || cfg.cpsY != NORMAL.cpsY || cfg.cpsScale != NORMAL.cpsScale;
        }

        @Override
        void reset() {
            PvpTweaksConfig cfg = PvpTweaksConfig.get();
            cfg.cpsX = NORMAL.cpsX;
            cfg.cpsY = NORMAL.cpsY;
            cfg.cpsScale = NORMAL.cpsScale;
        }

        @Override
        Runnable save() {
            PvpTweaksConfig c = PvpTweaksConfig.get();
            boolean on = c.cpsEnabled;
            float x = c.cpsX, y = c.cpsY, scale = c.cpsScale;
            return () -> {
                c.cpsEnabled = on;
                c.cpsX = x;
                c.cpsY = y;
                c.cpsScale = scale;
            };
        }
    }

    private static final class Durability extends Hud {
        private static final PvpTweaksConfig NORMAL = new PvpTweaksConfig();
        private List<ItemStack> sample;
        private DurabilityHudRenderer.Area area;

        Durability() {
            super("durability", "Durability HUD", "Your armor and held items, with the durability they have left");
        }

        @Override
        boolean on() { return PvpTweaksConfig.get().durabilityHudEnabled; }

        @Override
        void set(boolean on) { PvpTweaksConfig.get().durabilityHudEnabled = on; }

        @Override
        Screen settings(Screen parent) { return new DurabilityScreen(parent); }

        @Override
        Box draw(GuiGraphicsExtractor ctx, int width, int height) {
            PvpTweaksConfig cfg = PvpTweaksConfig.get();
            List<ItemStack> items = DurabilityHudRenderer.shownItems(cfg);
            if (items.isEmpty())
                items = sample == null ? sample = DurabilityAdjusterScreen.createSampleItems() : sample;
            area = DurabilityHudRenderer.draw(ctx, Minecraft.getInstance().font, items, cfg, width, height, false);
            return new Box(area.left(), area.top(), area.right() - area.left(), area.bottom() - area.top());
        }

        @Override
        int x() { return area.x(); }

        @Override
        int y() { return area.y(); }

        @Override
        void moveTo(int x, int y, int width, int height) {
            PvpTweaksConfig.get().durabilityHudX = Math.min(100f, percent(x, width));
            PvpTweaksConfig.get().durabilityHudY = Math.min(100f, percent(y, height));
        }

        @Override
        int size() { return PvpTweaksConfig.get().durabilityHudScalePct; }

        @Override
        void resize(int percent) { PvpTweaksConfig.get().durabilityHudScalePct = Math.max(50, Math.min(300, percent)); }

        @Override
        boolean isMoved() {
            PvpTweaksConfig cfg = PvpTweaksConfig.get();
            return cfg.durabilityHudX != NORMAL.durabilityHudX || cfg.durabilityHudY != NORMAL.durabilityHudY
                    || cfg.durabilityHudScalePct != NORMAL.durabilityHudScalePct;
        }

        @Override
        void reset() {
            PvpTweaksConfig cfg = PvpTweaksConfig.get();
            cfg.durabilityHudX = NORMAL.durabilityHudX;
            cfg.durabilityHudY = NORMAL.durabilityHudY;
            cfg.durabilityHudScalePct = NORMAL.durabilityHudScalePct;
        }

        @Override
        Runnable save() {
            PvpTweaksConfig c = PvpTweaksConfig.get();
            boolean on = c.durabilityHudEnabled;
            float x = c.durabilityHudX, y = c.durabilityHudY;
            int scale = c.durabilityHudScalePct;
            return () -> {
                c.durabilityHudEnabled = on;
                c.durabilityHudX = x;
                c.durabilityHudY = y;
                c.durabilityHudScalePct = scale;
            };
        }
    }

    private static final class Lunge extends Hud {
        private static final PvpTweaksConfig NORMAL = new PvpTweaksConfig();

        Lunge() {
            super("lunge", "Lunge Counter",
                    "Lunges your hunger still allows, with a Lunge spear in your hotbar, in survival");
        }

        @Override
        boolean on() { return PvpTweaksConfig.get().lungeCounterEnabled; }

        @Override
        void set(boolean on) { PvpTweaksConfig.get().lungeCounterEnabled = on; }

        @Override
        Screen settings(Screen parent) { return new LungeScreen(parent); }

        @Override
        Box draw(GuiGraphicsExtractor ctx, int width, int height) {
            var client = Minecraft.getInstance();
            LungeHudRenderer.Box b = LungeHudRenderer.box(client, PvpTweaksConfig.get(), "5", false);
            LungeHudRenderer.draw(ctx, client, PvpTweaksConfig.get(), b, LungeHudRenderer.sampleIcon(), "5",
                    0xFF55FF55);
            return new Box(b.x(), b.y(), b.width(), b.height());
        }

        @Override
        void moveTo(int x, int y, int width, int height) {
            PvpTweaksConfig cfg = PvpTweaksConfig.get();
            cfg.lungeCounterCustomPos = true;
            cfg.lungeCounterX = percent(Math.max(0, Math.min(x, width - box.w)), width);
            cfg.lungeCounterY = percent(Math.max(0, Math.min(y, height - box.h)), height);
        }

        @Override
        int size() { return PvpTweaksConfig.get().lungeCounterScalePct; }

        @Override
        void resize(int percent) { PvpTweaksConfig.get().lungeCounterScalePct = Math.max(50, Math.min(300, percent)); }

        @Override
        boolean isMoved() {
            return PvpTweaksConfig.get().lungeCounterCustomPos
                    || PvpTweaksConfig.get().lungeCounterScalePct != NORMAL.lungeCounterScalePct;
        }

        @Override
        void reset() {
            PvpTweaksConfig.get().lungeCounterCustomPos = false;
            PvpTweaksConfig.get().lungeCounterScalePct = NORMAL.lungeCounterScalePct;
        }

        @Override
        Runnable save() {
            PvpTweaksConfig c = PvpTweaksConfig.get();
            boolean on = c.lungeCounterEnabled, placed = c.lungeCounterCustomPos;
            float x = c.lungeCounterX, y = c.lungeCounterY;
            int scale = c.lungeCounterScalePct;
            return () -> {
                c.lungeCounterEnabled = on;
                c.lungeCounterCustomPos = placed;
                c.lungeCounterX = x;
                c.lungeCounterY = y;
                c.lungeCounterScalePct = scale;
            };
        }
    }

    // Changes and undo
    /**
     * Call before a change. Changes of the same kind right after each other, like scroll steps, are undone together.
     */
    private void remember(Object kind) {
        unsaved = true;
        long time = System.currentTimeMillis();
        boolean same = kind != null && kind.equals(lastChange) && time - lastChangeTime < 700;
        lastChange = kind;
        lastChangeTime = time;
        if (same) return;
        var addons = AddonManager.snapshot();
        List<Runnable> before = new ArrayList<>();
        for (Hud hud : huds) before.add(hud.save());
        undo.push(() -> {
            AddonManager.restore(addons);
            before.forEach(Runnable::run);
        });
    }

    private void undo() {
        dragging = false; // also takes back a move that is not finished
        moved = false;
        if (!undo.isEmpty()) undo.pop().run();
        lastChange = null;
        menu = null;
        rebuildWidgets();
    }

    private void toggle(Hud hud) {
        remember(null);
        hud.set(!hud.on());
        menu = null;
        rebuildWidgets();
    }

    private int countOn() {
        int count = 0;
        for (Hud hud : huds) if (hud.on()) count++;
        return count;
    }

    private void toggleAll() {
        boolean anyOn = countOn() > 0, back = canBringBack();
        remember(null);
        if (anyOn) turnedOff.clear();
        for (Hud hud : huds) {
            if (anyOn && hud.on()) {
                turnedOff.add(hud.id);
                hud.set(false);
            } else if (!anyOn && (back ? turnedOff.contains(hud.id) : hud.own)) {
                hud.set(true);
            }
        }
        menu = null;
        rebuildWidgets();
    }

    private boolean canBringBack() { return huds.stream().anyMatch(hud -> turnedOff.contains(hud.id)); }

    // Buttons
    @Override
    protected void init() {
        shown = true;
        // An addon can be turned off on its page, which opens from here
        huds.removeIf(hud -> hud instanceof Element element && !element.page.isEnabled());
        if (!huds.contains(selected)) selected = null;
        bar.clear();
        menuButtons.clear();
        int x = width / 2 - 104;
        bar.add(new ModernButtonWidget(x, 34, 92, 20,
                Component.literal(countOn() > 0 ? "Turn All Off" : canBringBack() ? "Turn Back On" : "Turn All On"),
                this::toggleAll));
        ModernButtonWidget back = new ModernButtonWidget(x + 96, 34, 52, 20, Component.literal("Undo"), this::undo);
        back.active = !undo.isEmpty();
        bar.add(back);
        bar.add(new ModernButtonWidget(x + 152, 34, 56, 20, Component.literal("Done"), this::onClose));
        for (ModernButtonWidget button : bar) {
            button.visible = !(dragging && moved);
            button.setY(barY);
            addRenderableWidget(button);
        }
        if (menu == null) return;

        Hud hud = menu;
        int mx = Math.max(6, Math.min(menuX, width - MENU_W - 6));
        int my = Math.max(BAR + 18, Math.min(menuY + 18, height - 3 * MENU_ROW - 6));
        menuButtons.add(new ModernButtonWidget(mx, my, MENU_W, 20, Component.literal(hud.on() ? "Turn Off" : "Turn On"),
                () -> toggle(hud)));
        menuButtons.add(new ModernButtonWidget(mx, my + MENU_ROW, MENU_W, 20, Component.literal("Settings..."), () -> {
            undo.clear(); // it would also undo what is changed there
            lastChange = null;
            menu = null;
            minecraft.setScreenAndShow(hud.settings(this));
        }));
        ModernButtonWidget reset = new ModernButtonWidget(mx, my + 2 * MENU_ROW, MENU_W, 20,
                Component.literal("Reset Place"), () -> {
                    remember(null);
                    hud.reset();
                    menu = null;
                    rebuildWidgets();
                });
        reset.active = hud.isMoved();
        menuButtons.add(reset);
        for (ModernButtonWidget button : menuButtons) addRenderableWidget(button);
        if (barY != BAR_Y && my - 16 < barY + 20 && my + 3 * MENU_ROW > barY)
            for (ModernButtonWidget button : bar) button.visible = false;
    }

    /** After every change the buttons are made again. None of them may be picked by that, or Enter would press it. */
    @Override
    protected void setInitialFocus() {}

    /** A button that was pressed and replaced by a new one must not keep the focus. */
    private boolean clicked(boolean onButton) {
        if (getFocused() != null && !children().contains(getFocused())) setFocused(null);
        return onButton;
    }

    /** Moves the buttons down when they hide a small HUD, or it could not be picked up again. */
    private void placeBar() {
        if (dragging || menu != null) return;
        int y = BAR_Y;
        while (y < height - 80 && hidesHud(y)) y += 24;
        if (y >= height - 80) y = BAR_Y;
        if (y == barY) return;
        barY = y;
        for (ModernButtonWidget button : bar) button.setY(y);
    }

    private boolean hidesHud(int y) {
        int left = width / 2 - 104, right = width / 2 + 104;
        for (Hud hud : huds) {
            Box b = hud.box;
            if (b == null || b.w <= 0 || b.h <= 0) continue;
            int coveredW = Math.min(b.x + b.w, right) - Math.max(b.x, left),
                    coveredH = Math.min(b.y + b.h, y + 20) - Math.max(b.y, y);
            if (coveredW > 0 && coveredH > 0 && coveredW * coveredH * 2 > b.w * b.h) return true;
        }
        return false;
    }

    private boolean overButton(double x, double y) {
        for (var child : children())
            if (child instanceof AbstractWidget w && w.visible && w.isMouseOver(x, y)) return true;
        return false;
    }

    // Drawing
    @Override
    public void extractRenderState(GuiGraphicsExtractor ctx, int mx, int my, float delta) {
        if (minecraft.level == null) {
            super.extractRenderState(ctx, mx, my, delta); // first: on old versions it also draws the background
            ctx.centeredText(font, Component.literal("§lALL HUDS"), width / 2, 8, UiStyle.highlight());
            UiFit.centered(ctx, Component.literal("Open a world to see your HUDs here"), width / 2f, 21, width - 12,
                    UiPalette.TEXT_SECONDARY);
            return;
        }
        boolean placing = dragging && moved;
        if (!placing) RenderUtils.drawGradientRect(ctx, 0, 0, width, BAR + 10, 0xA0000000, 0x00000000);
        Hud hovered = menu != null || overButton(mx, my) ? null : at(mx, my);
        if (dragging) hovered = selected;
        Hud named = hovered;
        for (Hud hud : huds) if (!hud.on()) drawHud(ctx, hud, hud == named || hud == menu);
        // The ones that are on in front of the gray ones, and the rest in front of both
        HudScale.over(ctx, () -> {
            for (Hud hud : huds) if (hud.on()) drawHud(ctx, hud, hud == named || hud == menu);
        });
        placeBar();
        HudScale.over(ctx, () -> HudScale.over(ctx, () -> {
            if (!placing) {
                ctx.centeredText(font, Component.literal("§lALL HUDS§r §7" + countOn() + " of " + huds.size() + " on"),
                        width / 2, 8, UiStyle.highlight());
                String hint = named != null && !named.about.isBlank() ? named.about
                        : width < 480 ? "Drag, scroll or right-click a HUD"
                                : "Drag • Scroll to resize • Right-click for options • Double-click for on/off";
                UiFit.centered(ctx, Component.literal(hint), width / 2f, 21, width - 12, UiPalette.TEXT_SECONDARY);
            }
            if (named != null && named.box != null) label(ctx, named);
            if (menu != null && !menuButtons.isEmpty()) {
                int x = menuButtons.get(0).getX(), y = menuButtons.get(0).getY();
                RenderUtils.window(ctx, x - 4, y - 16, MENU_W + 8, 3 * MENU_ROW + 18);
                UiFit.centered(ctx, title(menu), x + MENU_W / 2f, y - 11, MENU_W, 0xFFFFFFFF);
            }
            super.extractRenderState(ctx, mx, my, delta);
        }));
    }

    private void drawHud(GuiGraphicsExtractor ctx, Hud hud, boolean marked) {
        hud.box = hud.draw(ctx, width, height);
        if (hud.box == null) return;
        Box b = hud.box;
        int x = Math.max(0, b.x - 2), y = Math.max(0, b.y - 2), w = Math.min(width, b.x + b.w + 2) - x,
                h = Math.min(height, b.y + b.h + 2) - y;
        boolean on = hud.on();
        if (on) {
            RenderUtils.drawOutline(ctx, x, y, w, h, 1, marked ? UiStyle.highlight() : 0x70FFFFFF);
        } else {
            HudScale.over(ctx, () -> {
                ctx.fill(x, y, x + w, y + h, 0xB0606060);
                RenderUtils.drawOutline(ctx, x, y, w, h, 1, marked ? 0xFFFFFFFF : 0x60A0A0A0);
            });
        }
    }

    private static Component title(Hud hud) {
        return Component.literal(hud.name + " §7" + hud.size() + "% " + (hud.on() ? "§aON" : "§cOFF"));
    }

    /** The name of a HUD, above it or below it. */
    private void label(GuiGraphicsExtractor ctx, Hud hud) {
        Component text = title(hud);
        int w = font.width(text);
        int x = Math.max(4, Math.min(hud.box.x, width - w - 4));
        int y = hud.box.y >= 18 ? hud.box.y - 14 : Math.min(hud.box.y + hud.box.h + 7, height - 12);
        RenderUtils.tooltip(ctx, x, y, w);
        ctx.text(font, text, x, y, 0xFFFFFFFF);
    }

    /** No blur, so the HUDs can be placed against the game. */
    @Override
    public void extractBackground(GuiGraphicsExtractor ctx, int mouseX, int mouseY, float delta) {
        if (minecraft.level == null) super.extractBackground(ctx, mouseX, mouseY, delta);
    }

    // Mouse and keys
    /** The HUD at this place: the smallest one, so a big one never hides another. */
    private Hud at(double x, double y) {
        Hud best = null;
        for (Hud hud : huds) {
            if (hud.box == null || !hud.box.contains(x, y)) continue;
            if (best == null || hud.box.w * hud.box.h < best.box.w * best.box.h) best = hud;
        }
        return best;
    }

    private boolean pressed(double x, double y, int button) {
        boolean left = button == InputConstants.MOUSE_BUTTON_LEFT, right = button == InputConstants.MOUSE_BUTTON_RIGHT;
        if (menu != null) {
            menu = null;
            rebuildWidgets();
            if (!right) return true; // a click beside the menu only closes it
        }
        Hud hit = overButton(x, y) ? null : at(x, y);
        if (hit == null || !left && !right) return false;
        selected = hit;
        if (right) {
            menu = hit;
            menuX = (int) x;
            menuY = (int) y;
            rebuildWidgets();
            return true;
        }
        long time = System.currentTimeMillis();
        boolean second = hit == lastClicked && time - lastClick <= DOUBLE_CLICK;
        lastClicked = second ? null : hit;
        lastClick = time;
        if (second) {
            toggle(hit);
            return true;
        }
        dragging = true;
        moved = false;
        dragX = x - hit.x();
        dragY = y - hit.y();
        return true;
    }

    private boolean dragged(double x, double y) {
        if (!dragging || selected == null || selected.box == null) return false;
        int toX = (int) Math.round(x - dragX), toY = (int) Math.round(y - dragY);
        if (!moved) {
            if (Math.abs(toX - selected.x()) + Math.abs(toY - selected.y()) < 2) return true; // a click that shook a little
            remember(null);
            moved = true;
            lastClicked = null;
            for (ModernButtonWidget button : bar) button.visible = false; // the HUD can also go under them
        }
        selected.moveTo(toX, toY, width, height);
        return true;
    }

    private void released() {
        boolean rebuild = dragging && moved;
        dragging = false;
        moved = false;
        if (rebuild) rebuildWidgets();
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontal, double vertical) {
        Hud hit = at(mouseX, mouseY);
        if (hit == null || vertical == 0 || menu != null || dragging) return false;
        selected = hit;
        int before = hit.size();
        hit.resize(before + (vertical > 0 ? 10 : -10));
        int after = hit.size();
        hit.resize(before);
        if (after == before) return true; // as big or as small as it gets
        remember(hit.id + " size");
        // The top left corner stays where it is
        int x = hit.x(), y = hit.y();
        hit.resize(after);
        if (hit instanceof Element) hit.moveTo(x, y, width, height);
        if (hit instanceof Cps cps) cps.keepInside(width, height);
        rebuildWidgets();
        return true;
    }

    private boolean key(int key, boolean control) {
        if (key == InputConstants.KEY_ESCAPE && menu != null) {
            menu = null;
            rebuildWidgets();
            return true;
        }
        if (key == InputConstants.KEY_Z && control) {
            undo();
            return true;
        }
        return switch (key) {
            case InputConstants.KEY_UP -> nudge(0, -1);
            case InputConstants.KEY_DOWN -> nudge(0, 1);
            case InputConstants.KEY_LEFT -> nudge(-1, 0);
            case InputConstants.KEY_RIGHT -> nudge(1, 0);
            default -> false;
        };
    }

    private boolean nudge(int dx, int dy) {
        if (selected == null || selected.box == null || menu != null) return false;
        Box b = selected.box;
        if (dx < 0 && b.x <= 0 || dx > 0 && b.x + b.w >= width || dy < 0 && b.y <= 0 || dy > 0 && b.y + b.h >= height)
            return true; // at the edge
        remember(selected.id + " nudge");
        selected.moveTo(selected.x() + dx, selected.y() + dy, width, height);
        rebuildWidgets();
        return true;
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent click, boolean doubled) {
        return clicked(super.mouseClicked(click, doubled)) || pressed(click.x(), click.y(), click.button());
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent click, double deltaX, double deltaY) {
        return dragged(click.x(), click.y()) || super.mouseDragged(click, deltaX, deltaY);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent click) {
        released();
        return super.mouseReleased(click);
    }

    @Override
    public boolean keyPressed(KeyEvent input) {
        return key(input.key(), input.hasControlDownWithQuirk()) || super.keyPressed(input);
    }

    // Closing
    @Override
    public void removed() {
        super.removed();
        shown = false;
        dragging = false;
        if (!unsaved) return;
        unsaved = false;
        PvpTweaksConfig.save(); // here, because the game also closes this screen by itself, like when you die
        AddonManager.checkChanges();
    }

    @Override
    public void onClose() { minecraft.setScreenAndShow(parent); }

    @Override
    public boolean isPauseScreen() { return false; }
}
