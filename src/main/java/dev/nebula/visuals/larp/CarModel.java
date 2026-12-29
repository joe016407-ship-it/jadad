package dev.nebula.visuals.larp;

import dev.nebula.visuals.render.ColorMath;

/**
 * An original long two-tone saloon with an open top, built from flat faces. No Minecraft types.
 * Local axes: x to the side, y up, z forward; one unit is one block. No real brand's badge or grille.
 */
public final class CarModel {
    private CarModel() {}

    public interface Sink {
        /** Four corners as x,y,z triples; argb is already shaded. */
        void quad(float[] p, int argb);
    }

    public static final float HOOD_TOP = 0.86f, HOOD_Z = 1.25f;
    private static final int CHROME = 0xFFD9DEE8, TYRE = 0xFF121214, LEATHER = 0xFFD8C7A8, DARK = 0xFF1A1A20;

    public static void build(Sink s, int paint, int upper, float wheelSpin) {
        // chassis and sills
        box(s, -0.80f, 0.22f, -1.95f, 0.80f, 0.34f, 1.95f, DARK);
        box(s, -0.86f, 0.30f, -0.95f, -0.72f, 0.58f, 0.75f, paint);
        box(s, 0.72f, 0.30f, -0.95f, 0.86f, 0.58f, 0.75f, paint);
        // doors, upper half in the second tone
        box(s, -0.86f, 0.58f, -0.95f, -0.72f, 0.82f, 0.62f, upper);
        box(s, 0.72f, 0.58f, -0.95f, 0.86f, 0.82f, 0.62f, upper);
        // long hood and boot
        box(s, -0.86f, 0.30f, 0.75f, 0.86f, 0.64f, 1.98f, paint);
        box(s, -0.80f, 0.64f, 0.62f, 0.80f, HOOD_TOP, 1.90f, upper);
        box(s, -0.86f, 0.30f, -1.98f, 0.86f, 0.66f, -0.95f, paint);
        box(s, -0.80f, 0.66f, -1.90f, 0.80f, 0.90f, -0.95f, upper);
        // chrome: waist line, bumpers, grille bars, hood spine
        box(s, -0.87f, 0.57f, -1.96f, -0.855f, 0.60f, 1.96f, CHROME);
        box(s, 0.855f, 0.57f, -1.96f, 0.87f, 0.60f, 1.96f, CHROME);
        box(s, -0.84f, 0.28f, 1.96f, 0.84f, 0.36f, 2.06f, CHROME);
        box(s, -0.84f, 0.28f, -2.06f, 0.84f, 0.36f, -1.96f, CHROME);
        for (int i = 0; i < 4; i++) box(s, -0.34f, 0.40f + i * 0.09f, 1.98f, 0.34f, 0.45f + i * 0.09f, 2.01f, CHROME);
        box(s, -0.02f, HOOD_TOP, 0.66f, 0.02f, HOOD_TOP + 0.015f, 1.88f, CHROME);
        // lamps
        for (int side = -1; side <= 1; side += 2) {
            box(s, side * 0.62f - 0.16f, 0.50f, 1.985f, side * 0.62f + 0.16f, 0.62f, 2.02f, 0xFFFFF6D8);
            box(s, side * 0.64f - 0.14f, 0.52f, -2.02f, side * 0.64f + 0.14f, 0.60f, -1.985f, 0xFFFF2A3C);
            box(s, side * 0.93f - 0.07f, 0.80f, 0.45f, side * 0.93f + 0.07f, 0.90f, 0.56f, paint);
        }
        // cabin: floor, seats, dash, wheel, windscreen
        box(s, -0.72f, 0.34f, -0.95f, 0.72f, 0.38f, 0.75f, DARK);
        for (int side = -1; side <= 1; side += 2) {
            box(s, side * 0.36f - 0.28f, 0.38f, -0.45f, side * 0.36f + 0.28f, 0.50f, 0.10f, LEATHER);
            box(s, side * 0.36f - 0.28f, 0.50f, -0.62f, side * 0.36f + 0.28f, 1.02f, -0.45f, LEATHER);
        }
        box(s, -0.72f, 0.60f, -0.95f, 0.72f, 0.86f, -0.66f, LEATHER);
        box(s, -0.72f, 0.60f, 0.56f, 0.72f, 0.80f, 0.75f, DARK);
        box(s, 0.20f, 0.72f, 0.40f, 0.52f, 0.76f, 0.56f, TYRE);
        box(s, -0.78f, HOOD_TOP - 0.06f, 0.62f, -0.73f, 1.30f, 0.67f, CHROME);
        box(s, 0.73f, HOOD_TOP - 0.06f, 0.62f, 0.78f, 1.30f, 0.67f, CHROME);
        box(s, -0.78f, 1.30f, 0.62f, 0.78f, 1.34f, 0.67f, CHROME);
        s.quad(new float[]{-0.73f, 0.86f, 0.645f, 0.73f, 0.86f, 0.645f, 0.73f, 1.30f, 0.645f, -0.73f, 1.30f, 0.645f}, 0x3090C8FF);
        for (int side = -1; side <= 1; side += 2) {
            wheel(s, side, 1.30f, wheelSpin);
            wheel(s, side, -1.30f, wheelSpin);
        }
    }

