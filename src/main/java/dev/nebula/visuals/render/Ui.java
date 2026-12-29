package dev.nebula.visuals.render;

import dev.nebula.visuals.NebulaClient;
import dev.nebula.visuals.config.Modules;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Style;
import net.minecraft.text.StyleSpriteSource;
import net.minecraft.text.Text;

/** Drawing primitives and theme. Everything is laid out on a 4 px grid. */
public final class Ui {
    private Ui() {}
    public static final int PANEL = 0xF0101012, CARD = 0xFF18181B, CARD_HOVER = 0xFF212126, LINE = 0xFF303036,
            TEXT = 0xFFF4F4F5, MUTED = 0xFFA1A1AA;

    /** Global opacity used for panel fades. */
    public static float alpha = 1f;

    private static final Style FONT = Style.EMPTY.withFont(new StyleSpriteSource.Font(NebulaClient.id("ui")));
    private static final Map<String, Text> TEXT_CACHE = new LinkedHashMap<>(128, 0.75f, true) {
        @Override protected boolean removeEldestEntry(Map.Entry<String, Text> eldest) { return size() > 512; }
    };

    public static int accent() { return Modules.accent.argb() | 0xFF000000; }

    private static Text styled(String s) {
        Text t = TEXT_CACHE.get(s);
        if (t == null) TEXT_CACHE.put(s, t = Text.literal(s).setStyle(FONT));
        return t;
    }

    public static int width(String s) { return MinecraftClient.getInstance().textRenderer.getWidth(styled(s)); }

    public static void text(DrawContext c, String s, int x, int y, int color) {
        int col = ColorMath.fade(color, alpha);
        if ((col >>> 24) < 4) return;
        c.drawText(MinecraftClient.getInstance().textRenderer, styled(s), x, y, col, false);
    }

    /** Text cut with "..." to fit the width. */
    public static String fit(String s, int max) {
        if (width(s) <= max) return s;
        int n = s.length();
        while (n > 0 && width(s.substring(0, n) + "...") > max) n--;
        return s.substring(0, n) + "...";
    }

    public static void fill(DrawContext c, int x, int y, int w, int h, int color) {
        c.fill(x, y, x + w, y + h, ColorMath.fade(color, alpha));
    }

    public static void round(DrawContext c, int x, int y, int w, int h, int color) {
        round(c, x, y, w, h, Modules.radius.i(), color);
    }

    public static void round(DrawContext c, int x, int y, int w, int h, int radius, int color) {
        int col = ColorMath.fade(color, alpha);
        int r = Math.max(0, Math.min(radius, Math.min(w, h) / 2));
        c.fill(x, y + r, x + w, y + h - r, col);
        for (int i = 0; i < r; i++) {
            double dy = r - i - 0.5;
            int inset = r - (int) Math.round(Math.sqrt(r * r - dy * dy));
            c.fill(x + inset, y + i, x + w - inset, y + i + 1, col);
            c.fill(x + inset, y + h - 1 - i, x + w - inset, y + h - i, col);
        }
    }

    public static boolean inside(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && my >= y && mx < x + w && my < y + h;
    }

    /** 0..1 open progress, eased. */
    public static float ease(long since) {
        int ms = Modules.animate.on() ? Modules.openMs.i() : 0;
        if (ms <= 0) return 1;
        float t = Math.min(1, (System.currentTimeMillis() - since) / (float) ms);
        return 1 - (1 - t) * (1 - t);
    }

    public static void dim(DrawContext c, Screen screen, float amount) {
        c.fill(0, 0, screen.width, screen.height, ColorMath.withAlpha(0, amount));
    }
}
