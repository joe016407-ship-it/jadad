package dev.nebula.visuals.mixin;

import dev.nebula.visuals.larp.LarpState;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.entity.PlayerEntityRenderer;
import net.minecraft.client.render.entity.state.PlayerEntityRenderState;
import net.minecraft.entity.PlayerLikeEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Moves and seats the drawn model of the local player. The real player does not move. */
@Mixin(PlayerEntityRenderer.class)
public abstract class RidePoseMixin {
    @Inject(method = "updateRenderState(Lnet/minecraft/entity/PlayerLikeEntity;Lnet/minecraft/client/render/entity/state/PlayerEntityRenderState;F)V",
            at = @At("TAIL"))
    private void nebulavisuals$ride(PlayerLikeEntity entity, PlayerEntityRenderState state, float tickDelta, CallbackInfo ci) {
        if (entity != MinecraftClient.getInstance().player || !LarpState.riding()) return;
        state.y += LarpState.lift();
        state.shadowPieces.clear();
        if (!LarpState.bouncing()) {
            state.hasVehicle = true;
            state.bodyYaw = LarpState.yaw(tickDelta);
            state.relativeHeadYaw = 0;
        }
    }
}
