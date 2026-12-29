package dev.nebula.visuals.render;

public final class ColorMath {
    private ColorMath() {}

    public static int withAlpha(int argb, float alpha) {
        int a = Math.round(Math.max(0, Math.min(1, alpha)) * 255);
        return (a << 24) | (argb & 0xFFFFFF);
    }

    public static int fade(int argb, float factor) { return withAlpha(argb, ((argb >>> 24) / 255f) * factor); }

    public static int mix(int a, int b, float t) {
        t = Math.max(0, Math.min(1, t));
        int aa = a >>> 24, ar = a >> 16 & 255, ag = a >> 8 & 255, ab = a & 255;
        return (Math.round(aa + ((b >>> 24) - aa) * t) << 24)
                | (Math.round(ar + ((b >> 16 & 255) - ar) * t) << 16)
                | (Math.round(ag + ((b >> 8 & 255) - ag) * t) << 8)
                | Math.round(ab + ((b & 255) - ab) * t);
    }

    /** h, s, v in 0..1. */
    public static int hsv(float h, float s, float v, int alpha) {
        float r = channel(5, h, s, v), g = channel(3, h, s, v), b = channel(1, h, s, v);
        return (alpha << 24) | (Math.round(r * 255) << 16) | (Math.round(g * 255) << 8) | Math.round(b * 255);
    }
    private static float channel(int n, float h, float s, float v) {
        float k = (n + h * 6) % 6;
        return v - v * s * Math.max(0, Math.min(1, Math.min(k, 4 - k)));
    }

    public static void toHsv(int argb, float[] out) {
        float r = (argb >> 16 & 255) / 255f, g = (argb >> 8 & 255) / 255f, b = (argb & 255) / 255f;
        float max = Math.max(r, Math.max(g, b)), d = max - Math.min(r, Math.min(g, b));
        float h = 0;
        if (d > 0) {
            if (max == r) h = ((g - b) / d + 6) % 6;
            else if (max == g) h = (b - r) / d + 2;
            else h = (r - g) / d + 4;
        }
        out[0] = h / 6; out[1] = max == 0 ? 0 : d / max; out[2] = max;
    }

    /** Sunset orange near dusk and dawn, blue at night, nothing at noon. Time is in ticks (0..23999). */
    public static int timeTint(long time, float strength) {
        float t = (float) Math.floorMod(time, 24000L);
        float dusk = Math.max(bump(t, 12500, 1800), bump(t, 23200, 1500));
        float night = bump(t, 18000, 5500);
        if (dusk >= night) return withAlpha(0xFF7A30, dusk * strength);
        return withAlpha(0x2040A0, night * strength);
    }
    private static float bump(float t, float centre, float halfWidth) {
        float d = Math.abs(t - centre);
        d = Math.min(d, 24000 - d);
        return Math.max(0, 1 - d / halfWidth);
    }
}
