package dev.zyad.pingdisplay.mixin;

import dev.zyad.pingdisplay.core.PingFormatter;
import net.minecraft.client.gui.hud.PlayerListHud;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(PlayerListHud.class)
public abstract class PlayerListHudMixin {
    /** Vanilla measures column widths from this text, so appending here keeps the tab layout correct. */
    @Inject(method = "getPlayerName", at = @At("RETURN"), cancellable = true)
    private void pingdisplay$appendPing(PlayerListEntry entry, CallbackInfoReturnable<Text> cir) {
        Text result = PingFormatter.tabText(entry, cir.getReturnValue());
        if (result != null) cir.setReturnValue(result);
    }
}
