package dev.zyad.pingdisplay.util;

public final class ColorUtil {
    private ColorUtil() { }

    public static boolean isHex(String s) {
        if (s == null) return false;
        String t = s.startsWith("#") ? s.substring(1) : s;
        if (t.length() != 6) return false;
        for (int i = 0; i < 6; i++) {
            if (Character.digit(t.charAt(i), 16) < 0) return false;
        }
        return true;
    }

    public static int parse(String s, int fallback) {
        if (!isHex(s)) return fallback;
        String t = s.startsWith("#") ? s.substring(1) : s;
        return Integer.parseInt(t, 16);
    }

    public static String hex(int rgb) {
        return String.format("#%06X", rgb & 0xFFFFFF);
    }

    public static String normalize(String s, String fallback) {
        return isHex(s) ? hex(parse(s, 0)) : fallback;
    }

    public static int[] parseAll(String[] hexes) {
        int[] out = new int[hexes.length];
        for (int i = 0; i < hexes.length; i++) out[i] = parse(hexes[i], 0xFFFFFF);
        return out;
    }

    public static int lerp(int a, int b, float t) {
        int r = Math.round(((a >> 16) & 0xFF) + (((b >> 16) & 0xFF) - ((a >> 16) & 0xFF)) * t);
        int g = Math.round(((a >> 8) & 0xFF) + (((b >> 8) & 0xFF) - ((a >> 8) & 0xFF)) * t);
        int bl = Math.round((a & 0xFF) + ((b & 0xFF) - (a & 0xFF)) * t);
        return (r << 16) | (g << 8) | bl;
    }

    /** Samples a multi-stop gradient at t in 0..1. */
    public static int fromStops(int[] stops, float t) {
        if (stops.length == 1) return stops[0];
        t = Math.max(0f, Math.min(1f, t));
        float p = t * (stops.length - 1);
        int i = Math.min((int) p, stops.length - 2);
        return lerp(stops[i], stops[i + 1], p - i);
    }

    /** keep = 1 returns rgb unchanged, 0 returns target. */
    public static int blend(int rgb, int target, float keep) {
        return lerp(target, rgb, Math.max(0f, Math.min(1f, keep)));
    }
}
