package dev.zyad.pingdisplay.core;

import dev.zyad.pingdisplay.config.ConfigManager;
import dev.zyad.pingdisplay.config.Settings;
import dev.zyad.pingdisplay.gui.HudEditScreen;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.PlayerListEntry;

public final class HudController {
    private HudController() { }

    public static void render(DrawContext ctx) {
        MinecraftClient mc = MinecraftClient.getInstance();
        Settings s = ConfigManager.active();
        if (!s.enabled || !s.hudEnabled || mc.player == null || mc.options.hudHidden) return;
        if (mc.currentScreen instanceof HudEditScreen) return; // the editor draws its own preview
        PlayerListEntry entry = PingService.hudEntry(mc, s);
        if (entry == null) return;
        int ping = PingService.ping(entry);
        if (s.hideUnknown && ping <= 0) return;
        HudRenderer.draw(ctx, s, HudRenderer.smooth(ping, s.hudAnimations));
    }
}
