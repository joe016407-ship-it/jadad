package dev.nebula.visuals.sky;

import dev.nebula.visuals.NebulaClient;
import dev.nebula.visuals.compat.Compat;
import dev.nebula.visuals.config.Modules;
import dev.nebula.visuals.overlay.OverlayManager;
import dev.nebula.visuals.render.ColorMath;
import java.util.Random;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.minecraft.block.enums.CameraSubmersionType;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayers;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.effect.StatusEffects;

/**
 * A depth-tested dome drawn around the camera after opaque terrain, so blocks always stay in front of it.
 * Colours are cached and refreshed a few rows per frame.
 */
public final class SkyRenderer {
    private SkyRenderer() {}
    private static final int SLICES = 128, STACKS = 56, ROWS_PER_FRAME = 6, MAX_STARS = 3000;
    private static final float LOWEST = -0.12f; // radians below the horizon

    private static final float[] dirX = new float[(SLICES + 1) * (STACKS + 1)], dirY = new float[dirX.length], dirZ = new float[dirX.length];
    private static final int[] colors = new int[dirX.length];
    private static final float[] stars = new float[MAX_STARS * 4];
    private static int nextRow, key;

    static {
        for (int j = 0; j <= STACKS; j++) {
            double pitch = LOWEST + (Math.PI / 2 - LOWEST) * j / STACKS;
            for (int i = 0; i <= SLICES; i++) {
                double yaw = Math.PI * 2 * i / SLICES;
                int n = j * (SLICES + 1) + i;
                dirX[n] = (float) (Math.cos(pitch) * Math.sin(yaw));
                dirY[n] = (float) Math.sin(pitch);
                dirZ[n] = (float) (Math.cos(pitch) * Math.cos(yaw));
            }
        }
        Random random = new Random(7);
        for (int i = 0; i < MAX_STARS; i++) {
            float y = 0.04f + random.nextFloat() * 0.96f, a = random.nextFloat() * 6.2832f, r = (float) Math.sqrt(1 - y * y);
            stars[i * 4] = r * (float) Math.sin(a);
            stars[i * 4 + 1] = y;
            stars[i * 4 + 2] = r * (float) Math.cos(a);
            stars[i * 4 + 3] = random.nextFloat() * 6.2832f;
        }
    }

    private static boolean wanted(MinecraftClient mc) {
        if (!NebulaClient.active(Modules.sky) || mc.world == null || mc.player == null || Compat.shaderPackInUse()) return false;
        // never weaken effects that are meant to limit vision
        if (mc.gameRenderer.getCamera().getSubmersionType() != CameraSubmersionType.NONE) return false;
        if (mc.player.hasStatusEffect(StatusEffects.BLINDNESS) || mc.player.hasStatusEffect(StatusEffects.DARKNESS)) return false;
        String dim = mc.world.getRegistryKey().getValue().toString();
        if (dim.equals("minecraft:the_nether") || dim.equals("minecraft:the_end")) return false;
        for (String excluded : Modules.skyExcluded.text.split(",")) if (excluded.equals(dim)) return false;
        return dim.equals("minecraft:overworld") ? Modules.skyOverworld.on() : Modules.skyOther.on();
    }

    public static void render(WorldRenderContext context) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (!wanted(mc)) return;
        float radius = mc.options.getClampedViewDistance() * 32f;
        float time = System.currentTimeMillis() % 3_600_000L / 1000f;
        int style = SkyShader.styleIndex(Modules.skyStyle.text);
        int top = Modules.skyTop.argb(), horizon = Modules.skyHorizon.argb(), glow = Modules.skyGlow.argb();

        int newKey = 31 * (31 * (31 * style + top) + horizon) + glow;
        int rows = newKey != key ? STACKS + 1 : ROWS_PER_FRAME; // full rebuild only when settings change
        key = newKey;
        for (int r = 0; r < rows; r++) {
            int j = nextRow;
            nextRow = (nextRow + 1) % (STACKS + 1);
            for (int i = 0; i <= SLICES; i++) {
                int n = j * (SLICES + 1) + i;
                colors[n] = SkyShader.color(style, dirX[n], dirY[n], dirZ[n], time * Modules.skySpeed.f(), top, horizon, glow);
            }
        }

