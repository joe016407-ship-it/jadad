package dev.nebula.visuals.cosmetics;

/** Ring buffer of recent positions; index 0 is the newest. */
public final class RibbonBuffer {
    public static final int CAPACITY = 64;
    private final double[] xs = new double[CAPACITY], ys = new double[CAPACITY], zs = new double[CAPACITY];
    private int head, size;

    public void push(double x, double y, double z) {
        if (size > 0) {
            double dx = x - x(0), dy = y - y(0), dz = z - z(0);
            if (dx * dx + dy * dy + dz * dz > 64) clear(); // teleport: do not draw a long streak
        }
        head = (head + 1) % CAPACITY;
        xs[head] = x; ys[head] = y; zs[head] = z;
        if (size < CAPACITY) size++;
    }
    public void clear() { size = 0; }
    public int size() { return size; }
    private int at(int i) { return (head - i + CAPACITY) % CAPACITY; }
    public double x(int i) { return xs[at(i)]; }
    public double y(int i) { return ys[at(i)]; }
    public double z(int i) { return zs[at(i)]; }
}
