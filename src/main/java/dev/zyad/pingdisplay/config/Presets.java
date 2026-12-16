package dev.zyad.pingdisplay.config;

import dev.zyad.pingdisplay.config.ConfigManager.Preset;
import dev.zyad.pingdisplay.config.Settings.ColorMode;
import dev.zyad.pingdisplay.config.Settings.Format;
import dev.zyad.pingdisplay.config.Settings.Icon;
import dev.zyad.pingdisplay.config.Settings.Interval;
import dev.zyad.pingdisplay.config.Settings.Scope;

import java.util.ArrayList;
import java.util.List;

/** Starter presets created on first launch. Users can edit, rename or delete them. */
final class Presets {
    private Presets() { }

    static List<Preset> builtins() {
        List<Preset> list = new ArrayList<>();

        Settings minimal = new Settings();
        minimal.tagScope = Scope.OFF;
        minimal.hudEnabled = false;
        minimal.tabStyle.mode = ColorMode.FIXED;
        minimal.tabStyle.fixed = "#AAAAAA";
        list.add(new Preset("Minimal", minimal));

        Settings pvp = new Settings();
        pvp.tagScope = Scope.OFF;
        pvp.hudScalePct = 120;
        pvp.hudBorder = true;
        pvp.interval = Interval.MS_250;
        list.add(new Preset("PvP", pvp));

        Settings competitive = new Settings();
        competitive.tagScope = Scope.OTHERS;
        competitive.hudFormat = Format.MS;
        competitive.interval = Interval.MS_250;
        list.add(new Preset("Competitive", competitive));

        Settings colorful = new Settings();
        colorful.tabStyle.mode = ColorMode.TEXT_GRADIENT;
        colorful.tagStyle.mode = ColorMode.TEXT_GRADIENT;
        colorful.hudStyle.mode = ColorMode.TEXT_GRADIENT;
        colorful.gradientStops = 4;
        colorful.gradient1 = "#FF5555";
        colorful.gradient2 = "#FFAA00";
        colorful.gradient3 = "#55FF55";
        colorful.gradient4 = "#55FFFF";
        colorful.gradientAnimated = true;
        list.add(new Preset("Colorful", colorful));

        Settings cleanHud = new Settings();
        cleanHud.tabScope = Scope.OFF;
        cleanHud.tagScope = Scope.OFF;
        cleanHud.hudIcon = Icon.DOT;
        cleanHud.hudRadius = 5;
        cleanHud.hudBgOpacity = 35;
        list.add(new Preset("Clean HUD", cleanHud));

        return list;
    }
}
