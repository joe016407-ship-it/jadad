package dev.nebula.visuals.cosmetics;

import dev.nebula.visuals.NebulaClient;
import dev.nebula.visuals.config.Modules;
import dev.nebula.visuals.render.ColorMath;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.RenderLayers;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.render.entity.feature.FeatureRenderer;
import net.minecraft.client.render.entity.feature.FeatureRendererContext;
import net.minecraft.client.render.entity.model.PlayerEntityModel;
import net.minecraft.client.render.entity.state.PlayerEntityRenderState;
import net.minecraft.client.util.math.MatrixStack;

/** Wings and headwear of our own design, on the local player only. */
public final class WingsFeature extends FeatureRenderer<PlayerEntityRenderState, PlayerEntityModel> {
    // outline as (out, down) pairs in blocks, fanned from the shoulder
    private static final float[] SHAPE = {0.25f, -0.35f, 0.95f, -0.55f, 0.75f, -0.15f, 0.9f, 0.2f, 0.55f, 0.12f, 0.55f, 0.55f, 0.25f, 0.3f, 0.05f, 0.45f};

    public WingsFeature(FeatureRendererContext<PlayerEntityRenderState, PlayerEntityModel> context) { super(context); }

    @Override
    public void render(MatrixStack matrices, OrderedRenderCommandQueue queue, int light, PlayerEntityRenderState state,
                       float limbAngle, float limbDistance) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (state.invisible || mc.player == null || state.id != mc.player.getId() || NebulaClient.panic) return;
        if (Modules.hats.enabled) hats(matrices, queue);
        if (Modules.drip.enabled) drip(matrices, queue);
        if (!Modules.wings.enabled) return;
        float flap = (float) Math.sin(System.currentTimeMillis() % 100_000L / 300.0) * 0.25f + 0.5f;
        float scale = Modules.wingScale.f();
        int color = Modules.wingColor.argb();
        matrices.push();
        matrices.translate(0f, 0.25f, 0.16f);
        queue.submitCustom(matrices, RenderLayers.debugQuads(), (entry, vertices) -> {
            side(entry, vertices, 1, flap, scale, color);
            side(entry, vertices, -1, flap, scale, color);
        });
        matrices.pop();
    }

    private void hats(MatrixStack matrices, OrderedRenderCommandQueue queue) {
        float t = System.currentTimeMillis() % 100_000L / 1000f;
        matrices.push();
        getContextModel().head.applyTransform(matrices); // follow head rotation; -y is up, head top is -0.5
        queue.submitCustom(matrices, RenderLayers.debugQuads(), (entry, v) -> {
            if (Modules.cone.on()) cone(entry, v, Modules.coneColor.argb());
            if (Modules.halo.on()) ring(entry, v, 0.3f, 0.23f, -0.74f, Modules.haloColor.argb());
            if (Modules.flameHorns.on()) {
                horn(entry, v, 1);
                horn(entry, v, -1);
            }
        });
        if (Modules.flameHorns.on()) {
            queue.submitCustom(matrices, RenderLayers.lightning(), (entry, v) -> flame(entry, v, t, Modules.flameColor.argb()));
        }
        matrices.pop();
    }

    private void drip(MatrixStack matrices, OrderedRenderCommandQueue queue) {
        matrices.push();
        getContextModel().head.applyTransform(matrices); // front of the face is -z
        queue.submitCustom(matrices, RenderLayers.debugQuads(), (entry, v) -> {
            if (Modules.shades.on()) {
                int black = 0xF0101014, shine = 0xFF8FD8FF;
                for (int s = -1; s <= 1; s += 2) {
                    quad(entry, v, black, s * 0.03f, -0.30f, -0.265f, s * 0.21f, -0.30f, -0.265f, s * 0.19f, -0.21f, -0.265f, s * 0.05f, -0.21f, -0.265f);
                    quad(entry, v, shine, s * 0.13f, -0.29f, -0.267f, s * 0.17f, -0.29f, -0.267f, s * 0.12f, -0.23f, -0.267f, s * 0.09f, -0.23f, -0.267f);
                    quad(entry, v, black, s * 0.21f, -0.30f, -0.265f, s * 0.262f, -0.30f, -0.265f, s * 0.262f, -0.27f, -0.265f, s * 0.21f, -0.27f, -0.265f);
                }
                quad(entry, v, black, -0.04f, -0.29f, -0.265f, 0.04f, -0.29f, -0.265f, 0.04f, -0.265f, -0.265f, -0.04f, -0.265f, -0.265f);
            }
            if (Modules.crown.on() && !Modules.cone.on()) crown(entry, v);
        });
        matrices.pop();
        if (!Modules.chain.on()) return;
        matrices.push();
        getContextModel().body.applyTransform(matrices);
        queue.submitCustom(matrices, RenderLayers.debugQuads(), (entry, v) -> {
            for (int i = 0; i <= 12; i++) {
                float k = i / 12f, x = -0.2f + 0.4f * k, y = 0.02f + 0.3f * (1 - Math.abs(k * 2 - 1));
                int gold = i % 2 == 0 ? 0xFFFFD24A : 0xFFC99417;
                quad(entry, v, gold, x - 0.022f, y, -0.14f, x, y - 0.022f, -0.14f, x + 0.022f, y, -0.14f, x, y + 0.022f, -0.14f);
            }
            quad(entry, v, 0xFFFFD24A, -0.07f, 0.39f, -0.142f, 0, 0.31f, -0.142f, 0.07f, 0.39f, -0.142f, 0, 0.48f, -0.142f);
            quad(entry, v, 0xFFEFFFFF, -0.025f, 0.39f, -0.145f, 0, 0.36f, -0.145f, 0.025f, 0.39f, -0.145f, 0, 0.43f, -0.145f);
        });
        matrices.pop();
    }

    private static void crown(MatrixStack.Entry e, VertexConsumer v) {
        float r = 0.27f;
        for (int side = 0; side < 4; side++) {
            float c = side < 2 ? (side == 0 ? -r : r) : 0;
            for (int i = 0; i < 3; i++) {
                float a = -r + i * (2 * r / 3), b = a + 2 * r / 3, m = (a + b) / 2;
                if (side < 2) {
                    quad(e, v, 0xFFFFC83D, a, -0.53f, c, b, -0.53f, c, b, -0.62f, c, a, -0.62f, c);
                    quad(e, v, 0xFFFFDD77, a, -0.62f, c, m, -0.74f, c, b, -0.62f, c, m, -0.62f, c);
                } else {
                    float x = side == 2 ? -r : r;
                    quad(e, v, 0xFFE0A820, x, -0.53f, a, x, -0.53f, b, x, -0.62f, b, x, -0.62f, a);
                    quad(e, v, 0xFFFFD050, x, -0.62f, a, x, -0.74f, m, x, -0.62f, b, x, -0.62f, m);
                }
            }
        }
        quad(e, v, 0xFFE5304D, -0.04f, -0.575f, -r - 0.003f, 0, -0.61f, -r - 0.003f, 0.04f, -0.575f, -r - 0.003f, 0, -0.54f, -r - 0.003f);
    }

    private static void quad(MatrixStack.Entry e, VertexConsumer v, int color, float... p) {
        for (int i = 0; i < 12; i += 3) v.vertex(e, p[i], p[i + 1], p[i + 2]).color(color);
    }

    private static void cone(MatrixStack.Entry e, VertexConsumer v, int color) {
        for (int i = 0; i < 16; i++) {
            float a = i * 0.3927f, b = a + 0.3927f;
            int shade = ColorMath.mix(color, 0xFF000000, 0.25f * (i % 2));
            quad(e, v, shade, (float) Math.cos(a) * 0.36f, -0.5f, (float) Math.sin(a) * 0.36f,
                    (float) Math.cos(b) * 0.36f, -0.5f, (float) Math.sin(b) * 0.36f, 0, -0.95f, 0, 0, -0.95f, 0);
        }
    }

    private static void ring(MatrixStack.Entry e, VertexConsumer v, float outer, float inner, float y, int color) {
        for (int i = 0; i < 24; i++) {
            float a = i * 0.2618f, b = a + 0.2618f;
            float ca = (float) Math.cos(a), sa = (float) Math.sin(a), cb = (float) Math.cos(b), sb = (float) Math.sin(b);
            quad(e, v, color, ca * outer, y, sa * outer, cb * outer, y, sb * outer, cb * inner, y, sb * inner, ca * inner, y, sa * inner);
        }
    }

    private static void horn(MatrixStack.Entry e, VertexConsumer v, int s) {
        int dark = 0xFF1C1C22;
        quad(e, v, dark, 0.22f * s, -0.44f, 0, 0.38f * s, -0.56f, 0, 0.36f * s, -0.68f, 0, 0.22f * s, -0.54f, 0);
        quad(e, v, dark, 0.38f * s, -0.56f, 0, 0.36f * s, -0.68f, 0, 0.22f * s, -0.86f, 0, 0.22f * s, -0.86f, 0);
    }

    /** A flickering plume of shrinking diamonds between the horns, additive so it glows. */
    private static void flame(MatrixStack.Entry e, VertexConsumer v, float t, int color) {
        for (int i = 0; i < 14; i++) {
            float k = (i / 14f + t * 0.9f) % 1f;
            float size = 0.16f * (1 - k) + 0.02f;
            float x = (float) Math.sin(t * 5 + i * 2.4f) * 0.07f * k, y = -0.62f - k * 0.85f;
            int c = ColorMath.fade(ColorMath.mix(0xFFFFFFFF, color, Math.min(1, k * 3)), 1 - k);
            quad(e, v, c, x - size, y, 0, x, y - size * 1.5f, 0, x + size, y, 0, x, y + size, 0);
            quad(e, v, c, x, y, -size, x, y - size * 1.5f, 0, x, y, size, x, y + size, 0);
        }
    }

    private static void side(MatrixStack.Entry e, VertexConsumer v, int sign, float flap, float scale, int color) {
        float out = (float) Math.cos(flap) * sign * scale, back = (float) Math.sin(flap) * scale;
        int tip = ColorMath.fade(color, 0.45f);
        for (int i = 0; i + 3 < SHAPE.length; i += 2) {
            point(v, e, 0, 0, out, back, scale, color);
            point(v, e, SHAPE[i], SHAPE[i + 1], out, back, scale, tip);
            point(v, e, SHAPE[i + 2], SHAPE[i + 3], out, back, scale, tip);
            point(v, e, 0, 0, out, back, scale, color);
            // bright rim along the outer edge
            int rim = ColorMath.mix(color, 0xFFFFFFFF, 0.6f) | 0xFF000000;
            point(v, e, SHAPE[i], SHAPE[i + 1], out, back, scale, rim);
            point(v, e, SHAPE[i + 2], SHAPE[i + 3], out, back, scale, rim);
            point(v, e, SHAPE[i + 2] * 0.94f, SHAPE[i + 3] * 0.94f, out, back, scale, rim);
            point(v, e, SHAPE[i] * 0.94f, SHAPE[i + 1] * 0.94f, out, back, scale, rim);
        }
    }

    private static void point(VertexConsumer v, MatrixStack.Entry e, float u, float down, float out, float back, float scale, int color) {
        v.vertex(e, 0.06f * Math.signum(out) + u * out, down * scale, u * back).color(color);
    }
}