    private static void wheel(Sink s, int side, float cz, float spin) {
        float r = 0.36f, cy = 0.36f, inner = side * 0.72f, outer = side * 0.95f, face = side * 0.956f;
        int n = 12;
        for (int i = 0; i < n; i++) {
            double a = i * Math.PI * 2 / n, b = (i + 1) * Math.PI * 2 / n;
            float ya = cy + (float) Math.sin(a) * r, za = cz + (float) Math.cos(a) * r;
            float yb = cy + (float) Math.sin(b) * r, zb = cz + (float) Math.cos(b) * r;
            s.quad(new float[]{inner, ya, za, outer, ya, za, outer, yb, zb, inner, yb, zb}, ColorMath.mix(TYRE, 0xFF404048, i % 2 * 0.4f));
            s.quad(new float[]{outer, cy, cz, outer, ya, za, outer, yb, zb, outer, cy, cz}, TYRE);
        }
        for (int i = 0; i < 6; i++) { // spokes turn with the distance driven
            double a = spin + i * Math.PI / 3, w = 0.16;
            s.quad(new float[]{face, cy, cz,
                    face, cy + (float) Math.sin(a - w) * 0.24f, cz + (float) Math.cos(a - w) * 0.24f,
                    face, cy + (float) Math.sin(a + w) * 0.24f, cz + (float) Math.cos(a + w) * 0.24f,
                    face, cy, cz}, CHROME);
        }
    }

    /** Six faces, lighter on top and darker underneath, so it reads as solid without world lighting. */
    static void box(Sink s, float x0, float y0, float z0, float x1, float y1, float z1, int color) {
        s.quad(new float[]{x0, y1, z0, x1, y1, z0, x1, y1, z1, x0, y1, z1}, ColorMath.mix(color, 0xFFFFFFFF, 0.12f));
        s.quad(new float[]{x0, y0, z0, x1, y0, z0, x1, y0, z1, x0, y0, z1}, shade(color, 0.55f));
        s.quad(new float[]{x0, y0, z0, x0, y1, z0, x0, y1, z1, x0, y0, z1}, shade(color, 0.20f));
        s.quad(new float[]{x1, y0, z0, x1, y1, z0, x1, y1, z1, x1, y0, z1}, shade(color, 0.20f));
        s.quad(new float[]{x0, y0, z0, x1, y0, z0, x1, y1, z0, x0, y1, z0}, shade(color, 0.35f));
        s.quad(new float[]{x0, y0, z1, x1, y0, z1, x1, y1, z1, x0, y1, z1}, shade(color, 0.35f));
    }

    private static int shade(int color, float amount) {
        return ColorMath.mix(color, color & 0xFF000000, amount);
    }
}
