package dev.nebula.visuals.larp;

import java.util.Arrays;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.util.math.MatrixStack;

/** Collects camera-relative quads and draws them far to near, so solid shapes overlap correctly. */
final class Quads {
    private float[] points = new float[12 * 512];
    private int[] colors = new int[512];
    private long[] order = new long[512];
    private int size;

    void clear() { size = 0; }

    void add(float[] p, int color) {
        if (size == colors.length) {
            points = Arrays.copyOf(points, points.length * 2);
            colors = Arrays.copyOf(colors, size * 2);
            order = Arrays.copyOf(order, size * 2);
        }
        System.arraycopy(p, 0, points, size * 12, 12);
        colors[size] = color;
        float x = (p[0] + p[3] + p[6] + p[9]) / 4, y = (p[1] + p[4] + p[7] + p[10]) / 4, z = (p[2] + p[5] + p[8] + p[11]) / 4;
        order[size] = ((long) Float.floatToIntBits(x * x + y * y + z * z) << 32) | size;
        size++;
    }

    void draw(MatrixStack.Entry e, VertexConsumer v) {
        Arrays.sort(order, 0, size);
        for (int i = size - 1; i >= 0; i--) {
            int q = (int) order[i], at = q * 12, color = colors[q];
            for (int k = 0; k < 12; k += 3) v.vertex(e, points[at + k], points[at + k + 1], points[at + k + 2]).color(color);
        }
    }

    /** Additive quads are one-sided, so they are written with both windings. */
    static void glow(MatrixStack.Entry e, VertexConsumer v, float[] p, int c0, int c1, int c2, int c3) {
        int[] c = {c0, c1, c2, c3};
        for (int i = 0; i < 4; i++) v.vertex(e, p[i * 3], p[i * 3 + 1], p[i * 3 + 2]).color(c[i]);
        for (int i = 3; i >= 0; i--) v.vertex(e, p[i * 3], p[i * 3 + 1], p[i * 3 + 2]).color(c[i]);
    }
}
