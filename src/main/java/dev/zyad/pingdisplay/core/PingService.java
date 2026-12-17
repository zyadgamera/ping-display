package dev.zyad.pingdisplay.core;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayNetworkHandler;
import net.minecraft.client.network.PlayerListEntry;

/**
 * Reads Minecraft's server-reported latency. This is not an active ping probe:
 * vanilla servers decide when to send updated latency values.
 */
public final class PingService {
    private static final long STALE_AFTER_NANOS = 45_000_000_000L;
    private static volatile long lastSelfUpdateNanos;

    private PingService() { }

    public static PlayerListEntry selfEntry(MinecraftClient mc) {
        ClientPlayNetworkHandler handler = mc.getNetworkHandler();
        if (handler == null || mc.player == null) return null;
        return handler.getPlayerListEntry(mc.player.getUuid());
    }

    /** Called by the PlayerListEntry mixin whenever vanilla applies a latency update. */
    public static void onLatencyUpdated(PlayerListEntry entry) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player != null && entry.getProfile().getId().equals(mc.player.getUuid())) {
            lastSelfUpdateNanos = System.nanoTime();
        }
    }

    /** True when no update has arrived yet or the last server-reported value is old. */
    public static boolean isSelfLatencyStale() {
        long updated = lastSelfUpdateNanos;
        return updated == 0L || System.nanoTime() - updated > STALE_AFTER_NANOS;
    }

    public static void reset() {
        lastSelfUpdateNanos = 0L;
    }
}
