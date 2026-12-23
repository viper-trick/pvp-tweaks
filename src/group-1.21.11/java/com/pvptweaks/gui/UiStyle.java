package com.pvptweaks.gui;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

/** Look of the mod menus. Only colors and widget skins change, never the layout. */
public final class UiStyle {
    public static final String MODERN = "modern", MC = "mc", COLORFUL = "colorful";

    public static String current = MODERN;
    /** Accent of the category that is open in the hub; sub screens keep it. */
    public static int accent = 0xFFFFC93C;

    public static boolean isModern() { return !isMc() && !isColorful(); }
    public static boolean isMc() { return MC.equals(current); }
    public static boolean isColorful() { return COLORFUL.equals(current); }

    public static void cycle() {
        current = isModern() ? MC : isMc() ? COLORFUL : MODERN;
    }

    public static String label() {
        return isMc() ? "MC like" : isColorful() ? "Colorful" : "Modern";
    }

    public static int categoryColor(String name) {
        switch (name) {
            case "Item Sizes": return 0xFF4FD6FF;
            case "Visuals": return 0xFFD58CFF;
            case "HUD": return 0xFFFF5C6E;
            case "Sounds": return 0xFFFFA64D;
            case "Profiles": return 0xFFE0A96D;
            case "Info": return 0xFF8AA4FF;
            default: return 0xFFFFC93C;
        }
    }

    /** Colors a button label; labels that already carry color codes are left alone. */
    public static Component tint(Component message) {
        String s = message.getString();
        if (s.indexOf('\u00a7') >= 0 || s.equals("Done")) return message;
        int i = s.indexOf(": ");
        if (i < 0) return colored(s, accent);
        String value = s.substring(i + 2);
        int color = value.equals("ON") || value.equals("SHOWN") ? 0xFF55FF55
                : value.equals("OFF") || value.equals("HIDDEN") ? 0xFFFF5555 : 0xFFFFFF55;
        return colored(s.substring(0, i + 2), 0xFFFFFFFF).append(colored(value, color));
    }

    private static MutableComponent colored(String text, int argb) {
        return Component.literal(text).withStyle(style -> style.withColor(argb & 0xFFFFFF));
    }

    private static final String[] STAR = {"....y....","...yyy...","yyyyyyyyy",".yyyyyyy.","..yyyyy..",".yyy.yyy.",".y.....y."};
    private static final String[] SWORD = {".......ww","......wcw",".....wcw.",".y..wcw..",".yywcw...","..yyw....","..byy....",".b..yy...","b........"};
    private static final String[] EYE = {".........","..wwwww..",".wwcccww.","wwcckccww",".wwcccww.","..wwwww.."};
    private static final String[] HEART = {".rr...rr.","rwrr.rrrr","rrrrrrrrr",".rrrrrrr.","..rrrrr..","...rrr...","....r...."};
    private static final String[] NOTE = {"...yyyyy.","...yyyyy.","...y...y.","...y...y.",".yyy.yyy.","yyyy.yyyy",".yy...yy."};
    private static final String[] BOX = {"..bbbbb..",".byyyyyb.","bbbbbbbbb","byyywyyyb","byyyyyyyb","bbbbbbbbb"};
    private static final String[] INFO = {"...ccc...","...ccc...",".........","..cccc...","...ccc...","...ccc...","..ccccc.."};

    /** 9 pixel wide icon of a category, one string per row. */
    public static String[] icon(String name) {
        switch (name) {
            case "Item Sizes": return SWORD;
            case "Visuals": return EYE;
            case "HUD": return HEART;
            case "Sounds": return NOTE;
            case "Profiles": return BOX;
            case "Info": return INFO;
            default: return STAR;
        }
    }

    public static int iconColor(char c) {
        switch (c) {
            case 'w': return 0xFFEEF6FF;
            case 'c': return 0xFF4FD6FF;
            case 'y': return 0xFFFFC93C;
            case 'b': return 0xFF9A5B2C;
            case 'r': return 0xFFFF4D63;
            case 'k': return 0xFF10131C;
            default: return 0;
        }
    }
}
