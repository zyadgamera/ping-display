package dev.zyad.pingdisplay.config;

import com.google.gson.Gson;
import dev.zyad.pingdisplay.util.ColorUtil;

/**
 * All user-editable settings. Plain public fields so Gson can read/write them directly.
 * Unknown keys in an older config file are ignored, so removed options never break loading.
 */
public class Settings {
    private static final Gson GSON = new Gson();

    public enum Scope {
        OFF("Off"), SELF("Only me"), OTHERS("Others only"), ALL("Everyone");
        private final String label;
        Scope(String label) { this.label = label; }
        @Override public String toString() { return label; }
    }

    public enum Format {
        PING_MS("Ping: 54ms", "Ping: {ping}ms"),
        MS("54ms", "{ping}ms"),
        NUMBER("54", "{ping}"),
        PING_NUMBER("Ping: 54", "Ping: {ping}"),
        CUSTOM("Custom", null);
        public final String label;
        public final String template;
        Format(String label, String template) { this.label = label; this.template = template; }
        @Override public String toString() { return label; }
    }

    public enum Icon {
        NONE("None", ""), DOT("Dot", "\u25CF"), DIAMOND("Diamond", "\u25C6"), SQUARE("Square", "\u25A0");
        public final String label;
        public final String glyph;
        Icon(String label, String glyph) { this.label = label; this.glyph = glyph; }
        @Override public String toString() { return label; }
    }

    public enum ColorMode {
        FIXED("Single color"), THRESHOLD("By ping range"), PING_GRADIENT("By ping (smooth)"), TEXT_GRADIENT("Gradient");
        private final String label;
        ColorMode(String label) { this.label = label; }
        @Override public String toString() { return label; }
    }

    public enum Placement {
        AFTER("After name"), BEFORE("Before name");
        private final String label;
        Placement(String label) { this.label = label; }
        @Override public String toString() { return label; }
    }

    public enum HudTarget {
        SELF("Me"), OTHER("Another player");
        private final String label;
        HudTarget(String label) { this.label = label; }
        @Override public String toString() { return label; }
    }

    public static class ColorStyle {
        public ColorMode mode = ColorMode.THRESHOLD;
        public String fixed = "#FFFFFF";
        public int opacity = 100;
        public ColorStyle() { }
        public ColorStyle(ColorMode mode, String fixed) { this.mode = mode; this.fixed = fixed; }
    }

    // ---- General ----
    public boolean enabled = true;
    public boolean hideUnknown = true;

    // ---- Tab list ----
    public Scope tabScope = Scope.ALL;
    public Format tabFormat = Format.MS;
    public String tabCustom = "[{ping}ms]";
    public Icon tabIcon = Icon.NONE;
    public ColorStyle tabStyle = new ColorStyle();

    // ---- Name tags ----
    public Scope tagScope = Scope.ALL;
    public int tagMaxDistance = 128; // 128 = no extra limit (vanilla visibility rules always apply)
    public Placement tagPlacement = Placement.AFTER;
    public Format tagFormat = Format.MS;
    public String tagCustom = "[{ping}ms]";
    public Icon tagIcon = Icon.NONE;
    public ColorStyle tagStyle = new ColorStyle();

    // ---- HUD ----
    public boolean hudEnabled = true;
    public HudTarget hudTarget = HudTarget.SELF;
    public String hudTargetName = "";
    public Format hudFormat = Format.PING_MS;
    public String hudCustom = "{icon} {ping}ms";
    public Icon hudIcon = Icon.NONE;
    /** Position as 0..1000 across the free space of the screen, so it stays put at any resolution / GUI scale. */
    public int hudPosX = 0;
    public int hudPosY = 0;
    public int hudScalePct = 100;
    public int hudPadX = 4;
    public int hudPadY = 3;
    public String hudBgColor = "#000000";
    public int hudBgOpacity = 50;
    public boolean hudBorder = false;
    public String hudBorderColor = "#FFFFFF";
    public int hudBorderThickness = 1;
    public boolean hudRounded = true;
    public int hudRadius = 3;
    public boolean hudShadow = true;
    public ColorStyle hudStyle = new ColorStyle();

