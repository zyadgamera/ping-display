package dev.zyad.pingdisplay.config;

/**
 * The whole configuration. Older config files with extra keys still load fine (unknown keys are ignored),
 * and the keys that still exist keep their names.
 */
public class Settings {
    public boolean enabled = true;
    public boolean showTab = true;
    public boolean showTags = true;
    public boolean showHud = true;
    public boolean colorByPing = true;

    /** HUD position as 0..1000 across the free space of the screen, so it looks the same at any resolution or GUI scale. */
    public int hudPosX = 0;
    public int hudPosY = 0;
    public int hudScalePct = 100;

    public Settings copy() {
        Settings c = new Settings();
        c.enabled = enabled;
        c.showTab = showTab;
        c.showTags = showTags;
        c.showHud = showHud;
        c.colorByPing = colorByPing;
        c.hudPosX = hudPosX;
        c.hudPosY = hudPosY;
        c.hudScalePct = hudScalePct;
        return c;
    }

    public Settings sanitize() {
        hudPosX = clamp(hudPosX, 0, 1000);
        hudPosY = clamp(hudPosY, 0, 1000);
        hudScalePct = clamp(hudScalePct, 50, 400);
        return this;
    }

    public static int clamp(int v, int lo, int hi) {
        return Math.max(lo, Math.min(hi, v));
    }
}
