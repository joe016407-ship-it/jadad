package dev.nebula.visuals.larp;

/**
 * An original long two-tone saloon with an open top. The body is a smooth surface lofted through cross
 * sections, lit per vertex with gloss and a mirrored sky. No Minecraft types, so it can be previewed
 * without the game. Local axes: x to the side, y up, z forward; one unit is one block.
 */
public final class CarModel {
    private CarModel() {}

    public interface Sink {
        /** Four corners as x,y,z triples and one finished ARGB colour per corner. */
        void quad(float[] p, int[] argb);
    }

    public static final float HOOD_TOP = 0.88f, HOOD_Z = 1.3f;

    /** eye is in car-local coordinates; glow is the neon colour mirrored on the lower body, 0 for none. */
    public record Look(int paint, int upper, int glow, float eyeX, float eyeY, float eyeZ) {}

    private static final float MATTE = 0, SATIN = 0.35f, GLOSS = 1, METAL = 2;
    private static final int CHROME = 0xFFC9D2E0, TYRE = 0xFF141416, LEATHER = 0xFFCDB48C, TRIM = 0xFF17161C;
    private static final float AXLE = 1.33f, WHEEL = 0.38f, ARCH = 0.45f;

    public static void build(Sink s, Look look, float wheelSpin) {
        body(s, look);
        // dark wheel wells, so nothing shows through the arches
        for (float axle : new float[]{AXLE, -AXLE}) box(s, look, -0.66f, 0.24f, axle - 0.44f, 0.66f, 0.76f, axle + 0.44f, TRIM, MATTE);
        details(s, look);
        for (int side = -1; side <= 1; side += 2) {
            wheel(s, look, side, AXLE, wheelSpin);
            wheel(s, look, side, -AXLE, wheelSpin);
        }
    }

    // ---- body ----

    private static final float CABIN_FRONT = 0.62f, CABIN_BACK = -0.98f;
    private static final float[] DECK_Z = {-2.16f, -2.12f, -2.02f, -1.8f, -1.4f, -0.98f, CABIN_FRONT, 0.9f, 1.3f, 1.75f, 2.02f, 2.13f, 2.17f};
    private static final float[] DECK_Y = {0.60f, 0.76f, 0.87f, 0.91f, 0.93f, 0.92f, 0.90f, 0.89f, 0.85f, 0.80f, 0.74f, 0.66f, 0.54f};

    private static float deck(float z) {
        for (int i = 1; i < DECK_Z.length; i++) {
            if (z <= DECK_Z[i]) {
                float k = (z - DECK_Z[i - 1]) / Math.max(1e-4f, DECK_Z[i] - DECK_Z[i - 1]);
                return DECK_Y[i - 1] + (DECK_Y[i] - DECK_Y[i - 1]) * Math.max(0, k);
            }
        }
        return DECK_Y[DECK_Y.length - 1];
    }

    private static float halfWidth(float z) {
        float k = Math.abs(z) / 2.19f;
        return 0.92f * (1 - 0.32f * (float) Math.pow(k, 7));
    }

    private static float floor(float z) {
        float y = 0.24f + 0.14f * (float) Math.pow(Math.abs(z) / 2.17f, 8);
        for (float axle : new float[]{AXLE, -AXLE}) {
            float d = Math.abs(z - axle);
            if (d < ARCH) y = Math.max(y, WHEEL + (float) Math.sqrt(ARCH * ARCH - d * d) - 0.04f);
        }
        return y;
    }

    /** Right half of one cross section as x,y pairs from the belly to the centre line. */
    private static float[] section(float z, boolean open) {
        float w = halfWidth(z), y0 = floor(z), y1 = deck(z), mid = y0 + (y1 - y0) * 0.5f;
        float high = Math.max(mid + 0.01f, y1 - 0.14f);
        float[] p = {0, y0, w * 0.86f, y0, w * 0.975f, y0 + 0.06f, w, mid, w * 0.99f, high, w * 0.95f, y1 - 0.05f,
                w * 0.86f, y1 - 0.005f, w * 0.45f, y1 + 0.028f, 0, y1 + 0.045f};
        if (open) {
            p[12] = w * 0.87f; p[13] = y1;
            p[14] = w * 0.79f; p[15] = y1 - 0.04f;
            p[16] = w * 0.77f; p[17] = 0.40f;
        }
        return p;
    }

