package dev.nebula.visuals.mixin;

import dev.nebula.visuals.larp.LarpState;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.entity.model.PlayerEntityModel;
import net.minecraft.client.render.entity.state.PlayerEntityRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Hands in the air while bouncing. */
@Mixin(PlayerEntityModel.class)
public abstract class BounceArmsMixin {
    @Inject(method = "setAngles(Lnet/minecraft/client/render/entity/state/PlayerEntityRenderState;)V", at = @At("TAIL"))
    private void nebulavisuals$arms(PlayerEntityRenderState state, CallbackInfo ci) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null || state.id != mc.player.getId() || !LarpState.bouncing()) return;
        PlayerEntityModel model = (PlayerEntityModel) (Object) this;
        float wave = LarpState.hop() * 0.6f;
        model.rightArm.pitch = -2.4f - wave;
        model.leftArm.pitch = -2.4f - wave;
        model.rightArm.roll = 0.25f + wave * 0.4f;
        model.leftArm.roll = -0.25f - wave * 0.4f;
    }
}
