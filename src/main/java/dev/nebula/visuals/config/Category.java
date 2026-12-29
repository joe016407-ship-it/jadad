package dev.nebula.visuals.config;

public enum Category {
    VISUALS("Visuals"), LARP("Larp"), COSMETICS("Cosmetics"), HUD("HUD"), RENDER("Render"), CONFIG("Config");
    public final String label;
    Category(String label) { this.label = label; }
}
