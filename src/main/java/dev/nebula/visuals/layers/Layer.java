package dev.nebula.visuals.layers;

/** One overlay. x/y are the centre as a fraction of the screen; size is height as a fraction of screen height. */
public final class Layer {
    public String file = "";
    public float x = 0.5f, y = 0.5f, size = 0.25f, opacity = 1f;
    public boolean locked, disabled, paused;

    public Layer() {}
    public Layer(String file) { this.file = file; }

    public void move(float dx, float dy) {
        if (locked) return;
        x = clamp(x + dx, 0, 1);
        y = clamp(y + dy, 0, 1);
    }
    public void resize(float factor) { if (!locked) size = clamp(size * factor, 0.02f, 2f); }
    public void fade(float delta) { if (!locked) opacity = clamp(opacity + delta, 0.05f, 1f); }

    static float clamp(float v, float lo, float hi) {
        return Float.isNaN(v) ? lo : Math.max(lo, Math.min(hi, v));
    }
    public void sanitize() {
        x = clamp(x, 0, 1); y = clamp(y, 0, 1); size = clamp(size, 0.02f, 2f); opacity = clamp(opacity, 0.05f, 1f);
    }
}
