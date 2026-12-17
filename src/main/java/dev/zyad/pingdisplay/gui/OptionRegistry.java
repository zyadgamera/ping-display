package dev.zyad.pingdisplay.gui;

import dev.zyad.pingdisplay.config.Settings;

import java.util.ArrayList;
import java.util.List;

import static dev.zyad.pingdisplay.gui.Opt.Category.ADVANCED;
import static dev.zyad.pingdisplay.gui.Opt.Category.COLORS;
import static dev.zyad.pingdisplay.gui.Opt.Category.GENERAL;
import static dev.zyad.pingdisplay.gui.Opt.Category.HUD;
import static dev.zyad.pingdisplay.gui.Opt.Category.NAME_TAGS;
import static dev.zyad.pingdisplay.gui.Opt.Category.PERFORMANCE;
import static dev.zyad.pingdisplay.gui.Opt.Category.TAB;

/** Every setting shown in the settings screen. */
public final class OptionRegistry {
    public static final Settings DEFAULTS = new Settings();
    private static final List<Opt> ALL = build();

    private OptionRegistry() { }

    public static List<Opt> all() { return ALL; }

    public static Opt byKey(String key) {
        for (Opt o : ALL) {
            if (o.key.equals(key)) return o;
        }
        throw new IllegalArgumentException("Unknown option " + key);
    }