    private static void body(Sink s, Look look) {
        java.util.List<float[]> rows = new java.util.ArrayList<>();
        java.util.List<Float> at = new java.util.ArrayList<>();
        java.util.List<Boolean> open = new java.util.ArrayList<>();
        int steps = 68;
        for (int i = 0; i <= steps; i++) {
            float z = -2.16f + i * 4.33f / steps;
            boolean cabin = z > CABIN_BACK && z < CABIN_FRONT;
            if (!open.isEmpty() && open.get(open.size() - 1) != cabin) {
                // two sections at one place make the bulkhead where the roofless part starts or ends
                float edge = cabin ? CABIN_BACK : CABIN_FRONT;
                for (boolean o : new boolean[]{!cabin, cabin}) {
                    rows.add(section(edge, o));
                    at.add(edge);
                    open.add(o);
                }
            }
            rows.add(section(z, cabin));
            at.add(z);
            open.add(cabin);
        }
        int n = rows.size(), m = 9;
        for (int side = -1; side <= 1; side += 2) {
            float[][][] v = new float[n][m][3], normal = new float[n][m][];
            for (int i = 0; i < n; i++) {
                for (int j = 0; j < m; j++) {
                    v[i][j][0] = side * rows.get(i)[j * 2];
                    v[i][j][1] = rows.get(i)[j * 2 + 1];
                    v[i][j][2] = at.get(i);
                }
            }
            for (int i = 0; i < n; i++) {
                for (int j = 0; j < m; j++) normal[i][j] = smoothNormal(v, at, i, j, side);
            }
            for (int i = 0; i + 1 < n; i++) {
                for (int j = 0; j + 1 < m; j++) {
                    boolean inside = open.get(i) && open.get(i + 1) && j >= 6;
                    boolean beltUp = j >= 3;
                    int color = inside ? (j == 6 ? look.upper : LEATHER) : j == 0 ? TRIM : beltUp ? look.upper : look.paint;
                    float finish = inside ? SATIN : j == 0 ? MATTE : GLOSS;
                    float[] p = new float[12];
                    int[] c = new int[4];
                    int[][] corner = {{i, j}, {i + 1, j}, {i + 1, j + 1}, {i, j + 1}};
                    for (int k = 0; k < 4; k++) {
                        float[] q = v[corner[k][0]][corner[k][1]];
                        System.arraycopy(q, 0, p, k * 3, 3);
                        c[k] = lit(look, color, finish, q, normal[corner[k][0]][corner[k][1]]);
                    }
                    s.quad(p, c);
                }
            }
        }
        // close the nose and the tail
        for (int end : new int[]{0, n - 1}) {
            float[] r = rows.get(end);
            float z = at.get(end);
            float[] face = {0, 0, end == 0 ? -1 : 1};
            for (int j = 0; j + 1 < m; j++) {
                float[] p = {-r[j * 2], r[j * 2 + 1], z, r[j * 2], r[j * 2 + 1], z, r[j * 2 + 2], r[j * 2 + 3], z, -r[j * 2 + 2], r[j * 2 + 3], z};
                flat(s, look, p, j < 3 ? look.paint : look.upper, GLOSS, face);
            }
        }
    }

    private static float[] smoothNormal(float[][][] v, java.util.List<Float> at, int i, int j, int side) {
        int n = v.length, m = v[0].length;
        float[] a = v[Math.max(0, i - 1)][j], b = v[Math.min(n - 1, i + 1)][j];
        float[] c = v[i][Math.max(0, j - 1)], d = v[i][Math.min(m - 1, j + 1)];
        float ux = b[0] - a[0], uy = b[1] - a[1], uz = b[2] - a[2];
        float vx = d[0] - c[0], vy = d[1] - c[1], vz = d[2] - c[2];
        float x = (vy * uz - vz * uy) * side, y = (vz * ux - vx * uz) * side, z = (vx * uy - vy * ux) * side;
        float len = (float) Math.sqrt(x * x + y * y + z * z);
        return len < 1e-6f ? new float[]{0, 1, 0} : new float[]{x / len, y / len, z / len};
    }

    // ---- lighting ----

