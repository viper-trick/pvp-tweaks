package com.pvptweaks.fight;

import com.pvptweaks.api.AddonContext;
import com.pvptweaks.api.HudAnchor;
import com.pvptweaks.api.HudCanvas;
import com.pvptweaks.api.PvpTweaksApi;
import com.pvptweaks.api.Setting;
import com.pvptweaks.api.SliderSetting;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;

/**
 * The movement keys and mouse buttons on the HUD, lit up while they are held. Shows the keys the player really uses.
 */
public final class KeystrokesHud {
    private static final int KEY = 20;
    private static final int MOUSE_WITH_CPS = 24;
    private static final int SPACE = 12;
    private static final int SMALL = 14;
    private static final float FADE_NANOS = 100_000_000f;

    private static Setting<Boolean> mouse;
    private static Setting<Boolean> cps;
    private static Setting<Boolean> space;
    private static Setting<Boolean> sneakSprint;
    private static SliderSetting gap;
    private static Setting<Integer> keyColor;
    private static Setting<Integer> pressedColor;
    private static Setting<Integer> textColor;
    private static Setting<Integer> pressedTextColor;

    /** How lit up each key is, 0 to 1. A press shows at once, a release fades out. */
    private static final Map<KeyMapping, Float> LIGHT = new HashMap<>();
    private static long lastFrame;
    private static float fade;

    private KeystrokesHud() {}

    public static void register(AddonContext page) {
        page.description("The keys and mouse buttons you press, on the screen.");

        page.hud("keystrokes", "Keystrokes", KeystrokesHud::render)
                .size(KeystrokesHud::width, KeystrokesHud::height)
                .defaultPosition(HudAnchor.TOP_RIGHT, -4, 96)
                .defaultEnabled(false)
                .tooltip("Shows your movement keys and mouse buttons, and lights them up while you hold them");
        mouse = page.toggle("mouse", "Mouse Buttons", true);
        cps = page.toggle("cps", "Clicks per Second", true)
                .tooltip("Clicks per second under each mouse button").enabledWhen(mouse::get);
        space = page.toggle("space", "Jump Key", true);
        sneakSprint = page.toggle("sneak_sprint", "Sneak and Sprint Keys", false);
        gap = page.slider("gap", "Space Between Keys", 0, 6, 2);

        page.section("Colors");
        keyColor = page.color("key_color", "Key", 0x80101014);
        pressedColor = page.color("pressed_color", "Pressed Key", 0xC0FFFFFF);
        textColor = page.color("text_color", "Text", 0xFFFFFFFF);
        pressedTextColor = page.color("pressed_text_color", "Pressed Text", 0xFF101014);
    }

    private static int width() { return 3 * KEY + 2 * gap.getInt(); }

    private static int mouseHeight() { return cps.get() ? MOUSE_WITH_CPS : KEY; }

    private static int height() {
        int g = gap.getInt();
        return 2 * KEY + g + (mouse.get() ? g + mouseHeight() : 0) + (space.get() ? g + SPACE : 0)
                + (sneakSprint.get() ? g + SMALL : 0);
    }

    private static void render(HudCanvas canvas, boolean preview) {
        long now = System.nanoTime();
        fade = (now - lastFrame) / FADE_NANOS;
        lastFrame = now;
        Options options = Minecraft.getInstance().options;
        int g = gap.getInt();
        int step = KEY + g;

        key(canvas, options.keyUp, step, 0, KEY, KEY, null, preview);
        key(canvas, options.keyLeft, 0, step, KEY, KEY, null, false);
        key(canvas, options.keyDown, step, step, KEY, KEY, null, false);
        key(canvas, options.keyRight, 2 * step, step, KEY, KEY, null, false);

        int y = 2 * step;
        if (mouse.get()) {
            String left = cps.get() ? String.valueOf(preview ? 8 : PvpTweaksApi.leftCps()) : null;
            String right = cps.get() ? String.valueOf(preview ? 0 : PvpTweaksApi.rightCps()) : null;
            half(canvas, options.keyAttack, options.keyUse, y, mouseHeight(), left, right, preview);
            y += mouseHeight() + g;
        }
        if (space.get()) {
            float light = light(options.keyJump, false);
            box(canvas, 0, y, canvas.width(), SPACE, light);
            int middle = canvas.width() / 2;
            fill(canvas, middle - 10, y + SPACE / 2 - 1, middle + 10, y + SPACE / 2 + 1,
                    mix(textColor.get(), pressedTextColor.get(), light));
            y += SPACE + g;
        }
        if (sneakSprint.get()) half(canvas, options.keyShift, options.keySprint, y, SMALL, null, null, false);
    }