    private static List<Opt> build() {
        List<Opt> l = new ArrayList<>();
        String fmtTip = "Pick how the ping is written. Custom uses your own text below.";
        String customTip = "Used when Format is Custom. Placeholders: {ping} = the number, {icon} = the chosen icon.";

        // ---------------- General ----------------
        l.add(Opt.bool("enabled", GENERAL, "Enable Ping Display", "Master switch. Turns every ping display on or off.",
                s -> s.enabled, (s, v) -> s.enabled = v));
        l.add(Opt.action("presets", GENERAL, "Presets...", "Create, load, rename, delete, import and export presets.",
                SettingsScreen::openPresets));
        l.add(Opt.action("hudEditor", GENERAL, "Edit HUD position & size...", "Drag the ping HUD where you want it and resize it with the corner handle.",
                SettingsScreen::openHudEditor));

        // ---------------- Tab list ----------------
        l.add(Opt.enumOpt("tab.scope", TAB, "Show ping for", "Who gets a ping next to their name in the tab list.",
                Settings.Scope.class, s -> s.tabScope, (s, v) -> s.tabScope = v));
        l.add(Opt.enumOpt("tab.format", TAB, "Format", fmtTip,
                Settings.Format.class, s -> s.tabFormat, (s, v) -> s.tabFormat = v));
        l.add(Opt.text("tab.custom", TAB, "Custom format", customTip,
                s -> s.tabCustom, (s, v) -> s.tabCustom = v).adv().maxLen(32));
        l.add(Opt.enumOpt("tab.icon", TAB, "Icon", "Optional symbol shown next to the ping.",
                Settings.Icon.class, s -> s.tabIcon, (s, v) -> s.tabIcon = v));

        // ---------------- Name tags ----------------
        l.add(Opt.enumOpt("tag.scope", NAME_TAGS, "Show ping for", "Whose name tag gets a ping. Name tags that vanilla Minecraft hides stay hidden.",
                Settings.Scope.class, s -> s.tagScope, (s, v) -> s.tagScope = v));
        l.add(Opt.bool("tag.sneak", NAME_TAGS, "Hide while crouching", "Remove the ping from a player's name tag while they are crouching.",
                s -> s.tagHideSneak, (s, v) -> s.tagHideSneak = v));
        l.add(Opt.intOpt("tag.dist", NAME_TAGS, "Max distance", "Only show name tag ping within this many blocks. 128 means no extra limit.",
                s -> s.tagMaxDistance, (s, v) -> s.tagMaxDistance = v).range(8, 128, 4, " blocks"));
        l.add(Opt.enumOpt("tag.place", NAME_TAGS, "Position", "Show the ping before or after the player's name.",
                Settings.Placement.class, s -> s.tagPlacement, (s, v) -> s.tagPlacement = v));
        l.add(Opt.enumOpt("tag.format", NAME_TAGS, "Format", fmtTip,
                Settings.Format.class, s -> s.tagFormat, (s, v) -> s.tagFormat = v));
        l.add(Opt.text("tag.custom", NAME_TAGS, "Custom format", customTip,
                s -> s.tagCustom, (s, v) -> s.tagCustom = v).adv().maxLen(32));
        l.add(Opt.enumOpt("tag.icon", NAME_TAGS, "Icon", "Optional symbol shown next to the ping.",
                Settings.Icon.class, s -> s.tagIcon, (s, v) -> s.tagIcon = v));

        // ---------------- HUD ----------------
        l.add(Opt.bool("hud.enabled", HUD, "Show ping HUD", "Shows a small ping box on your screen.",
                s -> s.hudEnabled, (s, v) -> s.hudEnabled = v));
        l.add(Opt.enumOpt("hud.target", HUD, "Show ping of", "Your own ping, or the ping of another player by name.",
                Settings.HudTarget.class, s -> s.hudTarget, (s, v) -> s.hudTarget = v));
        l.add(Opt.text("hud.targetName", HUD, "Player name", "Name of the player to track when 'Another player' is selected. They must be on the server.",
                s -> s.hudTargetName, (s, v) -> s.hudTargetName = v).maxLen(16));
        l.add(Opt.enumOpt("hud.format", HUD, "Format", fmtTip,
                Settings.Format.class, s -> s.hudFormat, (s, v) -> s.hudFormat = v));
        l.add(Opt.text("hud.custom", HUD, "Custom format", customTip,
                s -> s.hudCustom, (s, v) -> s.hudCustom = v).adv().maxLen(32));
        l.add(Opt.enumOpt("hud.icon", HUD, "Icon", "Optional symbol shown next to the ping.",
                Settings.Icon.class, s -> s.hudIcon, (s, v) -> s.hudIcon = v));
        l.add(Opt.intOpt("hud.x", HUD, "Position X", "Distance from the left edge of the screen (GUI pixels). Use the HUD editor to drag it instead.",
                s -> s.hudX, (s, v) -> s.hudX = v).range(0, 1920, 1, ""));
        l.add(Opt.intOpt("hud.y", HUD, "Position Y", "Distance from the top edge of the screen (GUI pixels).",
                s -> s.hudY, (s, v) -> s.hudY = v).range(0, 1080, 1, ""));
        l.add(Opt.intOpt("hud.scale", HUD, "Size", "Scales the whole HUD box, text included.",
                s -> s.hudScalePct, (s, v) -> s.hudScalePct = v).range(50, 400, 5, "%"));
        l.add(Opt.color("hud.bg", HUD, "Background color", "Color of the HUD background.",
                s -> s.hudBgColor, (s, v) -> s.hudBgColor = v));
        l.add(Opt.intOpt("hud.bgOpacity", HUD, "Background opacity", "0% is fully transparent.",
                s -> s.hudBgOpacity, (s, v) -> s.hudBgOpacity = v).range(0, 100, 5, "%"));
        l.add(Opt.bool("hud.border", HUD, "Border", "Draws an outline around the HUD.",
                s -> s.hudBorder, (s, v) -> s.hudBorder = v));
        l.add(Opt.color("hud.borderColor", HUD, "Border color", "Color of the outline.",
                s -> s.hudBorderColor, (s, v) -> s.hudBorderColor = v));
        l.add(Opt.intOpt("hud.borderThickness", HUD, "Border thickness", "Outline width in pixels.",
                s -> s.hudBorderThickness, (s, v) -> s.hudBorderThickness = v).range(1, 4, 1, " px").adv());
        l.add(Opt.bool("hud.rounded", HUD, "Rounded corners", "Rounds the corners of the HUD box.",
                s -> s.hudRounded, (s, v) -> s.hudRounded = v));
        l.add(Opt.intOpt("hud.radius", HUD, "Corner radius", "How round the corners are.",
                s -> s.hudRadius, (s, v) -> s.hudRadius = v).range(1, 8, 1, " px").adv());
        l.add(Opt.intOpt("hud.padX", HUD, "Padding (sides)", "Space between the text and the left/right edges.",
                s -> s.hudPadX, (s, v) -> s.hudPadX = v).range(0, 16, 1, " px").adv());
        l.add(Opt.intOpt("hud.padY", HUD, "Padding (top/bottom)", "Space between the text and the top/bottom edges.",
                s -> s.hudPadY, (s, v) -> s.hudPadY = v).range(0, 16, 1, " px").adv());
        l.add(Opt.bool("hud.anim", HUD, "Animations", "Smoothly slides the displayed number toward the real value instead of jumping.",
                s -> s.hudAnimations, (s, v) -> s.hudAnimations = v));
        l.add(Opt.bool("hud.shadow", HUD, "Text shadow", "Draws a shadow behind the HUD text.",
                s -> s.hudShadow, (s, v) -> s.hudShadow = v).adv());

        // ---------------- Colors & gradients ----------------
        String modeTip = "Fixed = one color. Thresholds = color by ping range. Smooth = blends along the gradient by ping. Text gradient = colors run across the text.";
        l.add(Opt.enumOpt("tab.colorMode", COLORS, "Tab list: color mode", modeTip,
                Settings.ColorMode.class, s -> s.tabStyle.mode, (s, v) -> s.tabStyle.mode = v));
        l.add(Opt.color("tab.color", COLORS, "Tab list: fixed color", "Used when the color mode is Fixed.",
                s -> s.tabStyle.fixed, (s, v) -> s.tabStyle.fixed = v));
        l.add(Opt.intOpt("tab.opacity", COLORS, "Tab list: opacity", "Tab list text cannot be truly transparent, so this dims the color toward the dark background.",
                s -> s.tabStyle.opacity, (s, v) -> s.tabStyle.opacity = v).range(0, 100, 5, "%"));
        l.add(Opt.enumOpt("tag.colorMode", COLORS, "Name tags: color mode", modeTip,
                Settings.ColorMode.class, s -> s.tagStyle.mode, (s, v) -> s.tagStyle.mode = v));
        l.add(Opt.color("tag.color", COLORS, "Name tags: fixed color", "Used when the color mode is Fixed.",
                s -> s.tagStyle.fixed, (s, v) -> s.tagStyle.fixed = v));
        l.add(Opt.intOpt("tag.opacity", COLORS, "Name tags: opacity", "Name tag text cannot be truly transparent, so this dims the color toward the dark background.",
                s -> s.tagStyle.opacity, (s, v) -> s.tagStyle.opacity = v).range(0, 100, 5, "%"));
        l.add(Opt.enumOpt("hud.colorMode", COLORS, "HUD: color mode", modeTip,
                Settings.ColorMode.class, s -> s.hudStyle.mode, (s, v) -> s.hudStyle.mode = v));
        l.add(Opt.color("hud.color", COLORS, "HUD: fixed color", "Used when the color mode is Fixed.",
                s -> s.hudStyle.fixed, (s, v) -> s.hudStyle.fixed = v));
        l.add(Opt.intOpt("hud.opacity", COLORS, "HUD: text opacity", "Real transparency for the HUD text.",
                s -> s.hudStyle.opacity, (s, v) -> s.hudStyle.opacity = v).range(0, 100, 5, "%"));

        l.add(Opt.intOpt("thr.low", COLORS, "Good ping up to", "Pings up to this value use the 'good' color (default green).",
                s -> s.threshLow, (s, v) -> s.threshLow = v).range(0, 500, 5, " ms"));
        l.add(Opt.intOpt("thr.mid", COLORS, "OK ping up to", "Pings up to this value use the 'OK' color (default yellow).",
                s -> s.threshMid, (s, v) -> s.threshMid = v).range(0, 500, 5, " ms"));
        l.add(Opt.intOpt("thr.high", COLORS, "Bad ping up to", "Pings up to this value use the 'bad' color (default orange). Anything higher uses the 'terrible' color.",
                s -> s.threshHigh, (s, v) -> s.threshHigh = v).range(0, 1000, 5, " ms"));
        l.add(Opt.color("col.good", COLORS, "Good color", "Default green.", s -> s.colorGood, (s, v) -> s.colorGood = v));
        l.add(Opt.color("col.ok", COLORS, "OK color", "Default yellow.", s -> s.colorOk, (s, v) -> s.colorOk = v));
        l.add(Opt.color("col.warn", COLORS, "Bad color", "Default orange.", s -> s.colorWarn, (s, v) -> s.colorWarn = v));
        l.add(Opt.color("col.bad", COLORS, "Terrible color", "Default red.", s -> s.colorBad, (s, v) -> s.colorBad = v));

        l.add(Opt.intOpt("grad.stops", COLORS, "Gradient colors", "How many colors the gradient uses (2 to 4).",
                s -> s.gradientStops, (s, v) -> s.gradientStops = v).range(2, 4, 1, ""));
        l.add(Opt.color("grad.1", COLORS, "Gradient color 1", "First gradient color (low ping / start of text).",
                s -> s.gradient1, (s, v) -> s.gradient1 = v));
        l.add(Opt.color("grad.2", COLORS, "Gradient color 2", "Second gradient color.",
                s -> s.gradient2, (s, v) -> s.gradient2 = v));
        l.add(Opt.color("grad.3", COLORS, "Gradient color 3", "Third gradient color (used when 3 or more colors).",
                s -> s.gradient3, (s, v) -> s.gradient3 = v));
        l.add(Opt.color("grad.4", COLORS, "Gradient color 4", "Fourth gradient color (used when 4 colors).",
                s -> s.gradient4, (s, v) -> s.gradient4 = v));
        l.add(Opt.intOpt("grad.max", COLORS, "Gradient max ping", "For the 'By ping (smooth)' mode: the ping that reaches the last gradient color.",
                s -> s.gradientMaxPing, (s, v) -> s.gradientMaxPing = v).range(50, 1000, 10, " ms").adv());
        l.add(Opt.bool("grad.anim", COLORS, "Animate text gradient", "Makes the 'Text gradient' mode slowly flow.",
                s -> s.gradientAnimated, (s, v) -> s.gradientAnimated = v));
        l.add(Opt.intOpt("grad.speed", COLORS, "Animation speed", "How fast the animated gradient flows.",
                s -> s.gradientSpeed, (s, v) -> s.gradientSpeed = v).range(10, 300, 10, "%").adv());

        // ---------------- Performance ----------------
        l.add(Opt.enumOpt("perf.interval", PERFORMANCE, "Update interval", "How often ping values are re-read from the player list. Longer is lighter on performance.",
                Settings.Interval.class, s -> s.interval, (s, v) -> s.interval = v));
        l.add(Opt.intOpt("perf.custom", PERFORMANCE, "Custom interval", "Used when the update interval is set to Custom.",
                s -> s.customInterval, (s, v) -> s.customInterval = v).range(50, 10000, 50, " ms"));

        // ---------------- Advanced ----------------
        l.add(Opt.bool("adv.hideUnknown", ADVANCED, "Hide unknown ping", "Hides the ping while the server has not reported one yet (shown as 0 ms, e.g. in singleplayer).",
                s -> s.hideUnknown, (s, v) -> s.hideUnknown = v));
        l.add(Opt.intOpt("adv.cap", ADVANCED, "Ping display cap", "Pings above this are shown as e.g. 999+. 0 disables the cap.",
                s -> s.pingCap, (s, v) -> s.pingCap = v).range(0, 2000, 50, " ms"));
        l.add(Opt.text("adv.sep", ADVANCED, "Name/ping separator", "Text placed between the player name and the ping in the tab list and name tags.",
                s -> s.separator, (s, v) -> s.separator = v).maxLen(8));
        return l;
    }
}
