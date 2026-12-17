package dev.zyad.pingdisplay.core;

import dev.zyad.pingdisplay.config.ConfigManager;
import dev.zyad.pingdisplay.config.Settings;
import dev.zyad.pingdisplay.gui.HudEditScreen;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;

public final class HudController {
    private HudController() { }

    public static void render(DrawContext ctx) {
        MinecraftClient mc = MinecraftClient.getInstance();
        Settings s = ConfigManager.active();
        if (!s.enabled || !s.showHud || mc.player == null || mc.options.hudHidden) return;
        if (mc.currentScreen instanceof HudEditScreen) return;
        int ping = PingService.getSelfPing();
        if (ping <= 0) return;
        HudRenderer.draw(ctx, s, ping, PingService.isSelfLatencyStale());
    }
}
