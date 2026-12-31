package com.pvptweaks.gui;

import java.math.BigInteger;

/**
 * Reads Counter-Strike crosshair share codes, both the "CSGO-xxxxx-..." codes and the "CS..." codes of CS2.
 * Layouts follow the open source akiver/csgo-sharecode library.
 */
public final class CrosshairCodes {
    private static final String DICTIONARY = "ABCDEFGHJKLMNOPQRSTUVWXYZabcdefhijkmnopqrstuvwxyz23456789";

    /** Lengths are pixels on a 1080 pixel high screen, which is what the mod's sliders use. */
    public static final class Result {
        public float size, gap, thickness, outlineThickness = 1f;
        public int red, green, blue, alpha = 255;
        public boolean dot, outline, tShape, followRecoil;
    }

    private CrosshairCodes() {}

    public static boolean looksLikeShareCode(String text) {
        String t = text.trim();
        return t.startsWith("CSGO-") || (t.startsWith("CS") && t.length() == 46);
    }

    /** Returns null when the text is not a valid crosshair code. */
    public static Result decode(String text) {
        String t = text.trim();
        if (t.matches("CSGO(-[" + DICTIONARY + "]{5}){5}")) {
            byte[] b = bytes(t.substring(4).replace("-", ""), 18);
            if (b == null) return null;
            int version = b[1] & 0xFF;
            if (version == 1) return legacyUnits(b);
            if (version == 3 || version == 4) return legacyPixels(b, version);
            return null;
        }
        if (t.matches("CS[" + DICTIONARY + "]{44}")) {
            byte[] b = bytes(t.substring(2), 32);
            return b == null || b[1] != 1 ? null : cs2(b);
        }
        return null;
    }

    /** Base 57, least significant character first; the first byte is the checksum of the others. */
    private static byte[] bytes(String chars, int length) {
        BigInteger big = BigInteger.ZERO;
        BigInteger base = BigInteger.valueOf(DICTIONARY.length());
        for (int i = chars.length() - 1; i >= 0; i--) {
            big = big.multiply(base).add(BigInteger.valueOf(DICTIONARY.indexOf(chars.charAt(i))));
        }
        if (big.bitLength() > length * 8) return null;
        byte[] raw = big.toByteArray();
        byte[] out = new byte[length];
        int copy = Math.min(raw.length, length);
        System.arraycopy(raw, raw.length - copy, out, length - copy, copy);
        int sum = 0;
        for (int i = 1; i < length; i++) sum += out[i] & 0xFF;
        return (out[0] & 0xFF) == sum % 256 ? out : null;
    }

    /** CS:GO codes: fractional values in units of a 480 pixel high screen. */
    private static Result legacyUnits(byte[] b) {
        float unit = 1080f / 480f;
        Result r = new Result();
        r.size = ((b[14] & 0xFF) / 10f) * unit;
        r.thickness = Math.max(1f, ((b[12] & 0xFF) / 10f) * unit);
        r.gap = (b[2] / 10f) + 4f;
        r.outline = (b[10] & 8) != 0;
        r.outlineThickness = (b[3] & 0xFF) / 2f;
        int flags = (b[13] & 0xFF) >> 4;
        r.dot = (flags & 1) != 0;
        r.tShape = (flags & 8) != 0;
        r.followRecoil = (b[8] & 0x80) != 0;
        switch (b[10] & 7) {
            case 0:
                rgb(r, 250, 50, 50);
                break;
            case 1:
                rgb(r, 50, 250, 50);
                break;
            case 2:
                rgb(r, 250, 250, 50);
                break;
            case 3:
                rgb(r, 50, 50, 250);
                break;
            case 4:
                rgb(r, 50, 250, 250);
                break;
            default:
                rgb(r, b[4] & 0xFF, b[5] & 0xFF, b[6] & 0xFF);
        }
        r.alpha = (flags & 4) != 0 ? b[7] & 0xFF : 255;
        return r;
    }

    /** Versions 3 and 4: whole pixels on the screen height stored in the code. */
    private static Result legacyPixels(byte[] b, int version) {
        int bits = (b[10] & 0xFF) | (b[11] & 0xFF) << 8 | (b[12] & 0xFF) << 16 | (b[13] & 0xFF) << 24;
        int height = (b[14] & 0xFF) | (b[15] & 0xFF) << 8;
        Result r = new Result();
        r.outline = version == 3 ? (b[2] & 0x20) != 0 : ((b[13] >> 4) & 3) != 0;
        r.followRecoil = (b[2] & 0x10) != 0;
        r.dot = (b[2] & 0x40) != 0;
        r.tShape = (b[2] & 0x80) != 0;
        rgb(r, b[3] & 0xFF, b[4] & 0xFF, b[5] & 0xFF);
        r.alpha = b[6] & 0xFF;
        pixels(r, b[8] & 0xFF, b[7] & 0xFF, (bits >> 23) & 0x1F, height);
        return r;
    }

    private static Result cs2(byte[] b) {
        int height = (b[2] & 0xFF) | (b[3] & 0xFF) << 8;
        if (height == 0) return null;
        Result r = new Result();
        r.followRecoil = (b[4] & 0x20) != 0;
        r.dot = (b[4] & 0x40) != 0;
        r.tShape = (b[4] & 0x80) != 0;
        r.outline = ((b[13] & 0xFF) >> 6) != 0;
        rgb(r, b[5] & 0xFF, b[6] & 0xFF, b[7] & 0xFF);
        r.alpha = b[8] & 0xFF;
        int gap = (short) ((b[14] & 0xFF) | (b[15] & 0xFF) << 8);
        pixels(r, b[16] & 0xFF, gap, Math.min(b[13] & 0x3F, 32), height);
        return r;
    }

    private static void pixels(Result r, int length, int gap, int thickness, int height) {
        float k = 1080f / Math.max(240, height);
        r.size = length * k;
        r.thickness = Math.max(1, thickness) * k;
        // CS2 measures the gap from the edge of the center square, the mod from the center.
        r.gap = gap * k + r.thickness / 2f;
    }

    private static void rgb(Result r, int red, int green, int blue) {
        r.red = red;
        r.green = green;
        r.blue = blue;
    }
}
