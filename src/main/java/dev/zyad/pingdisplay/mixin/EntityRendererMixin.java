package dev.zyad.pingdisplay.mixin;

import dev.zyad.pingdisplay.core.PingFormatter;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.entity.EntityRenderer;
import net.minecraft.client.render.entity.state.EntityRenderState;
import net.minecraft.entity.Entity;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(EntityRenderer.class)
public abstract class EntityRendererMixin<T extends Entity, S extends EntityRenderState> {
    /**
     * Vanilla only sets displayName when it decided a name tag should be shown (visibility, teams, sneaking rules),
     * so we only ever add ping to a name tag that already exists.
     */
    @Inject(method = "updateRenderState", at = @At("TAIL"))
    private void pingdisplay$addPing(T entity, S state, float tickDelta, CallbackInfo ci) {
        if (state.displayName != null && entity instanceof AbstractClientPlayerEntity player) {
            Text result = PingFormatter.tagText(player, state.displayName);
            if (result != null) state.displayName = result;
        }
    }
}
