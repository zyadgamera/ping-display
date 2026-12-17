package dev.zyad.pingdisplay.gui;

import dev.zyad.pingdisplay.config.Settings;

import java.util.ArrayList;
import java.util.List;

import static dev.zyad.pingdisplay.gui.Opt.Category.COLORS;
import static dev.zyad.pingdisplay.gui.Opt.Category.GENERAL;
import static dev.zyad.pingdisplay.gui.Opt.Category.HUD;
import static dev.zyad.pingdisplay.gui.Opt.Category.NAME_TAGS;
import static dev.zyad.pingdisplay.gui.Opt.Category.TAB;

/** Every setting of the mod. Options marked hidden are edited in the HUD editor instead of the settings list. */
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
        String formatTip = "How the number is written.";
        String iconTip = "Optional symbol shown next to the ping.";
        String styleTip = "By ping range: uses the Good/OK/Bad/Terrible colors from the Colors page. By ping (smooth): blends the gradient colors by ping. Single color: one color you choose. Gradient: spreads the gradient colors across the text.";

        // ---------------- General ----------------
        l.add(Opt.bool("enabled", GENERAL, "Ping Display", "Turns every ping display on or off.",
                s -> s.enabled, (s, v) -> s.enabled = v));
        l.add(Opt.bool("hideUnknown", GENERAL, "Hide unknown ping", "A ping of 0 ms means the server has not reported one yet (always the case in singleplayer). When on, nothing is shown for those players.",
                s -> s.hideUnknown, (s, v) -> s.hideUnknown = v));
        l.add(Opt.action("presets", GENERAL, "Presets...", "Save, load, rename, delete, import and export complete setups.",
                SettingsScreen::openPresets));

        // ---------------- Tab list ----------------
        l.add(Opt.enumOpt("tab.scope", TAB, "Show ping for", "Who gets a ping next to their name in the tab list.",
                Settings.Scope.class, s -> s.tabScope, (s, v) -> s.tabScope = v));
        l.add(Opt.enumOpt("tab.format", TAB, "Format", formatTip,
                Settings.Format.class, s -> s.tabFormat, (s, v) -> s.tabFormat = v).without(Settings.Format.CUSTOM));
        l.add(Opt.enumOpt("tab.icon", TAB, "Icon", iconTip,
                Settings.Icon.class, s -> s.tabIcon, (s, v) -> s.tabIcon = v));
        l.add(Opt.enumOpt("tab.colorMode", TAB, "Color style", styleTip,
                Settings.ColorMode.class, s -> s.tabStyle.mode, (s, v) -> s.tabStyle.mode = v));
        l.add(Opt.color("tab.color", TAB, "Single color", "The color used when Color style is Single color.",
                s -> s.tabStyle.fixed, (s, v) -> s.tabStyle.fixed = v));

        // ---------------- Name tags ----------------
        l.add(Opt.enumOpt("tag.scope", NAME_TAGS, "Show ping for", "Whose name tag gets a ping. Name tags that Minecraft hides stay hidden.",
                Settings.Scope.class, s -> s.tagScope, (s, v) -> s.tagScope = v));
        l.add(Opt.enumOpt("tag.place", NAME_TAGS, "Position", "Show the ping before or after the player's name.",
                Settings.Placement.class, s -> s.tagPlacement, (s, v) -> s.tagPlacement = v));
        l.add(Opt.intOpt("tag.dist", NAME_TAGS, "Max distance", "Only add ping to name tags within this many blocks. 128 means no extra limit.",
                s -> s.tagMaxDistance, (s, v) -> s.tagMaxDistance = v).range(8, 128, 4, " blocks"));
        l.add(Opt.enumOpt("tag.format", NAME_TAGS, "Format", formatTip,
                Settings.Format.class, s -> s.tagFormat, (s, v) -> s.tagFormat = v).without(Settings.Format.CUSTOM));
        l.add(Opt.enumOpt("tag.icon", NAME_TAGS, "Icon", iconTip,
                Settings.Icon.class, s -> s.tagIcon, (s, v) -> s.tagIcon = v));
        l.add(Opt.enumOpt("tag.colorMode", NAME_TAGS, "Color style", styleTip,
                Settings.ColorMode.class, s -> s.tagStyle.mode, (s, v) -> s.tagStyle.mode = v));
        l.add(Opt.color("tag.color", NAME_TAGS, "Single color", "The color used when Color style is Single color.",
                s -> s.tagStyle.fixed, (s, v) -> s.tagStyle.fixed = v));

        // ---------------- HUD ----------------
        l.add(Opt.bool("hud.enabled", HUD, "Show HUD", "Shows a small ping box on your screen.",
                s -> s.hudEnabled, (s, v) -> s.hudEnabled = v));
        l.add(Opt.enumOpt("hud.target", HUD, "Show ping of", "Your own ping, or another player's ping by name.",
                Settings.HudTarget.class, s -> s.hudTarget, (s, v) -> s.hudTarget = v));
        l.add(Opt.text("hud.targetName", HUD, "Player name", "Used when 'Show ping of' is Another player. They must be on the same server.",
                s -> s.hudTargetName, (s, v) -> s.hudTargetName = v).maxLen(16));
        l.add(Opt.enumOpt("hud.format", HUD, "Format", formatTip,
                Settings.Format.class, s -> s.hudFormat, (s, v) -> s.hudFormat = v).without(Settings.Format.CUSTOM));
        l.add(Opt.enumOpt("hud.icon", HUD, "Icon", iconTip,
                Settings.Icon.class, s -> s.hudIcon, (s, v) -> s.hudIcon = v));
        l.add(Opt.action("hudEditor", HUD, "Edit HUD look & position...", "Drag the HUD where you want it and change its size, colors, background and outline with a live preview.",
                SettingsScreen::openHudEditor));

        // HUD editor options (hidden from the list; still reset / undone with the rest)
        l.add(Opt.intOpt("hud.posX", HUD, "HUD position X", "", s -> s.hudPosX, (s, v) -> s.hudPosX = v).range(0, 1000, 1, "").hid());
        l.add(Opt.intOpt("hud.posY", HUD, "HUD position Y", "", s -> s.hudPosY, (s, v) -> s.hudPosY = v).range(0, 1000, 1, "").hid());
        l.add(Opt.intOpt("hud.scale", HUD, "Size", "Scales the whole HUD, text included. You can also drag the corner handle.",
                s -> s.hudScalePct, (s, v) -> s.hudScalePct = v).range(50, 400, 5, "%").hid());
        l.add(Opt.enumOpt("hud.colorMode", HUD, "Style", styleTip,
                Settings.ColorMode.class, s -> s.hudStyle.mode, (s, v) -> s.hudStyle.mode = v).hid());
        l.add(Opt.color("hud.color", HUD, "Text color", "The color used when the style is Single color.",
                s -> s.hudStyle.fixed, (s, v) -> s.hudStyle.fixed = v).hid());
        l.add(Opt.intOpt("hud.opacity", HUD, "Text opacity", "How see-through the HUD text is.",
                s -> s.hudStyle.opacity, (s, v) -> s.hudStyle.opacity = v).range(10, 100, 5, "%").hid());
        l.add(Opt.color("hud.bg", HUD, "Background", "Background color of the HUD.",
                s -> s.hudBgColor, (s, v) -> s.hudBgColor = v).hid());
        l.add(Opt.intOpt("hud.bgOpacity", HUD, "Background opacity", "0% is fully transparent.",
                s -> s.hudBgOpacity, (s, v) -> s.hudBgOpacity = v).range(0, 100, 5, "%").hid());
        l.add(Opt.bool("hud.rounded", HUD, "Rounded corners", "Rounds the corners of the HUD.",
                s -> s.hudRounded, (s, v) -> s.hudRounded = v).hid());
        l.add(Opt.intOpt("hud.radius", HUD, "Corner size", "How round the corners are.",
                s -> s.hudRadius, (s, v) -> s.hudRadius = v).range(1, 8, 1, " px").hid());
        l.add(Opt.bool("hud.border", HUD, "Outline", "Draws an outline around the HUD.",
                s -> s.hudBorder, (s, v) -> s.hudBorder = v).hid());
        l.add(Opt.intOpt("hud.borderThickness", HUD, "Thickness", "Outline width in pixels.",
                s -> s.hudBorderThickness, (s, v) -> s.hudBorderThickness = v).range(1, 4, 1, " px").hid());
        l.add(Opt.color("hud.borderColor", HUD, "Outline color", "Color of the outline.",
                s -> s.hudBorderColor, (s, v) -> s.hudBorderColor = v).hid());

        // ---------------- Colors (shared by tab list, name tags and HUD) ----------------
        l.add(Opt.color("col.good", COLORS, "Good ping color", "Default green.", s -> s.colorGood, (s, v) -> s.colorGood = v));
        l.add(Opt.intOpt("thr.low", COLORS, "Good up to", "Pings up to this value use the Good color.",
                s -> s.threshLow, (s, v) -> s.threshLow = v).range(0, 500, 5, " ms"));
        l.add(Opt.color("col.ok", COLORS, "OK ping color", "Default yellow.", s -> s.colorOk, (s, v) -> s.colorOk = v));
        l.add(Opt.intOpt("thr.mid", COLORS, "OK up to", "Pings up to this value use the OK color.",
                s -> s.threshMid, (s, v) -> s.threshMid = v).range(0, 500, 5, " ms"));
        l.add(Opt.color("col.warn", COLORS, "Bad ping color", "Default orange.", s -> s.colorWarn, (s, v) -> s.colorWarn = v));
        l.add(Opt.intOpt("thr.high", COLORS, "Bad up to", "Pings up to this value use the Bad color. Anything higher uses the Terrible color.",
                s -> s.threshHigh, (s, v) -> s.threshHigh = v).range(0, 1000, 5, " ms"));
        l.add(Opt.color("col.bad", COLORS, "Terrible ping color", "Default red.", s -> s.colorBad, (s, v) -> s.colorBad = v));
        l.add(Opt.color("grad.1", COLORS, "Gradient start", "First color of the gradient styles.",
                s -> s.gradient1, (s, v) -> s.gradient1 = v));
        l.add(Opt.color("grad.2", COLORS, "Gradient middle", "Middle color of the gradient styles.",
                s -> s.gradient2, (s, v) -> s.gradient2 = v));
        l.add(Opt.color("grad.3", COLORS, "Gradient end", "Last color of the gradient styles.",
                s -> s.gradient3, (s, v) -> s.gradient3 = v));
        l.add(Opt.bool("grad.anim", COLORS, "Animate gradient", "Makes the Gradient style slowly flow across the text.",
                s -> s.gradientAnimated, (s, v) -> s.gradientAnimated = v));
        return l;
    }
}