        MatrixStack.Entry entry = context.matrices().peek();
        VertexConsumer quads = context.consumers().getBuffer(RenderLayers.debugQuads());
        for (int j = 0; j < STACKS; j++) {
            for (int i = 0; i < SLICES; i++) {
                int a = j * (SLICES + 1) + i, b = a + 1, c = a + SLICES + 2, d = a + SLICES + 1;
                vertex(quads, entry, a, radius);
                vertex(quads, entry, b, radius);
                vertex(quads, entry, c, radius);
                vertex(quads, entry, d, radius);
            }
        }
        stars(quads, entry, radius * 0.97f, time);
        nebula(context, entry, radius * 0.95f);
    }

    private static void vertex(VertexConsumer v, MatrixStack.Entry e, int n, float r) {
        v.vertex(e, dirX[n] * r, dirY[n] * r, dirZ[n] * r).color(colors[n]);
    }

    private static void stars(VertexConsumer v, MatrixStack.Entry e, float r, float time) {
        int count = Math.min(MAX_STARS, Modules.starDensity.i());
        float twinkle = Modules.starTwinkle.f();
        float size = r * 0.0011f;
        for (int i = 0; i < count; i++) {
            float x = stars[i * 4], y = stars[i * 4 + 1], z = stars[i * 4 + 2], phase = stars[i * 4 + 3];
            float alpha = 1 - twinkle * (0.5f + 0.5f * (float) Math.sin(time * 3 + phase * 7));
            int color = ColorMath.withAlpha(0xFFFFFF, alpha);
            // two tangent vectors give a small square facing the camera
            float len = (float) Math.sqrt(x * x + z * z);
            float ux = len < 1e-4f ? size : z / len * size, uz = len < 1e-4f ? 0 : -x / len * size;
            float vx = y * uz, vy = z * ux - x * uz, vz = -y * ux;
            float cx = x * r, cy = y * r, cz = z * r;
            v.vertex(e, cx - ux - vx, cy - vy, cz - uz - vz).color(color);
            v.vertex(e, cx + ux - vx, cy - vy, cz + uz - vz).color(color);
            v.vertex(e, cx + ux + vx, cy + vy, cz + uz + vz).color(color);
            v.vertex(e, cx - ux + vx, cy + vy, cz - uz + vz).color(color);
        }
    }

    /** The optional user image, wrapped once around the dome. */
    private static void nebula(WorldRenderContext context, MatrixStack.Entry e, float r) {
        String file = Modules.nebulaFile.text;
        float opacity = Modules.nebulaOpacity.f();
        if (file.isEmpty() || opacity <= 0) return;
        OverlayManager.Loaded image = OverlayManager.get(file);
        if (!image.ready()) return;
        VertexConsumer v = context.consumers().getBuffer(RenderLayers.entityTranslucentEmissive(image.frame(false, System.currentTimeMillis())));
        int color = ColorMath.withAlpha(0xFFFFFF, opacity);
        int step = 2;
        for (int j = 0; j < STACKS; j += step) {
            for (int i = 0; i < SLICES; i += step) {
                image(v, e, i, j, r, color);
                image(v, e, i + step, j, r, color);
                image(v, e, i + step, j + step, r, color);
                image(v, e, i, j + step, r, color);
            }
        }
    }

    private static void image(VertexConsumer v, MatrixStack.Entry e, int i, int j, float r, int color) {
        int n = j * (SLICES + 1) + i;
        v.vertex(e, dirX[n] * r, dirY[n] * r, dirZ[n] * r).color(color).texture(i / (float) SLICES, 1 - j / (float) STACKS)
                .overlay(OverlayTexture.DEFAULT_UV).light(0xF000F0).normal(e, 0, 1, 0);
    }
}
