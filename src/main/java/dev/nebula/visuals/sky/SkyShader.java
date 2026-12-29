package dev.nebula.visuals.sky;

import dev.nebula.visuals.render.ColorMath;

/** CPU "shader": colour for a direction on the sky dome. Pure maths, no allocation. */
public final class SkyShader {
    private SkyShader() {}

    public static final int GRADIENT = 0, NEBULA = 1, AURORA = 2, VORONOI = 3, STORM = 4, GALAXY = 5, CAUSTIC = 6, BILLOW = 7;

    public static int styleIndex(String name) {
        return switch (name) {
            case "nebula" -> NEBULA;
            case "aurora" -> AURORA;
            case "voronoi" -> VORONOI;
            case "storm" -> STORM;
            case "galaxy" -> GALAXY;
            case "caustic" -> CAUSTIC;
            case "billow" -> BILLOW;
            default -> GRADIENT;
        };
    }

    /** (x,y,z) is a unit vector with y up; t is seconds. */
    public static int color(int style, float x, float y, float z, float t, int top, int horizon, int glow) {
        float up = Math.max(0, y);
        int base = ColorMath.mix(horizon, top, (float) Math.sqrt(up));
        float amount = 0;
        if (y < -0.2f) return base | 0xFF000000;
        switch (style) {
            case NEBULA -> {
                float n = fbm(x * 2.2f + t * 0.02f, y * 2.2f, z * 2.2f - t * 0.015f);
                amount = smooth(0.45f, 0.8f, n) * 0.85f;
            }
            case AURORA -> {
                float w = fbm(x * 1.6f, y * 1.6f + t * 0.06f, z * 1.6f);
                float band = 1 - Math.abs((float) Math.sin((x * 3 + z * 2 + w * 7) + t * 0.25f));
                amount = band * band * smooth(0.02f, 0.3f, up) * (1 - smooth(0.6f, 1f, up));
            }
            case VORONOI -> {
                float edge = voronoiEdge(x * 4.5f, y * 4.5f + t * 0.12f, z * 4.5f);
                amount = 1 - smooth(0.02f, 0.28f, edge);
            }
            case STORM -> {
                float wx = fbm(x * 2 + t * 0.07f, y * 2, z * 2);
                float n = fbm(x * 3 + wx * 2.5f, y * 7 + wx * 2.5f, z * 3 - t * 0.05f);
                float ridge = 1 - Math.abs(n * 2 - 1);
                amount = (float) Math.pow(ridge, 5);
            }
            case GALAXY -> {
                float clouds = smooth(0.45f, 0.85f, fbm(x * 2.6f + t * 0.015f, y * 2.6f, z * 2.6f));
                // two-armed spiral around a point high in the north
                float px = x, py = y * 0.6f - z * 0.8f, pz = y * 0.8f + z * 0.6f;
                float r = (float) Math.sqrt(px * px + py * py);
                float spiral = 0;
                if (pz > 0 && r < 0.75f) {
                    float arm = (float) Math.cos(Math.atan2(py, px) * 2 - Math.log(r + 0.03f) * 6 + t * 0.15f);
                    float fall = 1 - smooth(0.05f, 0.75f, r);
                    spiral = fall * fall * (0.35f + 0.65f * smooth(-0.2f, 1f, arm)) + (1 - smooth(0f, 0.12f, r));
                }
                amount = Math.min(1, clouds * 0.55f + spiral);
            }
            case CAUSTIC -> {
                float u = y + 0.25f, sx = x / u * 1.6f, sz = z / u * 1.6f; // flattened toward the horizon
                float warp = noise(sx + t * 0.12f, sz, t * 0.1f);
                float n = noise(sx * 1.7f + warp * 2, sz * 1.7f + warp * 2, t * 0.18f);
                float ridge = 1 - Math.abs(n * 2 - 1);
                amount = ridge * ridge * ridge * smooth(0f, 0.25f, up);
            }
            case BILLOW -> {
                // twice-warped noise: thick rolling streaks with hot bright cores
                float wx = fbm(x * 1.8f + t * 0.05f, y * 1.8f, z * 1.8f);
                float wz = fbm(x * 1.8f, y * 1.8f - t * 0.04f, z * 1.8f + 5);
                float n = fbm(x * 2.4f + wx * 3, y * 5 + wz * 3, z * 2.4f + wx * 2);
                float ridge = 1 - Math.abs(n * 2 - 1);
                float body = smooth(0.3f, 0.75f, n) * 0.55f;
                amount = Math.min(1, body + ridge * ridge * ridge * ridge * 0.8f);
                int lit = ColorMath.mix(base, glow, amount);
                return ColorMath.mix(lit, 0xFFFFFFFF, smooth(0.9f, 1f, ridge) * body) | 0xFF000000;
            }
            default -> { }
        }
        return ColorMath.mix(base, glow, amount) | 0xFF000000;
    }

    private static float smooth(float a, float b, float v) {
        float t = Math.max(0, Math.min(1, (v - a) / (b - a)));
        return t * t * (3 - 2 * t);
    }

    static float hash(int x, int y, int z) {
        int h = x * 374761393 + y * 668265263 + z * 1442695041;
        h = (h ^ (h >>> 13)) * 1274126177;
        return ((h ^ (h >>> 16)) & 0x7FFFFFFF) / (float) Integer.MAX_VALUE;
    }

    private static float noise(float x, float y, float z) {
        int ix = (int) Math.floor(x), iy = (int) Math.floor(y), iz = (int) Math.floor(z);
        float fx = x - ix, fy = y - iy, fz = z - iz;
        fx = fx * fx * (3 - 2 * fx); fy = fy * fy * (3 - 2 * fy); fz = fz * fz * (3 - 2 * fz);
        float a = lerp(hash(ix, iy, iz), hash(ix + 1, iy, iz), fx), b = lerp(hash(ix, iy + 1, iz), hash(ix + 1, iy + 1, iz), fx);
        float c = lerp(hash(ix, iy, iz + 1), hash(ix + 1, iy, iz + 1), fx), d = lerp(hash(ix, iy + 1, iz + 1), hash(ix + 1, iy + 1, iz + 1), fx);
        return lerp(lerp(a, b, fy), lerp(c, d, fy), fz);
    }

    private static float fbm(float x, float y, float z) {
        return noise(x, y, z) * 0.57f + noise(x * 2.03f, y * 2.03f, z * 2.03f) * 0.29f + noise(x * 4.01f, y * 4.01f, z * 4.01f) * 0.14f;
    }

    /** Distance between the two nearest cell points: near zero on a cell border. */
    private static float voronoiEdge(float x, float y, float z) {
        int ix = (int) Math.floor(x), iy = (int) Math.floor(y), iz = (int) Math.floor(z);
        float d1 = 9, d2 = 9;
        for (int a = -1; a <= 1; a++) for (int b = -1; b <= 1; b++) for (int c = -1; c <= 1; c++) {
            int cx = ix + a, cy = iy + b, cz = iz + c;
            float dx = cx + hash(cx, cy, cz) - x, dy = cy + hash(cy, cz, cx) - y, dz = cz + hash(cz, cx, cy) - z;
            float d = dx * dx + dy * dy + dz * dz;
            if (d < d1) { d2 = d1; d1 = d; } else if (d < d2) d2 = d;
        }
        return (float) (Math.sqrt(d2) - Math.sqrt(d1));
    }

    private static float lerp(float a, float b, float t) { return a + (b - a) * t; }
}
