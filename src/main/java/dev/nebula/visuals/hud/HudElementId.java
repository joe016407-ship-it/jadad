package dev.nebula.visuals.hud;

public enum HudElementId {
    KEYSTROKES("Keystrokes", 0.02f, 0.02f),
    KEYBINDS("Keybinds", 0f, 0.62f),
    MODULE_LIST("Active modules", 1f, 0f),
    ARMOR("Armor", 0.72f, 0.97f),
    CPS("CPS", 0.24f, 0.02f),
    INFO("Info bar", 0.5f, 0.01f),
    BANNER("Glow banner", 0.5f, 0.14f),
    SPEED("Speedometer", 0.02f, 0.93f);

    public final String label;
    public final float defX, defY;
    HudElementId(String label, float x, float y) { this.label = label; this.defX = x; this.defY = y; }
}
