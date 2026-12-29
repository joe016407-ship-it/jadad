package dev.nebula.visuals.larp;

import dev.nebula.visuals.NebulaClient;
import dev.nebula.visuals.config.Modules;
import dev.nebula.visuals.render.ColorMath;
import java.util.Random;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.RenderLayers;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.Vec3d;

/** The car, the money rain, jump rings and hit sparks. All client-side decoration. */
public final class LarpRenderer {
    private LarpRenderer() {}

    private static final Quads solid = new Quads();
    private static final Random random = new Random();
    private static final int BILLS = 140, RINGS = 8, SPARKS = 160, RING_LIFE = 14, SPARK_LIFE = 12;
    private static final float[][] bills = new float[BILLS][4]; // x, y, z, phase (x and z around the player)
    private static final double[][] rings = new double[RINGS][3], sparks = new double[SPARKS][6];
    private static final int[] ringAge = new int[RINGS], sparkAge = new int[SPARKS];
    private static boolean billsReady, grounded = true, attacking;
    private static int nextRing, nextSpark, ticks;

    static {
        java.util.Arrays.fill(ringAge, RING_LIFE);
        java.util.Arrays.fill(sparkAge, SPARK_LIFE);
    }

    public static void tick(MinecraftClient mc) {
        LarpState.tick(mc);
        if (mc.player == null || mc.isPaused()) return;
        ticks++;
        if (!billsReady) {
            for (float[] b : bills) respawn(b, random.nextFloat() * 6);
            billsReady = true;
        }
        for (float[] b : bills) {
            b[1] -= 0.09f;
            if (b[1] < 0) respawn(b, 5 + random.nextFloat() * 2);
        }
        for (int i = 0; i < RINGS; i++) ringAge[i] = Math.min(RING_LIFE, ringAge[i] + 1);
        for (int i = 0; i < SPARKS; i++) {
            if (sparkAge[i] >= SPARK_LIFE) continue;
            sparkAge[i]++;
            double[] s = sparks[i];
            s[0] += s[3];
            s[1] += s[4];
            s[2] += s[5];
            s[4] -= 0.02;
        }
        boolean onGround = mc.player.isOnGround();
        if (NebulaClient.active(Modules.jumpRings) && grounded && !onGround && mc.player.getVelocity().y > 0.1) {
            rings[nextRing] = new double[]{mc.player.getX(), mc.player.getY() + 0.05, mc.player.getZ()};
            ringAge[nextRing] = 0;
            nextRing = (nextRing + 1) % RINGS;
        }
        grounded = onGround;
        boolean attack = mc.options.attackKey.isPressed() && mc.currentScreen == null;
        Entity target = mc.targetedEntity;
        if (NebulaClient.active(Modules.hitSparks) && attack && !attacking && target != null) {
            burst(target.getX(), target.getY() + target.getHeight() / 2, target.getZ());
        }
        attacking = attack;
    }

    /** Also used by the screenshot test, which has nothing to hit. */
    public static void burst(double x, double y, double z) {
        for (int i = 0; i < 40; i++) {
            double yaw = random.nextDouble() * Math.PI * 2, pitch = (random.nextDouble() - 0.3) * Math.PI / 2;
            double v = 0.12 + random.nextDouble() * 0.18;
            sparks[nextSpark] = new double[]{x, y, z, Math.cos(yaw) * Math.cos(pitch) * v, Math.sin(pitch) * v + 0.05,
                    Math.sin(yaw) * Math.cos(pitch) * v};
            sparkAge[nextSpark] = 0;
            nextSpark = (nextSpark + 1) % SPARKS;
        }
    }

    private static void respawn(float[] b, float height) {
        b[0] = (random.nextFloat() - 0.5f) * 9;
        b[1] = height;
        b[2] = (random.nextFloat() - 0.5f) * 9;
        b[3] = random.nextFloat() * 6.28f;
    }

    public static void render(WorldRenderContext context) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (NebulaClient.panic || mc.player == null) return;
        float delta = mc.getRenderTickCounter().getTickProgress(true);
        Vec3d camera = context.worldState().cameraRenderState.pos;
        Vec3d feet = mc.player.getLerpedPos(delta);
        float px = (float) (feet.x - camera.x), py = (float) (feet.y - camera.y), pz = (float) (feet.z - camera.z);
        MatrixStack.Entry e = context.matrices().peek();

