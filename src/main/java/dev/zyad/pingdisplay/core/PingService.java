package dev.zyad.pingdisplay.core;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.PlayerListEntry;

/**
 * Caches Minecraft's server-reported latency. This is not an active ping probe:
 * vanilla servers decide when to send updated latency values.
 */
public final class PingService {
    private static final long STALE_AFTER_NANOS = 45_000_000_000L;
    private static volatile int selfPing = -1;
    private static volatile long lastSelfUpdateNanos;

    private PingService() { }

    /** Returns the local player's player-list entry, if available. */
    public static PlayerListEntry selfEntry(MinecraftClient client) {
        if (client == null || client.player == null || client.getNetworkHandler() == null) {
            return null;
        }
        return client.getNetworkHandler().getPlayerListEntry(client.player.getUuid());
    }

    /** Called by the PlayerListEntry mixin whenever vanilla applies a latency update. */
    public static void onLatencyUpdated(PlayerListEntry entry, int latency) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (entry != null && entry == selfEntry(mc)) {
            selfPing = latency;
            lastSelfUpdateNanos = System.nanoTime();
        }
    }

    /** Cached value: no player-list lookup is needed during HUD rendering. */
    public static int getSelfPing() {
        return selfPing;
    }

    /** True when no update has arrived yet or the last server-reported value is old. */
    public static boolean isSelfLatencyStale() {
        long updated = lastSelfUpdateNanos;
        return updated == 0L || System.nanoTime() - updated > STALE_AFTER_NANOS;
    }

    public static void reset() {
        selfPing = -1;
        lastSelfUpdateNanos = 0L;
    }
}
