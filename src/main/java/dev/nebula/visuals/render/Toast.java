package dev.nebula.visuals.render;

import net.minecraft.client.gui.DrawContext;

/** Short on-screen message, drawn by the HUD and by our screens. */
public final class Toast {
    private Toast() {}
    private static String message;
    private static long until;

    public static void show(String text) {
        message = text;
        until = System.currentTimeMillis() + 4000;
    }

    public static void render(DrawContext c, int screenWidth, int screenHeight) {
        if (message == null || System.currentTimeMillis() > until) return;
        float old = Ui.alpha;
        Ui.alpha = 1;
        int w = Math.min(screenWidth - 8, Ui.width(message) + 16);
        int x = (screenWidth - w) / 2, y = screenHeight - 64;
        Ui.round(c, x, y, w, 20, Ui.PANEL);
        Ui.fill(c, x, y + 6, 2, 8, Ui.accent());
        Ui.text(c, Ui.fit(message, w - 16), x + 8, y + 6, Ui.TEXT);
        Ui.alpha = old;
    }
}
