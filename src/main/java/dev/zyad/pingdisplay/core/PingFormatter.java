package dev.zyad.pingdisplay.core;

import dev.zyad.pingdisplay.config.ConfigManager;
import dev.zyad.pingdisplay.config.Settings;
import dev.zyad.pingdisplay.config.Settings.ColorMode;
import dev.zyad.pingdisplay.config.Settings.ColorStyle;
import dev.zyad.pingdisplay.config.Settings.Format;
import dev.zyad.pingdisplay.config.Settings.Icon;
import dev.zyad.pingdisplay.config.Settings.Scope;
import dev.zyad.pingdisplay.util.ColorUtil;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.network.ClientPlayNetworkHandler;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.text.MutableText;
import net.minecraft.text.Style;
import net.minecraft.text.Text;

import java.util.HashMap;

/** Builds the coloured ping text for the tab list, name tags and HUD. Results are cached per (target, ping, animation frame). */
public final class PingFormatter {
    public enum Target { TAB, TAG, HUD }

    private static final HashMap<Long, Text> CACHE = new HashMap<>();
    private static long cacheRev = -1;
    private static final int ANIM_FRAMES = 48;
    private static final int FADE_TARGET = 0x202020;

    private PingFormatter() { }

    // ---------------- public entry points ----------------

    /** Tab list entry text with ping appended, or null to leave vanilla untouched. */
    public static Text tabText(PlayerListEntry entry, Text original) {
        Settings s = ConfigManager.active();
        if (!s.enabled || s.tabScope == Scope.OFF) return null;
        MinecraftClient mc = MinecraftClient.getInstance();
        boolean self = PingService.selfEntry(mc) == entry;
        if (!scopeAllows(s.tabScope, self)) return null;
        int ping = PingService.ping(entry);
        if (s.hideUnknown && ping <= 0) return null;
        Text pt = pingText(s, Target.TAB, ping);
        return Text.empty().append(original).append(Text.literal(s.separator)).append(pt);
    }

    /**
     * Name tag text with ping added, or null to leave the vanilla name tag untouched. This is only called when
     * vanilla already decided to show a name tag (visibility, teams, crouching rules all stay vanilla), so ping can
     * never reveal a name tag that Minecraft would have hidden.
     */
    public static Text tagText(AbstractClientPlayerEntity player, Text original) {
        Settings s = ConfigManager.active();
        if (!s.enabled || s.tagScope == Scope.OFF) return null;
        MinecraftClient mc = MinecraftClient.getInstance();
        ClientPlayNetworkHandler handler = mc.getNetworkHandler();
        if (handler == null || mc.player == null) return null;
        boolean self = player.getUuid().equals(mc.player.getUuid());
        if (!scopeAllows(s.tagScope, self)) return null;
        if (s.tagMaxDistance < 128) {
            double d = s.tagMaxDistance;
            if (mc.player.squaredDistanceTo(player) > d * d) return null;
        }
        PlayerListEntry entry = handler.getPlayerListEntry(player.getUuid());
        if (entry == null) return null;
        int ping = PingService.ping(entry);
        if (s.hideUnknown && ping <= 0) return null;
        Text pt = pingText(s, Target.TAG, ping);
        if (s.tagPlacement == Settings.Placement.BEFORE) {
            return Text.empty().append(pt).append(Text.literal(s.separator)).append(original);
        }
        return Text.empty().append(original).append(Text.literal(s.separator)).append(pt);
    }

    public static Text hudText(Settings s, int ping) {
        return pingText(s, Target.HUD, ping);
    }

    // ---------------- internals ----------------

    private static boolean scopeAllows(Scope scope, boolean self) {
        switch (scope) {
            case ALL: return true;
            case SELF: return self;
            case OTHERS: return !self;
            default: return false;
        }
    }

    private static ColorStyle style(Settings s, Target t) {
        switch (t) {
            case TAB: return s.tabStyle;
            case TAG: return s.tagStyle;
            default: return s.hudStyle;
        }
    }

