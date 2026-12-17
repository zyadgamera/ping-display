package dev.zyad.pingdisplay.core;

import dev.zyad.pingdisplay.config.ConfigManager;
import dev.zyad.pingdisplay.config.Settings;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayNetworkHandler;
import net.minecraft.client.network.PlayerListEntry;

/**
 * Ping values are read straight from the latency field Minecraft keeps on each player list entry, every time
 * they are drawn. There is no polling and no copy to go stale: whenever the server sends a new latency, the very
 * next frame shows it. Reading that field is as cheap as a cache lookup, so nothing needs to be cached.
 */
public final class PingService {
    private static PlayerListEntry other;
    private static long lastRev = -1;
    private static int ticks = 0;

    private PingService() { }

    /** Only used to keep the "another player" HUD target resolved (twice a second). */
    public static void tick(MinecraftClient mc) {
        ClientPlayNetworkHandler handler = mc.getNetworkHandler();
        if (handler == null || mc.player == null) {
            other = null;
            return;
        }
        boolean changed = lastRev != ConfigManager.rev;
        if (!changed && ++ticks < 10) return;
        ticks = 0;
        lastRev = ConfigManager.rev;
        Settings s = ConfigManager.active();
        other = null;
        if (s.hudTarget == Settings.HudTarget.OTHER && s.hudTargetName != null && !s.hudTargetName.isBlank()) {
            other = handler.getPlayerListEntry(s.hudTargetName.trim());
        }
    }

    public static void clear() {
        other = null;
        lastRev = -1;
    }

    /** Latest latency in ms as reported to this client for the given player. */
    public static int ping(PlayerListEntry entry) {
        return entry.getLatency();
    }

    public static PlayerListEntry selfEntry(MinecraftClient mc) {
        ClientPlayNetworkHandler handler = mc.getNetworkHandler();
        if (handler == null || mc.player == null) return null;
        return handler.getPlayerListEntry(mc.player.getUuid());
    }

    public static PlayerListEntry hudEntry(MinecraftClient mc, Settings s) {
        if (s.hudTarget == Settings.HudTarget.OTHER) return other;
        return selfEntry(mc);
    }
}
