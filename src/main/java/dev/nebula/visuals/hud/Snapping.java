package dev.nebula.visuals.hud;

/** One-axis snapping to the screen edges, centre and (optionally) a grid. */
public final class Snapping {
    private Snapping() {}
    public static final int GRID = 8, THRESHOLD = 5, MARGIN = 4;

    public static int snap(int pos, int size, int screen, boolean grid) {
        int free = Math.max(0, screen - size);
        int p = Math.max(0, Math.min(free, pos));
        int[] targets = {0, MARGIN, free / 2, free - MARGIN, free};
        int best = -1;
        for (int t : targets) {
            if (t >= 0 && t <= free && Math.abs(p - t) <= THRESHOLD && (best < 0 || Math.abs(p - t) < Math.abs(p - best))) best = t;
        }
        if (best >= 0) return best;
        if (grid) p = Math.min(free, Math.round(p / (float) GRID) * GRID);
        return p;
    }

    public static float toFraction(int pos, int size, int screen) {
        int free = screen - size;
        return free <= 0 ? 0 : Math.max(0, Math.min(1, pos / (float) free));
    }
    public static int toPixels(float fraction, int size, int screen) {
        return Math.round(fraction * Math.max(0, screen - size));
    }
}