    /** Key light, soft fill, a mirrored sky that strengthens at grazing angles and a tight highlight. */
    static int lit(Look look, int color, float finish, float[] at, float[] n) {
        float ex = look.eyeX - at[0], ey = look.eyeY - at[1], ez = look.eyeZ - at[2];
        float el = (float) Math.sqrt(ex * ex + ey * ey + ez * ez) + 1e-5f;
        ex /= el; ey /= el; ez /= el;
        float facing = n[0] * ex + n[1] * ey + n[2] * ez;
        float nx = n[0], ny = n[1], nz = n[2];
        if (facing < 0) { nx = -nx; ny = -ny; nz = -nz; facing = -facing; }
        float lx = 0.36f, ly = 0.86f, lz = 0.36f;
        float diffuse = Math.max(0, nx * lx + ny * ly + nz * lz);
        float shade = finish == METAL ? 0.45f + 0.35f * diffuse : 0.42f + 0.62f * diffuse + 0.08f * ny;
        float r = (color >> 16 & 255) * shade, g = (color >> 8 & 255) * shade, b = (color & 255) * shade;
        if (finish > 0) {
            float ry = 2 * facing * ny - ey, rx = 2 * facing * nx - ex, rz = 2 * facing * nz - ez;
            // the mirrored world: pale horizon band, blue above, dim ground below
            float horizon = Math.max(0, 1 - Math.abs(ry - 0.12f) * 3.2f);
            float er = ry > 0 ? 120 - 60 * ry : 34, eg = ry > 0 ? 150 - 50 * ry : 30, eb = ry > 0 ? 205 : 40;
            er += 135 * horizon; eg += 110 * horizon; eb += 60 * horizon;
            float grazing = 1 - facing;
            float mirror = finish == METAL ? 0.75f : finish * (0.10f + 0.55f * grazing * grazing * grazing);
            r += (er - r) * mirror; g += (eg - g) * mirror; b += (eb - b) * mirror;
            float key = Math.max(0, rx * lx + ry * ly + rz * lz);
            float fill = Math.max(0, rx * -0.65f + ry * 0.35f + rz * -0.67f);
            float spec = (float) (Math.pow(key, 28) * 230 + Math.pow(fill, 40) * 150) * Math.min(1, finish);
            r += spec; g += spec; b += spec;
        }
        if (look.glow != 0 && finish > 0 && at[1] < 0.62f) {
            float k = (0.62f - at[1]) / 0.4f * 0.55f * Math.max(0.15f, -ny + 0.5f);
            r += (look.glow >> 16 & 255) * k; g += (look.glow >> 8 & 255) * k; b += (look.glow & 255) * k;
        }
        return 0xFF000000 | clamp(r) << 16 | clamp(g) << 8 | clamp(b);
    }

    private static int clamp(float v) { return v < 0 ? 0 : v > 255 ? 255 : (int) v; }

    private static void flat(Sink s, Look look, float[] p, int color, float finish, float[] n) {
        int[] c = new int[4];
        for (int k = 0; k < 4; k++) c[k] = lit(look, color, finish, new float[]{p[k * 3], p[k * 3 + 1], p[k * 3 + 2]}, n);
        s.quad(p, c);
    }

    private static void glowing(Sink s, float[] p, int color) { s.quad(p, new int[]{color, color, color, color}); }

    // ---- parts ----

