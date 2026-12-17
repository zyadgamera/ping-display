package dev.zyad.pingdisplay.mixin;

import dev.zyad.pingdisplay.core.PingService;
import net.minecraft.client.network.PlayerListEntry;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PlayerListEntry.class)
public abstract class PlayerListEntryMixin {
    @Inject(method = "setLatency", at = @At("TAIL"))
    private void pingdisplay$trackLatencyUpdate(int latency, CallbackInfo ci) {
        PingService.onLatencyUpdated((PlayerListEntry) (Object) this, latency);
    }
}
