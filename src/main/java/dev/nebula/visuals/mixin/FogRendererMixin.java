package dev.nebula.visuals.mixin;

import dev.nebula.visuals.NebulaClient;
import dev.nebula.visuals.config.Modules;
import java.nio.ByteBuffer;
import net.minecraft.block.enums.CameraSubmersionType;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.fog.FogRenderer;
import net.minecraft.entity.effect.StatusEffects;
import org.joml.Vector4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * The only mixin. Edits the values written into the fog uniform buffer: colour, and the environmental
 * fog distances, which can only move closer than vanilla so the module never helps the player see further.
 */
@Mixin(FogRenderer.class)
public abstract class FogRendererMixin {
    private static final String WRITE = "applyFog(Ljava/nio/ByteBuffer;ILorg/joml/Vector4f;FFFFFF)V";

    private static boolean nebula$active() {
        MinecraftClient mc = MinecraftClient.getInstance();
        return NebulaClient.active(Modules.fog) && mc.player != null
                && mc.gameRenderer.getCamera().getSubmersionType() == CameraSubmersionType.NONE
                && !mc.player.hasStatusEffect(StatusEffects.BLINDNESS) && !mc.player.hasStatusEffect(StatusEffects.DARKNESS);
    }

    @Inject(method = WRITE, at = @At("HEAD"))
    private void nebula$color(ByteBuffer buffer, int position, Vector4f color, float environmentalStart, float environmentalEnd,
                              float renderStart, float renderEnd, float skyEnd, float cloudEnd, CallbackInfo ci) {
        if (!nebula$active()) return;
        int argb = Modules.fogColor.argb();
        float a = (argb >>> 24) / 255f;
        color.x += ((argb >> 16 & 255) / 255f - color.x) * a;
        color.y += ((argb >> 8 & 255) / 255f - color.y) * a;
        color.z += ((argb & 255) / 255f - color.z) * a;
    }

    @ModifyVariable(method = WRITE, at = @At("HEAD"), argsOnly = true, ordinal = 0)
    private float nebula$start(float environmentalStart) {
        return nebula$active() ? Math.min(environmentalStart, Modules.fogEnd.f() * 0.25f) : environmentalStart;
    }

    @ModifyVariable(method = WRITE, at = @At("HEAD"), argsOnly = true, ordinal = 1)
    private float nebula$end(float environmentalEnd) {
        return nebula$active() ? Math.min(environmentalEnd, Modules.fogEnd.f()) : environmentalEnd;
    }
}
