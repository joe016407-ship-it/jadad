package dev.nebula.visuals.overlay;

/** Decoded frames as ARGB arrays plus cumulative end times, so lookup is a binary search. */
public final class Animation {
    public final int width, height;
    public final int[][] frames;
    private final int[] ends;

    public Animation(int width, int height, int[][] frames, int[] delaysMs) {
        this.width = width; this.height = height; this.frames = frames;
        this.ends = new int[delaysMs.length];
        int total = 0;
        for (int i = 0; i < delaysMs.length; i++) ends[i] = total += delaysMs[i];
    }

    public int duration() { return ends[ends.length - 1]; }

    public int frameAt(long elapsedMs) {
        if (frames.length == 1) return 0;
        int t = (int) Math.floorMod(elapsedMs, (long) duration());
        int lo = 0, hi = ends.length - 1;
        while (lo < hi) {
            int mid = (lo + hi) >>> 1;
            if (t < ends[mid]) hi = mid; else lo = mid + 1;
        }
        return lo;
    }
}