        solid.clear();
        boolean car = LarpState.riding();
        float yaw = (float) Math.toRadians(LarpState.yaw(delta));
        float sin = (float) Math.sin(yaw), cos = (float) Math.cos(yaw);
        // the bouncer stands on the hood, so the car sits behind the real position
        float back = LarpState.bouncing() ? CarModel.HOOD_Z : 0;
        float cx = px + sin * back, cz = pz - cos * back;
        // suspension sinks as the bouncer lands
        float dip = LarpState.bouncing() ? (float) Math.pow(1 - LarpState.hop(), 3) * 0.14f : 0;
        float cy = py - dip;
        if (car) {
            CarModel.build((p, color) -> solid.add(place(p, cx, cy, cz, sin, cos), color),
                    Modules.carPaint.argb() | 0xFF000000, Modules.carUpper.argb() | 0xFF000000, LarpState.spin(delta));
        }
        if (NebulaClient.active(Modules.money)) money(px, py, pz, delta);
        solid.draw(e, context.consumers().getBuffer(RenderLayers.debugQuads()));

        VertexConsumer glow = context.consumers().getBuffer(RenderLayers.lightning());
        if (car) carGlow(e, glow, cx, py + 0.03f, cz, sin, cos);
        for (int i = 0; i < RINGS; i++) {
            if (ringAge[i] >= RING_LIFE) continue;
            ring(e, glow, (float) (rings[i][0] - camera.x), (float) (rings[i][1] - camera.y), (float) (rings[i][2] - camera.z),
                    (ringAge[i] + delta) / RING_LIFE);
        }
        for (int i = 0; i < SPARKS; i++) {
            if (sparkAge[i] >= SPARK_LIFE) continue;
            double[] s = sparks[i];
            float x = (float) (s[0] + s[3] * delta - camera.x), y = (float) (s[1] + s[4] * delta - camera.y);
            float z = (float) (s[2] + s[5] * delta - camera.z), tx = (float) s[3] * 2, ty = (float) s[4] * 2, tz = (float) s[5] * 2;
            int c = ColorMath.fade(Modules.sparkColor.argb(), 1 - sparkAge[i] / (float) SPARK_LIFE);
            Quads.glow(e, glow, new float[]{x, y - 0.03f, z, x, y + 0.03f, z, x - tx, y - ty, z - tz, x - tx, y - ty, z - tz},
                    0xFFFFFFFF, c, c & 0xFFFFFF, c & 0xFFFFFF);
        }
    }

    /** Rotates car-local points to the car's heading and moves them next to the camera. */
    private static float[] place(float[] p, float cx, float cy, float cz, float sin, float cos) {
        for (int i = 0; i < 12; i += 3) {
            float x = p[i], z = p[i + 2];
            p[i] = cx + x * cos - z * sin;
            p[i + 1] += cy;
            p[i + 2] = cz + x * sin + z * cos;
        }
        return p;
    }

    private static void carGlow(MatrixStack.Entry e, VertexConsumer v, float cx, float cy, float cz, float sin, float cos) {
        float time = System.currentTimeMillis() % 100_000L / 1000f;
        int color = Modules.carRainbow.on() ? ColorMath.hsv(time * 0.15f % 1, 0.85f, 1, 255) : Modules.carGlow.argb() | 0xFF000000;
        int clear = color & 0xFFFFFF;
        if (Modules.carUnderglow.on()) {
            // a soft pool of light: bright ring at the sills fading to nothing
            int mid = ColorMath.fade(color, 0.75f);
            for (int i = 0; i < 32; i++) {
                double a = i * Math.PI / 16, b = (i + 1) * Math.PI / 16;
                float[] p = {(float) Math.cos(a) * 0.9f, 0, (float) Math.sin(a) * 2.0f, (float) Math.cos(b) * 0.9f, 0, (float) Math.sin(b) * 2.0f,
                        (float) Math.cos(b) * 1.9f, 0, (float) Math.sin(b) * 3.1f, (float) Math.cos(a) * 1.9f, 0, (float) Math.sin(a) * 3.1f};
                Quads.glow(e, v, place(p, cx, cy, cz, sin, cos), mid, mid, clear, clear);
            }
            for (int side = -1; side <= 1; side += 2) {
                float x = side * 0.875f;
                Quads.glow(e, v, place(new float[]{x, 0.26f, -1.9f, x, 0.26f, 1.9f, x, 0.32f, 1.9f, x, 0.32f, -1.9f}, cx, cy, cz, sin, cos),
                        color, color, color, color);
            }
        }
        int beam = 0x50FFF2C0, none = 0x00FFF2C0;
        for (int side = -1; side <= 1; side += 2) {
            float x = side * 0.62f;
            Quads.glow(e, v, place(new float[]{x - 0.14f, 0.56f, 2.03f, x + 0.14f, 0.56f, 2.03f, x + 0.7f, 0.05f, 6f, x - 0.7f, 0.05f, 6f},
                    cx, cy, cz, sin, cos), beam, beam, none, none);
        }
        if (Modules.carFlames.on()) {
            float flicker = 0.5f + 0.25f * (float) Math.sin(time * 31) + 0.15f * (float) Math.sin(time * 53);
            float length = (float) Math.min(1.6, 0.25 + LarpState.speed() * 0.2) * (0.6f + flicker);
            for (int side = -1; side <= 1; side += 2) {
                float x = side * 0.45f;
                Quads.glow(e, v, place(new float[]{x, 0.22f, -2.04f, x, 0.42f, -2.04f, x, 0.33f, -2.04f - length, x, 0.31f, -2.04f - length},
                        cx, cy, cz, sin, cos), 0xFFFFD27A, 0xFFFFD27A, clear, clear);
                Quads.glow(e, v, place(new float[]{x - 0.09f, 0.32f, -2.04f, x + 0.09f, 0.32f, -2.04f, x, 0.32f, -2.04f - length, x, 0.32f, -2.04f - length},
                        cx, cy, cz, sin, cos), color, color, clear, clear);
            }
        }
    }

    private static void money(float px, float py, float pz, float delta) {
        int count = Math.min(BILLS, Modules.moneyAmount.i()), green = Modules.moneyColor.argb() | 0xFF000000;
        int light = ColorMath.mix(green, 0xFFFFFFFF, 0.55f);
        float time = (ticks + delta) * 0.12f;
        for (int i = 0; i < count; i++) {
            float[] b = bills[i];
            float a = time + b[3], x = px + b[0] + (float) Math.sin(a) * 0.25f, y = py + b[1] - 0.09f * delta, z = pz + b[2];
            // a flat note that tumbles: long axis u, short axis v
            float ux = (float) Math.cos(a * 0.7f) * 0.17f, uz = (float) Math.sin(a * 0.7f) * 0.17f;
            float vy = (float) Math.cos(a * 1.3f) * 0.085f, vx = -uz * 0.5f * (float) Math.sin(a * 1.3f), vz = ux * 0.5f * (float) Math.sin(a * 1.3f);
            solid.add(new float[]{x - ux - vx, y - vy, z - uz - vz, x + ux - vx, y - vy, z + uz - vz,
                    x + ux + vx, y + vy, z + uz + vz, x - ux + vx, y + vy, z - uz + vz}, green);
            solid.add(new float[]{x - ux * 0.3f, y, z - uz * 0.3f, x - vx * 0.7f, y - vy * 0.7f, z - vz * 0.7f,
                    x + ux * 0.3f, y, z + uz * 0.3f, x + vx * 0.7f, y + vy * 0.7f, z + vz * 0.7f}, light);
        }
    }

    private static void ring(MatrixStack.Entry e, VertexConsumer v, float x, float y, float z, float t) {
        int color = ColorMath.fade(Modules.ringColor.argb(), 1 - t), white = ColorMath.fade(0xFFFFFFFF, 1 - t);
        float radius = 0.4f + 1.6f * (1 - (1 - t) * (1 - t));
        // an eight-pointed star inside a circle
        for (int i = 0; i < 32; i++) {
            double a = i * Math.PI / 16, b = (i + 1) * Math.PI / 16;
            float ra = radius * (i % 4 == 0 ? 1.0f : i % 4 == 2 ? 0.62f : 0.81f), rb = radius * ((i + 1) % 4 == 0 ? 1.0f : (i + 1) % 4 == 2 ? 0.62f : 0.81f);
            line(e, v, x, y, z, a, ra, b, rb, color);
            line(e, v, x, y, z, a, radius * 1.1f, b, radius * 1.1f, white);
        }
    }

    private static void line(MatrixStack.Entry e, VertexConsumer v, float x, float y, float z, double a, float ra, double b, float rb, int color) {
        float ca = (float) Math.cos(a), sa = (float) Math.sin(a), cb = (float) Math.cos(b), sb = (float) Math.sin(b);
        Quads.glow(e, v, new float[]{x + ca * ra, y, z + sa * ra, x + cb * rb, y, z + sb * rb,
                x + cb * (rb + 0.07f), y, z + sb * (rb + 0.07f), x + ca * (ra + 0.07f), y, z + sa * (ra + 0.07f)}, color, color, color, color);
    }
}