    private static void details(Sink s, Look look) {
        for (int side = -1; side <= 1; side += 2) {
            // chrome waist line, window sill and rocker
            for (int i = 0; i < 24; i++) {
                float a = -2.0f + i * 4.0f / 24, b = a + 4.0f / 24;
                strip(s, look, side, a, b, 0.008f, 0.035f);
                if (a > -0.9f && b < 0.95f) box(s, look, side * (halfWidth(a) - 0.02f), 0.27f, a, side * (halfWidth(a) + 0.015f), 0.33f, b, CHROME, METAL);
                if (a >= CABIN_BACK - 0.1f && b <= CABIN_FRONT + 0.1f) {
                    float y = deck(a);
                    box(s, look, side * halfWidth(a) * 0.80f, y - 0.03f, a, side * halfWidth(a) * 0.89f, y + 0.012f, b, CHROME, METAL);
                }
            }
            // mirrors, door handles
            box(s, look, side * 0.90f, 0.90f, 0.50f, side * 1.02f, 0.93f, 0.56f, CHROME, METAL);
            ellipsoid(s, look, side * 1.07f, 0.95f, 0.52f, 0.09f, 0.065f, 0.11f, look.upper, GLOSS);
            box(s, look, side * 0.915f, 0.70f, -0.20f, side * 0.935f, 0.73f, -0.02f, CHROME, METAL);
            // seats: cushion, rounded back, head rest
            ellipsoid(s, look, side * 0.36f, 0.45f, -0.22f, 0.27f, 0.09f, 0.30f, LEATHER, SATIN);
            ellipsoid(s, look, side * 0.36f, 0.72f, -0.60f, 0.27f, 0.33f, 0.11f, LEATHER, SATIN);
            ellipsoid(s, look, side * 0.36f, 1.07f, -0.66f, 0.13f, 0.09f, 0.07f, LEATHER, SATIN);
            // windscreen pillars
            beam(s, look, side * 0.76f, 0.88f, 0.66f, side * 0.66f, 1.36f, 0.36f, 0.028f);
            // lamps: a slim light bar pair in front, one blade behind
            glowing(s, new float[]{side * 0.30f, 0.62f, 2.185f, side * 0.68f, 0.63f, 2.12f, side * 0.68f, 0.68f, 2.115f, side * 0.30f, 0.67f, 2.18f}, 0xFFF4FBFF);
            glowing(s, new float[]{side * 0.34f, 0.55f, 2.19f, side * 0.62f, 0.56f, 2.14f, side * 0.62f, 0.575f, 2.14f, side * 0.34f, 0.565f, 2.19f}, 0xFF9FE8FF);
            glowing(s, new float[]{0, 0.70f, -2.175f, side * 0.70f, 0.70f, -2.13f, side * 0.70f, 0.745f, -2.12f, 0, 0.745f, -2.165f}, 0xFFFF2540);
            // exhaust tips
            box(s, look, side * 0.38f, 0.28f, -2.20f, side * 0.56f, 0.36f, -2.08f, CHROME, METAL);
        }
        beam(s, look, -0.66f, 1.36f, 0.36f, 0.66f, 1.36f, 0.36f, 0.028f);
        s.quad(new float[]{-0.75f, 0.91f, 0.65f, 0.75f, 0.91f, 0.65f, 0.66f, 1.35f, 0.37f, -0.66f, 1.35f, 0.37f},
                new int[]{0x2A9FD4FF, 0x2A9FD4FF, 0x50E6F6FF, 0x50E6F6FF});
        // low wide grille, bumpers
        box(s, look, -0.26f, 0.38f, 2.14f, 0.26f, 0.55f, 2.185f, TRIM, MATTE);
        for (int i = 0; i < 3; i++) box(s, look, -0.25f, 0.405f + i * 0.05f, 2.18f, 0.25f, 0.42f + i * 0.05f, 2.195f, CHROME, METAL);
        box(s, look, -0.55f, 0.28f, 2.08f, 0.55f, 0.32f, 2.19f, CHROME, METAL);
        box(s, look, -0.55f, 0.28f, -2.19f, 0.55f, 0.32f, -2.08f, CHROME, METAL);
        // dashboard, steering wheel, parcel shelf
        box(s, look, -0.70f, 0.62f, 0.44f, 0.70f, 0.84f, 0.62f, TRIM, SATIN);
        for (int i = 0; i < 16; i++) {
            double a = i * Math.PI / 8, b = (i + 1) * Math.PI / 8;
            beam(s, look, 0.36f + 0.15f * (float) Math.cos(a), 0.80f + 0.13f * (float) Math.sin(a), 0.38f,
                    0.36f + 0.15f * (float) Math.cos(b), 0.80f + 0.13f * (float) Math.sin(b), 0.38f, 0.02f);
        }
        ellipsoid(s, look, 0, 0.82f, -0.86f, 0.68f, 0.07f, 0.11f, LEATHER, SATIN);
    }

    private static void strip(Sink s, Look look, int side, float a, float b, float out, float height) {
        float xa = side * (halfWidth(a) * 0.995f + out), xb = side * (halfWidth(b) * 0.995f + out);
        float ya = 0.795f, yb = 0.795f;
        if (ya > deck(a) - 0.08f || yb > deck(b) - 0.08f) return;
        flat(s, look, new float[]{xa, ya, a, xb, yb, b, xb, yb + height, b, xa, ya + height, a}, CHROME, METAL, new float[]{side, 0.25f, 0});
    }