    // ---- Colors ----
    public int threshLow = 60;
    public int threshMid = 120;
    public int threshHigh = 200;
    public String colorGood = "#55FF55";
    public String colorOk = "#FFFF55";
    public String colorWarn = "#FFAA00";
    public String colorBad = "#FF5555";
    public int gradientStops = 3;
    public String gradient1 = "#55FF55";
    public String gradient2 = "#FFFF55";
    public String gradient3 = "#FF5555";
    public String gradient4 = "#AA00AA";
    public int gradientMaxPing = 300;
    public boolean gradientAnimated = false;
    public int gradientSpeed = 50;

    // ---- Misc (no UI) ----
    public int pingCap = 0; // 0 = no cap
    public String separator = " ";

    public String[] stops() {
        String[] all = {gradient1, gradient2, gradient3, gradient4};
        int n = clamp(gradientStops, 2, 4);
        String[] out = new String[n];
        System.arraycopy(all, 0, out, 0, n);
        return out;
    }

    public Settings copy() {
        Settings c = GSON.fromJson(GSON.toJson(this), Settings.class);
        return c.sanitize();
    }

    /** Fixes nulls and out-of-range values (e.g. from a hand-edited or imported config). */
    public Settings sanitize() {
        if (tabScope == null) tabScope = Scope.ALL;
        if (tagScope == null) tagScope = Scope.ALL;
        if (tabFormat == null) tabFormat = Format.MS;
        if (tagFormat == null) tagFormat = Format.MS;
        if (hudFormat == null) hudFormat = Format.PING_MS;
        if (tabIcon == null) tabIcon = Icon.NONE;
        if (tagIcon == null) tagIcon = Icon.NONE;
        if (hudIcon == null) hudIcon = Icon.NONE;
        if (tagPlacement == null) tagPlacement = Placement.AFTER;
        if (hudTarget == null) hudTarget = HudTarget.SELF;
        tabStyle = fixStyle(tabStyle);
        tagStyle = fixStyle(tagStyle);
        hudStyle = fixStyle(hudStyle);
        if (tabCustom == null) tabCustom = "[{ping}ms]";
        if (tagCustom == null) tagCustom = "[{ping}ms]";
        if (hudCustom == null) hudCustom = "{icon} {ping}ms";
        if (hudTargetName == null) hudTargetName = "";
        if (separator == null) separator = " ";
        hudBgColor = ColorUtil.normalize(hudBgColor, "#000000");
        hudBorderColor = ColorUtil.normalize(hudBorderColor, "#FFFFFF");
        colorGood = ColorUtil.normalize(colorGood, "#55FF55");
        colorOk = ColorUtil.normalize(colorOk, "#FFFF55");
        colorWarn = ColorUtil.normalize(colorWarn, "#FFAA00");
        colorBad = ColorUtil.normalize(colorBad, "#FF5555");
        gradient1 = ColorUtil.normalize(gradient1, "#55FF55");
        gradient2 = ColorUtil.normalize(gradient2, "#FFFF55");
        gradient3 = ColorUtil.normalize(gradient3, "#FF5555");
        gradient4 = ColorUtil.normalize(gradient4, "#AA00AA");
        tagMaxDistance = clamp(tagMaxDistance, 8, 128);
        hudPosX = clamp(hudPosX, 0, 1000);
        hudPosY = clamp(hudPosY, 0, 1000);
        hudScalePct = clamp(hudScalePct, 50, 400);
        hudPadX = clamp(hudPadX, 0, 32);
        hudPadY = clamp(hudPadY, 0, 32);
        hudBgOpacity = clamp(hudBgOpacity, 0, 100);
        hudBorderThickness = clamp(hudBorderThickness, 1, 6);
        hudRadius = clamp(hudRadius, 1, 12);
        threshLow = clamp(threshLow, 0, 5000);
        threshMid = clamp(threshMid, 0, 5000);
        threshHigh = clamp(threshHigh, 0, 5000);
        gradientStops = clamp(gradientStops, 2, 4);
        gradientMaxPing = clamp(gradientMaxPing, 50, 2000);
        gradientSpeed = clamp(gradientSpeed, 10, 300);
        pingCap = clamp(pingCap, 0, 9999);
        return this;
    }

    private static ColorStyle fixStyle(ColorStyle s) {
        if (s == null) s = new ColorStyle();
        if (s.mode == null) s.mode = ColorMode.THRESHOLD;
        s.fixed = ColorUtil.normalize(s.fixed, "#FFFFFF");
        s.opacity = clamp(s.opacity, 0, 100);
        return s;
    }

    public static int clamp(int v, int lo, int hi) {
        return Math.max(lo, Math.min(hi, v));
    }
}
