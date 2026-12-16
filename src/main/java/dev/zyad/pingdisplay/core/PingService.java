package dev.zyad.pingdisplay.core;

import dev.zyad.pingdisplay.config.ConfigManager;
import dev.zyad.pingdisplay.config.Settings;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayNetworkHandler;
import net.minecraft.client.network.PlayerListEntry;

import java.util.IdentityHashMap;

/**
 * Reads the latency values Minecraft already tracks in its player list (no extra network requests)
 * and caches them, refreshing on the configured interval.
 */
public final class PingService {
    private static final IdentityHashMap<PlayerListEntry, Integer> CACHE = new IdentityHashMap<>();
    private static long lastRefresh = 0;
    private static long lastRev = -1;
    private static PlayerListEntry other;

    private PingService() { }

    public static void tick(MinecraftClient mc) {
        ClientPlayNetworkHandler handler = mc.getNetworkHandler();
        if (handler == null || mc.player == null) {
            if (!CACHE.isEmpty()) clear();
            return;
        }
        Settings s = ConfigManager.active();
        long now = System.currentTimeMillis();
        if (lastRev != ConfigManager.rev) {
            lastRev = ConfigManager.rev;
            lastRefresh = 0;
        }
        if (now - lastRefresh < s.intervalMillis()) return;
        lastRefresh = now;

        CACHE.clear();
        for (PlayerListEntry entry : handler.getPlayerList()) {
            CACHE.put(entry, entry.getLatency());
        }
        other = null;
        if (s.hudTarget == Settings.HudTarget.OTHER && s.hudTargetName != null && !s.hudTargetName.isBlank()) {
            other = handler.getPlayerListEntry(s.hudTargetName.trim());
        }
    }

    public static void clear() {
        CACHE.clear();
        other = null;
        lastRefresh = 0;
    }

    /** Cached latency in ms for a player list entry (falls back to the live value for brand-new entries). */
    public static int ping(PlayerListEntry entry) {
        Integer v = CACHE.get(entry);
        return v != null ? v : entry.getLatency();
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