    static void box(Sink s, Look look, float x0, float y0, float z0, float x1, float y1, float z1, int color, float finish) {
        float ax = Math.min(x0, x1), bx = Math.max(x0, x1);
        flat(s, look, new float[]{ax, y1, z0, bx, y1, z0, bx, y1, z1, ax, y1, z1}, color, finish, new float[]{0, 1, 0});
        flat(s, look, new float[]{ax, y0, z0, bx, y0, z0, bx, y0, z1, ax, y0, z1}, color, finish, new float[]{0, -1, 0});
        flat(s, look, new float[]{ax, y0, z0, ax, y1, z0, ax, y1, z1, ax, y0, z1}, color, finish, new float[]{-1, 0, 0});
        flat(s, look, new float[]{bx, y0, z0, bx, y1, z0, bx, y1, z1, bx, y0, z1}, color, finish, new float[]{1, 0, 0});
        flat(s, look, new float[]{ax, y0, z0, bx, y0, z0, bx, y1, z0, ax, y1, z0}, color, finish, new float[]{0, 0, -1});
        flat(s, look, new float[]{ax, y0, z1, bx, y0, z1, bx, y1, z1, ax, y1, z1}, color, finish, new float[]{0, 0, 1});
    }

    private static void ellipsoid(Sink s, Look look, float cx, float cy, float cz, float rx, float ry, float rz, int color, float finish) {
        int across = 12, up = 8;
        for (int i = 0; i < across; i++) {
            for (int j = 0; j < up; j++) {
                float[] p = new float[12];
                int[] c = new int[4];
                int[][] corner = {{i, j}, {i + 1, j}, {i + 1, j + 1}, {i, j + 1}};
                for (int k = 0; k < 4; k++) {
                    double a = corner[k][0] * Math.PI * 2 / across, b = corner[k][1] * Math.PI / up - Math.PI / 2;
                    // flattened toward a rounded box
                    float x = soft(Math.cos(b) * Math.cos(a)), y = soft(Math.sin(b)), z = soft(Math.cos(b) * Math.sin(a));
                    float[] q = {cx + x * rx, cy + y * ry, cz + z * rz};
                    float nx = x / rx, ny = y / ry, nz = z / rz, len = (float) Math.sqrt(nx * nx + ny * ny + nz * nz) + 1e-6f;
                    System.arraycopy(q, 0, p, k * 3, 3);
                    c[k] = lit(look, color, finish, q, new float[]{nx / len, ny / len, nz / len});
                }
                s.quad(p, c);
            }
        }
    }

    private static float soft(double v) { return (float) (Math.signum(v) * Math.pow(Math.abs(v), 0.7)); }

    /** A round-looking chrome rod between two points. */
    private static void beam(Sink s, Look look, float x0, float y0, float z0, float x1, float y1, float z1, float r) {
        float dx = x1 - x0, dy = y1 - y0, dz = z1 - z0;
        float len = (float) Math.sqrt(dx * dx + dy * dy + dz * dz);
        float ux = dy / len, uy = -dx / len, uz = 0;
        if (Math.abs(ux) + Math.abs(uy) < 0.1f) { ux = 1; uy = 0; }
        float ul = (float) Math.sqrt(ux * ux + uy * uy);
        ux /= ul; uy /= ul;
        float vx = (dy * uz - dz * uy) / len, vy = (dz * ux - dx * uz) / len, vz = (dx * uy - dy * ux) / len;
        for (int i = 0; i < 6; i++) {
            double a = i * Math.PI / 3, b = (i + 1) * Math.PI / 3, mid = (a + b) / 2;
            float ax = (float) (ux * Math.cos(a) + vx * Math.sin(a)), ay = (float) (uy * Math.cos(a) + vy * Math.sin(a)), az = (float) (uz * Math.cos(a) + vz * Math.sin(a));
            float bx = (float) (ux * Math.cos(b) + vx * Math.sin(b)), by = (float) (uy * Math.cos(b) + vy * Math.sin(b)), bz = (float) (uz * Math.cos(b) + vz * Math.sin(b));
            float[] n = {(float) (ux * Math.cos(mid) + vx * Math.sin(mid)), (float) (uy * Math.cos(mid) + vy * Math.sin(mid)), (float) (uz * Math.cos(mid) + vz * Math.sin(mid))};
            flat(s, look, new float[]{x0 + ax * r, y0 + ay * r, z0 + az * r, x1 + ax * r, y1 + ay * r, z1 + az * r,
                    x1 + bx * r, y1 + by * r, z1 + bz * r, x0 + bx * r, y0 + by * r, z0 + bz * r}, CHROME, METAL, n);
        }
    }

