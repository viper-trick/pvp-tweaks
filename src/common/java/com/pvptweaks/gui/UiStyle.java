package com.pvptweaks.gui;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

/** Look of the mod menus. Only colors and widget skins change, never the layout. */
public final class UiStyle {
    public static final String MODERN = "modern", MC = "mc", COLORFUL = "colorful";

    public static String current = MC;
    /** Accent of the category that is open in the hub; sub screens keep it. */
    public static int accent = 0xFFFFC93C;

    /** Everything the UI settings screen can change, saved in preferences.json. */
    public static class Options {
        public boolean accentCustom = false;
        public int accentColor = 0xFF55AAFF;
        public String textColor = "white";
        public int background = 100;
        public boolean icons = true;
        public String spacing = "auto";
        public boolean borders = true;
    }

    public static Options options = new Options();

    private static final String[] TEXT_NAMES = {"white", "yellow", "aqua", "green", "pink"};
    private static final int[] TEXT_COLORS = {0xFFFFFFFF, 0xFFFFE066, 0xFF7FE8FF, 0xFF9CFF8A, 0xFFFF9AD5};

    private static int textIndex() {
        for (int i = 0; i < TEXT_NAMES.length; i++) if (TEXT_NAMES[i].equals(options.textColor)) return i;
        return 0;
    }

    public static int text() { return TEXT_COLORS[textIndex()]; }
    public static String textLabel() {
        String n = TEXT_NAMES[textIndex()];
        return Character.toUpperCase(n.charAt(0)) + n.substring(1);
    }

    public static void cycleText() { options.textColor = TEXT_NAMES[(textIndex() + 1) % TEXT_NAMES.length]; }

    /** Accent used by the colorful and MC like styles. */
    public static int accent() {
        return options.accentCustom ? options.accentColor : accent;
    }

    /** Accent used by the modern style. */
    public static int modernAccent() {
        return options.accentCustom ? options.accentColor : 0xFF00A3FF;
    }

    /** Titles, and what is picked or hovered in a list, in every style. */
    public static int highlight() {
        return isModern() ? modernAccent() : accent();
    }

    public static int spacing() {
        if ("compact".equals(options.spacing)) return 26;
        if ("roomy".equals(options.spacing)) return 44;
        return isModern() ? 44 : 26;
    }

    public static String spacingLabel() {
        return "compact".equals(options.spacing) ? "Compact" : "roomy".equals(options.spacing) ? "Roomy" : "Auto";
    }

    public static void cycleSpacing() {
        options.spacing = "auto".equals(options.spacing) ? "compact"
                : "compact".equals(options.spacing) ? "roomy" : "auto";
    }

    /** Scales the opacity of a menu background. */
    public static int background(int argb) {
        int alpha = (argb >>> 24) * Math.max(0, Math.min(100, options.background)) / 100;
        return (argb & 0x00FFFFFF) | (alpha << 24);
    }

    public static boolean isModern() { return !isMc() && !isColorful(); }
    public static boolean isMc() { return MC.equals(current); }
    public static boolean isColorful() { return COLORFUL.equals(current); }

    public static void cycle() { current = isModern() ? MC : isMc() ? COLORFUL : MODERN; }

    public static String label() { return isMc() ? "MC like" : isColorful() ? "Colorful" : "Modern"; }

    public static int categoryColor(String name) {
        if (options.accentCustom) return options.accentColor;
        switch (name) {
            case "Item Sizes":
                return 0xFF4FD6FF;
            case "Visuals":
                return 0xFFD58CFF;
            case "HUD":
                return 0xFFFF5C6E;
            case "Sounds":
                return 0xFFFFA64D;
            case "Profiles":
                return 0xFFE0A96D;
            case "Info":
                return 0xFF8AA4FF;
            default:
                return 0xFFFFC93C;
        }
    }

    /** Colors a button label; labels that already carry color codes are left alone. */
    public static Component tint(Component message) {
        String s = message.getString();
        if (s.indexOf('§') >= 0 || s.equals("Done")) return message;
        int i = s.indexOf(": ");
        if (i < 0) return colored(s, accent());
        String value = s.substring(i + 2);
        int color = value.equals("ON") || value.equals("SHOWN") ? 0xFF55FF55
                : value.equals("OFF") || value.equals("HIDDEN") ? 0xFFFF5555 : 0xFFFFFF55;
        return colored(s.substring(0, i + 2), text()).append(colored(value, color));
    }

    private static MutableComponent colored(String text, int argb) {
        return Component.literal(text).withStyle(style -> style.withColor(argb & 0xFFFFFF));
    }

    private static final String[] STAR = {"....y....", "...yyy...", "yyyyyyyyy", ".yyyyyyy.", "..yyyyy..", ".yyy.yyy.",
        ".y.....y."};
    private static final String[] SWORD = {".......ww", "......wcw", ".....wcw.", ".y..wcw..", ".yywcw...", "..yyw....",
        "..byy....", ".b..yy...", "b........"};
    private static final String[] EYE = {".........", "..wwwww..", ".wwcccww.", "wwcckccww", ".wwcccww.", "..wwwww.."};
    private static final String[] HEART = {".rr...rr.", "rwrr.rrrr", "rrrrrrrrr", ".rrrrrrr.", "..rrrrr..", "...rrr...",
        "....r...."};
    private static final String[] NOTE = {"...yyyyy.", "...yyyyy.", "...y...y.", "...y...y.", ".yyy.yyy.", "yyyy.yyyy",
        ".yy...yy."};
    private static final String[] BOX = {"..bbbbb..", ".byyyyyb.", "bbbbbbbbb", "byyywyyyb", "byyyyyyyb", "bbbbbbbbb"};
    private static final String[] INFO = {"...ccc...", "...ccc...", ".........", "..cccc...", "...ccc...", "...ccc...",
        "..ccccc.."};

    /** 9 pixel wide icon of a category, one string per row. */
    public static String[] icon(String name) {
        switch (name) {
            case "Item Sizes":
                return SWORD;
            case "Visuals":
                return EYE;
            case "HUD":
                return HEART;
            case "Sounds":
                return NOTE;
            case "Profiles":
                return BOX;
            case "Info":
                return INFO;
            default:
                return STAR;
        }
    }

    public static int iconColor(char c) {
        switch (c) {
            case 'w':
                return 0xFFEEF6FF;
            case 'c':
                return 0xFF4FD6FF;
            case 'y':
                return 0xFFFFC93C;
            case 'b':
                return 0xFF9A5B2C;
            case 'r':
                return 0xFFFF4D63;
            case 'k':
                return 0xFF10131C;
            default:
                return 0;
        }
    }
}
