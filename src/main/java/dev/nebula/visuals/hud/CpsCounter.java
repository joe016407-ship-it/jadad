package dev.nebula.visuals.hud;

/** Clicks in the last second, in a fixed ring buffer (no allocation). */
public final class CpsCounter {
    private final long[] times = new long[64];
    private int head, count;

    public void click(long now) {
        times[head] = now;
        head = (head + 1) % times.length;
        if (count < times.length) count++;
    }

    public int cps(long now) {
        while (count > 0 && now - times[(head - count + times.length) % times.length] >= 1000) count--;
        return count;
    }
}
