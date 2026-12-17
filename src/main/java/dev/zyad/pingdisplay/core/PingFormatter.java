package dev.zyad.pingdisplay.core;

import dev.zyad.pingdisplay.config.ConfigManager;
import dev.zyad.pingdisplay.config.Settings;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.network.ClientPlayNetworkHandler;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.text.Style;
import net.minecraft.text.Text;

/** Builds the ping text. Colors: green up to 60 ms, yellow up to 120, orange up to 200, red above. */
public final class PingFormatter {
    private static final Text[] COLORED = new Text[1000];
    private static final Text[] PLAIN = new Text[1000];

    private PingFormatter() { }

    /** Tab list entry text with ping appended, or null to leave vanilla untouched. */
    public static Text tabText(PlayerListEntry entry, Text original) {
        Settings s = ConfigManager.active();
        if (!s.enabled || !s.showTab) return null;
        int ping = entry.getLatency();
        if (ping <= 0) return null; // 0 = the server has not reported a ping yet
        return Text.empty().append(original).append(Text.literal(" ")).append(pingText(ping, s.colorByPing));
    }

    /**
     * Name tag text with ping appended, or null to leave it untouched. Only called when vanilla already decided to
     * show a name tag, so crouching, teams and visibility rules stay exactly as in vanilla.
     */
    public static Text tagText(AbstractClientPlayerEntity player, Text original) {
        Settings s = ConfigManager.active();
        if (!s.enabled || !s.showTags) return null;
        ClientPlayNetworkHandler handler = MinecraftClient.getInstance().getNetworkHandler();
        if (handler == null) return null;
        PlayerListEntry entry = handler.getPlayerListEntry(player.getUuid());
        if (entry == null) return null;
        int ping = entry.getLatency();
        if (ping <= 0) return null;
        return Text.empty().append(original).append(Text.literal(" ")).append(pingText(ping, s.colorByPing));
    }

    public static Text pingText(int ping, boolean color) {
        if (ping < 0) ping = 0;
        if (ping >= 1000) return build(ping, color);
        Text[] cache = color ? COLORED : PLAIN;
        Text t = cache[ping];
        if (t == null) {
            t = build(ping, color);
            cache[ping] = t;
        }
        return t;
    }

    private static Text build(int ping, boolean color) {
        int rgb = color ? colorFor(ping) : 0xFFFFFF;
        return Text.literal(ping + "ms").setStyle(Style.EMPTY.withColor(rgb));
    }

    public static int colorFor(int ping) {
        if (ping <= 60) return 0x55FF55;
        if (ping <= 120) return 0xFFFF55;
        if (ping <= 200) return 0xFFAA00;
        return 0xFF5555;
    }
}
