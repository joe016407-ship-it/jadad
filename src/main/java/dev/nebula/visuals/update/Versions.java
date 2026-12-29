package dev.nebula.visuals.update;

public final class Versions {
    private Versions() {}

    /** Compares dotted versions such as "v1.2.10" and "1.2.9". Suffixes after '-' or '+' are ignored. */
    public static int compare(String a, String b) {
        String[] x = core(a), y = core(b);
        for (int i = 0; i < Math.max(x.length, y.length); i++) {
            int c = Integer.compare(part(x, i), part(y, i));
            if (c != 0) return c;
        }
        return 0;
    }
    private static String[] core(String v) { return v.replaceFirst("^[vV]", "").split("[-+]", 2)[0].split("\\."); }
    private static int part(String[] p, int i) {
        if (i >= p.length) return 0;
        try { return Integer.parseInt(p[i]); } catch (NumberFormatException e) { return 0; }
    }
}
