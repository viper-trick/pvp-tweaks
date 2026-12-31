package com.example.cpsgraph;

import com.pvptweaks.api.AddonContext;
import com.pvptweaks.api.ChoiceSetting;
import com.pvptweaks.api.HudAnchor;
import com.pvptweaks.api.HudCanvas;
import com.pvptweaks.api.PvpTweaksAddon;
import com.pvptweaks.api.PvpTweaksApi;
import com.pvptweaks.api.Setting;
import com.pvptweaks.api.SliderSetting;

/**
 * Example PvP Tweaks addon: a HUD graph of your clicks per second.
 *
 * <p>It only uses the PvP Tweaks API and plain Java, never a Minecraft class, so the same jar
 * works on every Minecraft version PvP Tweaks supports.
 */
public class CpsGraphAddon implements PvpTweaksAddon {
    private static final int MAX_SECONDS = 60;
    private static final int GRAPH_HEIGHT = 22;

    // One sample per second, oldest overwritten first.
    private final int[] left = new int[MAX_SECONDS];
    private final int[] right = new int[MAX_SECONDS];
    private int next;
    private int ticks;
    private int best;

    private SliderSetting seconds;
    private Setting<Boolean> showRight;
    private ChoiceSetting style;
    private Setting<Integer> leftColor;
    private Setting<Integer> rightColor;
    private Setting<Boolean> showBest;

    @Override
    public void register(AddonContext addon) {
        addon.description("A small graph of your clicks per second.");

        addon.section("Graph");
        seconds = addon.slider("seconds", "History", 5, MAX_SECONDS, 20)
                .format(v -> v + "s")
                .tooltip("How many seconds the graph shows");
        style = addon.choice("style", "Style", "Bars", "Bars", "Line");
        showRight = addon.toggle("show_right", "Right clicks", true)
                .tooltip("Also draw right clicks, in a second color");
        leftColor = addon.color("left_color", "Left click color", 0xFF55AAFF);
        rightColor = addon.color("right_color", "Right click color", 0xFFFF7755)
                .enabledWhen(() -> showRight.get());

        addon.section("Best CPS");
        showBest = addon.toggle("show_best", "Show best CPS", true);
        addon.button("Reset best CPS", "Forget the highest CPS of this session", () -> best = 0);

        addon.hud("graph", "CPS Graph", this::draw)
                .size(this::width, () -> GRAPH_HEIGHT + 14)
                .defaultPosition(HudAnchor.BOTTOM_LEFT, 4, -40)
                .visibleWhen(PvpTweaksApi::isInWorld)
                .tooltip("Clicks per second over the last seconds");

        PvpTweaksApi.onTick(this::tick);
    }

    private void tick() {
        if (!PvpTweaksApi.isInWorld() || ++ticks < 20) return;
        ticks = 0;
        left[next] = PvpTweaksApi.leftCps();
        right[next] = PvpTweaksApi.rightCps();
        best = Math.max(best, left[next]);
        next = (next + 1) % MAX_SECONDS;
    }

    /** Wide enough for the graph, and for the text when the graph is short. */
    private int width() {
        return Math.max(seconds.getInt() * slot() + 3, PvpTweaksApi.textWidth(header(false)) + 4);
    }

    private String header(boolean preview) {
        int now = preview ? 9 : PvpTweaksApi.leftCps();
        return "CPS " + now + (showBest.get() ? " §7| best " + (preview ? 14 : best) : "");
    }

    /** Width of one second on the graph. */
    private int slot() { return showRight.get() ? 4 : 3; }

    /** Value {@code age} seconds ago (0 = newest). In the Move / Resize screen it draws sample data. */
    private int sample(int[] values, int age, boolean preview, int seed) {
        if (preview) return 6 + (int) Math.round(4 * Math.sin((age + seed) / 2.5));
        return values[Math.floorMod(next - 1 - age, MAX_SECONDS)];
    }

    private void draw(HudCanvas canvas, boolean preview) {
        int w = canvas.width();
        int h = canvas.height();
        canvas.fill(0, 0, w, h, 0x90000000);

        canvas.text(header(preview), 2, 2, 0xFFFFFF);

        int count = seconds.getInt();
        int top = h - GRAPH_HEIGHT - 2;
        int bottom = h - 2;
        int scale = 10;
        for (int age = 0; age < count; age++) {
            scale = Math.max(scale, Math.max(sample(left, age, preview, 0), sample(right, age, preview, 7)));
        }

        boolean bars = style.is("Bars");
        for (int age = 0; age < count; age++) {
            int x = 2 + (count - 1 - age) * slot();
            int l = sample(left, age, preview, 0) * GRAPH_HEIGHT / scale;
            drawValue(canvas, x, bottom, l, top, bars, leftColor.get());
            if (showRight.get()) {
                int r = sample(right, age, preview, 7) * GRAPH_HEIGHT / scale;
                drawValue(canvas, x + 2, bottom, r, top, bars, rightColor.get());
            }
        }
    }

    private static void drawValue(HudCanvas canvas, int x, int bottom, int height, int top, boolean bars, int color) {
        if (bars) {
            canvas.fill(x, bottom - height, x + 2, bottom, color);
        } else {
            int y = Math.max(top, bottom - height - 1);
            canvas.fill(x, y, x + 2, y + 2, color);
        }
    }
}
