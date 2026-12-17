package dev.zyad.pingdisplay.core;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayNetworkHandler;
import net.minecraft.client.network.PlayerListEntry;

/** Ping is always read straight from the latency Minecraft keeps on each player list entry, so it is never stale or estimated. */
public final class PingService {
    private PingService() { }

    public static PlayerListEntry selfEntry(MinecraftClient mc) {
        ClientPlayNetworkHandler handler = mc.getNetworkHandler();
        if (handler == null || mc.player == null) return null;
        return handler.getPlayerListEntry(mc.player.getUuid());
    }
}