    public static Text pingText(Settings s, Target t, int ping) {
        if (cacheRev != ConfigManager.rev || CACHE.size() > 2048) {
            CACHE.clear();
            cacheRev = ConfigManager.rev;
        }
        ColorStyle cs = style(s, t);
        int bucket = 0;
        if (cs.mode == ColorMode.TEXT_GRADIENT && s.gradientAnimated) {
            double cycleMs = 4000.0 * 100.0 / Math.max(10, s.gradientSpeed);
            double phase = (System.currentTimeMillis() % (long) cycleMs) / cycleMs;
            bucket = (int) (phase * ANIM_FRAMES);
        }
        long key = ((long) t.ordinal() << 48) | ((long) bucket << 32) | (ping & 0xFFFFFFFFL);
        Text cached = CACHE.get(key);
        if (cached != null) return cached;
        Text built = build(s, cs, t, label(s, t, ping), ping, bucket / (float) ANIM_FRAMES);
        CACHE.put(key, built);
        return built;
    }

    private static String label(Settings s, Target t, int ping) {
        Format f;
        String custom;
        Icon icon;
        switch (t) {
            case TAB: f = s.tabFormat; custom = s.tabCustom; icon = s.tabIcon; break;
            case TAG: f = s.tagFormat; custom = s.tagCustom; icon = s.tagIcon; break;
            default: f = s.hudFormat; custom = s.hudCustom; icon = s.hudIcon; break;
        }
        String tpl = f == Format.CUSTOM ? custom : f.template;
        if (tpl == null || tpl.isEmpty()) tpl = "{ping}";
        String num = (s.pingCap > 0 && ping > s.pingCap) ? s.pingCap + "+" : Integer.toString(ping);
        String out = tpl.replace("{ping}", num);
        if (tpl.contains("{icon}")) {
            out = out.replace("{icon}", icon.glyph).trim();
        } else if (icon != Icon.NONE) {
            out = icon.glyph + " " + out;
        }
        return out;
    }

    private static Text build(Settings s, ColorStyle cs, Target t, String str, int ping, float phase) {
        if (cs.mode == ColorMode.TEXT_GRADIENT) {
            int[] stops = ColorUtil.parseAll(s.stops());
            MutableText out = Text.empty();
            int n = str.length();
            for (int i = 0; i < n; i++) {
                float pos = n <= 1 ? 0f : (float) i / (n - 1);
                float tt = s.gradientAnimated ? tri((pos + phase) % 1f) : pos;
                int rgb = fade(ColorUtil.fromStops(stops, tt), t, cs);
                out.append(Text.literal(String.valueOf(str.charAt(i))).setStyle(Style.EMPTY.withColor(rgb)));
            }
            return out;
        }
        int rgb = fade(baseColor(s, cs, ping), t, cs);
        return Text.literal(str).setStyle(Style.EMPTY.withColor(rgb));
    }

    private static float tri(float x) {
        return x < 0.5f ? x * 2f : 2f - 2f * x;
    }

    private static int baseColor(Settings s, ColorStyle cs, int ping) {
        switch (cs.mode) {
            case FIXED:
                return ColorUtil.parse(cs.fixed, 0xFFFFFF);
            case THRESHOLD:
                if (ping <= s.threshLow) return ColorUtil.parse(s.colorGood, 0x55FF55);
                if (ping <= s.threshMid) return ColorUtil.parse(s.colorOk, 0xFFFF55);
                if (ping <= s.threshHigh) return ColorUtil.parse(s.colorWarn, 0xFFAA00);
                return ColorUtil.parse(s.colorBad, 0xFF5555);
            case PING_GRADIENT: {
                float t = Math.min(1f, ping / (float) Math.max(1, s.gradientMaxPing));
                return ColorUtil.fromStops(ColorUtil.parseAll(s.stops()), t);
            }
            default:
                return 0xFFFFFF;
        }
    }

    /** Tab/name-tag text can't carry real alpha, so opacity (if ever set below 100) dims the colour toward the dark background. The HUD uses true alpha. */
    private static int fade(int rgb, Target t, ColorStyle cs) {
        if (t == Target.HUD || cs.opacity >= 100) return rgb;
        return ColorUtil.blend(rgb, FADE_TARGET, cs.opacity / 100f);
    }
}
