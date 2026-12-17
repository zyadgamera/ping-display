package dev.zyad.pingdisplay;

import dev.zyad.pingdisplay.config.ConfigManager;
import dev.zyad.pingdisplay.core.HudController;
import dev.zyad.pingdisplay.core.PingService;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class PingDisplayMod implements ClientModInitializer {
    public static final String ID = "pingdisplay";
    public static final Logger LOGGER = LoggerFactory.getLogger(ID);

    @Override
    public void onInitializeClient() {
        ConfigManager.load();

        ClientTickEvents.END_CLIENT_TICK.register(PingService::tick);
        HudRenderCallback.EVENT.register((context, tickCounter) -> HudController.render(context));

        ClientPlayConnectionEvents.JOIN.register((handler, sender, client) -> PingService.clear());
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> {
            PingService.clear();
            ConfigManager.setPreview(null);
        });
    }
}
