package dev.nebula.visuals.hud;

/** Position as a fraction of the free space, so an element stays on screen at any size or GUI scale. */
public final class HudPos {
    public float x, y, scale = 1f, opacity = 1f;

    public HudPos(HudElementId id) { reset(id); }

    public void reset(HudElementId id) { x = id.defX; y = id.defY; scale = 1f; opacity = 1f; }

    public void sanitize() {
        x = clamp(x, 0, 1); y = clamp(y, 0, 1); scale = clamp(scale, 0.5f, 2.5f); opacity = clamp(opacity, 0.1f, 1f);
    }
    private static float clamp(float v, float lo, float hi) {
        return Float.isNaN(v) ? lo : Math.max(lo, Math.min(hi, v));
    }
}