    /** Two keys next to each other, together as wide as the element. */
    private static void half(HudCanvas canvas, KeyMapping left, KeyMapping right, int y, int height, String underLeft,
            String underRight, boolean lit) {
        int width = (canvas.width() - gap.getInt()) / 2;
        key(canvas, left, 0, y, width, height, underLeft, lit);
        key(canvas, right, canvas.width() - width, y, width, height, underRight, false);
    }

    private static void key(HudCanvas canvas, KeyMapping key, int x, int y, int width, int height, String under,
            boolean lit) {
        float light = light(key, lit);
        box(canvas, x, y, width, height, light);
        String name = name(key);
        while (name.length() > 1 && canvas.textWidth(name) > width - 2) name = name.substring(0, name.length() - 1);
        int top = under == null ? y + (height - 8) / 2 : y + 3;
        text(canvas, name, x, top, width, light);
        if (under != null) text(canvas, under, x, top + 10, width, light);
    }

    private static void text(HudCanvas canvas, String text, int x, int y, int width, float light) {
        int color = mix(textColor.get(), pressedTextColor.get(), light);
        // The last pixel of a letter is empty, so without the + 1 it would sit left of the middle
        if (color >>> 24 > 3) canvas.text(text, x + (width - canvas.textWidth(text) + 1) / 2, y, color, light < 0.5f);
    }

    private static void box(HudCanvas canvas, int x, int y, int width, int height, float light) {
        fill(canvas, x, y, x + width, y + height, mix(keyColor.get(), pressedColor.get(), light));
    }

    /** The canvas draws a color with no alpha opaque, but here it means that the player made it invisible. */
    private static void fill(HudCanvas canvas, int x1, int y1, int x2, int y2, int color) {
        if (color >>> 24 != 0) canvas.fill(x1, y1, x2, y2, color);
    }

    private static float light(KeyMapping key, boolean lit) {
        float light = lit || key.isDown() ? 1 : Math.max(0, LIGHT.getOrDefault(key, 0f) - fade);
        LIGHT.put(key, light);
        return light;
    }

    private static int mix(int from, int to, float amount) {
        int result = 0;
        for (int shift = 0; shift < 32; shift += 8) {
            int a = from >>> shift & 0xFF;
            int b = to >>> shift & 0xFF;
            result |= Math.round(a + (b - a) * amount) << shift;
        }
        return result;
    }

    /** A name short enough for a key. */
    private static String name(KeyMapping key) {
        String id = key.saveString();
        String known = switch (id) {
            case "key.mouse.left" -> "LMB";
            case "key.mouse.right" -> "RMB";
            case "key.mouse.middle" -> "MMB";
            case "key.keyboard.up" -> "▲";
            case "key.keyboard.down" -> "▼";
            case "key.keyboard.left" -> "◀";
            case "key.keyboard.right" -> "▶";
            case "key.keyboard.left.shift", "key.keyboard.right.shift" -> "Shift";
            case "key.keyboard.left.control", "key.keyboard.right.control" -> "Ctrl";
            case "key.keyboard.left.alt", "key.keyboard.right.alt" -> "Alt";
            case "key.keyboard.caps.lock" -> "Caps";
            case "key.keyboard.unknown" -> "-";
            default -> null;
        };
        if (known != null) return known;
        if (id.startsWith("key.mouse.")) return "M" + id.substring("key.mouse.".length());

        String shown = key.getTranslatedKeyMessage().getString();
        String letter = id.substring(id.lastIndexOf('.') + 1);
        // With a Hebrew or Russian keyboard the W key may have another name, but players know it as W
        if (letter.length() == 1 && !(shown.length() == 1
                && Character.UnicodeScript.of(shown.charAt(0)) == Character.UnicodeScript.LATIN)) {
            shown = letter;
        }
        return shown.length() == 1 ? shown.toUpperCase(Locale.ROOT) : shown;
    }
}