    private static void wheel(Sink s, Look look, int side, float cz, float spin) {
        int n = 32;
        // profile from the inner wall over the tread to the rim lip: (x from the car centre, radius)
        float[] px = {0.70f, 0.72f, 0.77f, 0.92f, 0.965f, 0.975f, 0.965f};
        float[] pr = {0.20f, 0.34f, WHEEL, WHEEL, 0.34f, 0.28f, 0.255f};
        for (int i = 0; i < n; i++) {
            double a = i * Math.PI * 2 / n, b = (i + 1) * Math.PI * 2 / n;
            for (int j = 0; j + 1 < px.length; j++) {
                ring(s, look, side, cz, a, b, px[j], pr[j], px[j + 1], pr[j + 1], TYRE, SATIN * 0.3f);
            }
            ring(s, look, side, cz, a, b, 0.965f, 0.255f, 0.985f, 0.235f, CHROME, METAL);
            ring(s, look, side, cz, a, b, 0.985f, 0.235f, 0.90f, 0.215f, CHROME, METAL);
            ring(s, look, side, cz, a, b, 0.90f, 0.215f, 0.90f, 0.0f, TRIM, SATIN);
            ring(s, look, side, cz, a, b, 0.985f, 0.075f, 0.995f, 0.0f, CHROME, METAL);
            ring(s, look, side, cz, a, b, 0.90f, 0.085f, 0.985f, 0.075f, CHROME, METAL);
            if (look.glow != 0) {
                float[] p = {side * 0.981f, WHEEL + (float) Math.sin(a) * 0.262f, cz + (float) Math.cos(a) * 0.262f,
                        side * 0.981f, WHEEL + (float) Math.sin(b) * 0.262f, cz + (float) Math.cos(b) * 0.262f,
                        side * 0.981f, WHEEL + (float) Math.sin(b) * 0.248f, cz + (float) Math.cos(b) * 0.248f,
                        side * 0.981f, WHEEL + (float) Math.sin(a) * 0.248f, cz + (float) Math.cos(a) * 0.248f};
                glowing(s, p, look.glow | 0xFF000000);
            }
        }
        for (int i = 0; i < 5; i++) {
            for (int twin = -1; twin <= 1; twin += 2) {
                double a = spin + i * Math.PI * 2 / 5 + twin * 0.14, tip = a + twin * 0.10;
                float ya = WHEEL + (float) Math.sin(a) * 0.06f, za = cz + (float) Math.cos(a) * 0.06f;
                float yb = WHEEL + (float) Math.sin(tip) * 0.23f, zb = cz + (float) Math.cos(tip) * 0.23f;
                float wy = (float) Math.cos(tip) * 0.018f, wz = -(float) Math.sin(tip) * 0.018f;
                flat(s, look, new float[]{side * 0.97f, ya - wy, za - wz, side * 0.975f, yb - wy, zb - wz,
                        side * 0.975f, yb + wy, zb + wz, side * 0.97f, ya + wy, za + wz}, CHROME, METAL,
                        new float[]{side, (float) Math.sin(a) * 0.5f, (float) Math.cos(a) * 0.5f});
            }
        }
    }

    private static void ring(Sink s, Look look, int side, float cz, double a, double b, float x0, float r0, float x1, float r1, int color, float finish) {
        float[] p = new float[12];
        int[] c = new int[4];
        double[] angle = {a, b, b, a};
        float[] x = {x0, x0, x1, x1}, r = {r0, r0, r1, r1};
        float nx = r0 - r1, nr = x1 - x0, len = (float) Math.sqrt(nx * nx + nr * nr) + 1e-6f;
        for (int k = 0; k < 4; k++) {
            float sin = (float) Math.sin(angle[k]), cos = (float) Math.cos(angle[k]);
            float[] q = {side * x[k], WHEEL + sin * r[k], cz + cos * r[k]};
            System.arraycopy(q, 0, p, k * 3, 3);
            c[k] = lit(look, color, finish, q, new float[]{side * nx / len, sin * nr / len, cos * nr / len});
        }
        s.quad(p, c);
    }
}
