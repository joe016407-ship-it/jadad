package dev.nebula.visuals.config;

import java.util.List;

/** One configurable value. Numbers, booleans and colours are plain fields so render code never boxes. */
public final class Setting {
    public enum Type { BOOL, NUMBER, COLOR, CHOICE, TEXT }

    public final String id, label;
    public final Type type;
    public final double min, max, step;
    public final List<String> choices;
    private final double defNum;
    private final String defText;
    public double num;
    public String text = "";

    private Setting(String id, String label, Type type, double def, String defText, double min, double max, double step, List<String> choices) {
        this.id = id; this.label = label; this.type = type; this.min = min; this.max = max; this.step = step;
        this.choices = choices; this.defNum = def; this.defText = defText;
        reset();
    }

    public static Setting bool(String id, String label, boolean def) {
        return new Setting(id, label, Type.BOOL, def ? 1 : 0, "", 0, 1, 1, List.of());
    }
    public static Setting number(String id, String label, double def, double min, double max, double step) {
        return new Setting(id, label, Type.NUMBER, def, "", min, max, step, List.of());
    }
    public static Setting color(String id, String label, int argb) {
        return new Setting(id, label, Type.COLOR, argb & 0xFFFFFFFFL, "", 0, 0xFFFFFFFFL, 1, List.of());
    }
    public static Setting choice(String id, String label, String def, String... choices) {
        return new Setting(id, label, Type.CHOICE, 0, def, 0, 0, 0, List.of(choices));
    }
    public static Setting text(String id, String label, String def) {
        return new Setting(id, label, Type.TEXT, 0, def, 0, 0, 0, List.of());
    }

    public boolean on() { return num != 0; }
    public float f() { return (float) num; }
    public int i() { return (int) Math.round(num); }
    public int argb() { return (int) (long) num; }

    public void set(double v) {
        if (Double.isNaN(v)) return;
        double c = Math.max(min, Math.min(max, v));
        num = type == Type.NUMBER && step > 0 ? Math.round(c / step) * step : c;
    }

    public void cycle() {
        if (type == Type.CHOICE) text = choices.get((choices.indexOf(text) + 1) % choices.size());
    }

    public void reset() { num = defNum; text = defText; }
}
