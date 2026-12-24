import java.util.*;

/** java.util.Random and Collections.shuffle against models from the API documentation. */
public class RandomProbe {
    static final class Model {
        long s; double nextG; boolean has;
        Model(long seed) { s = (seed ^ 0x5DEECE66DL) & ((1L << 48) - 1); }
        int next(int bits) { s = (s * 0x5DEECE66DL + 0xBL) & ((1L << 48) - 1); return (int) (s >>> (48 - bits)); }
        int nextInt() { return next(32); }
        int nextInt(int b) {
            if ((b & -b) == b) return (int) ((b * (long) next(31)) >> 31);
            int u, v; do { u = next(31); v = u % b; } while (u - v + (b - 1) < 0); return v;
        }
        /** Hypothesis for nextInt(a, b), found by experiment: low bits for powers of two, else u % n. */
        int range(int a, int b) {
            int n = b - a, m = n - 1, x = next(32);
            if (n > 0 && (n & m) == 0) return (x & m) + a;
            if (n > 0) { for (int u = x >>> 1; u + m - (x = u % n) < 0; u = next(32) >>> 1); return x + a; }
            while (x < a || x >= b) x = next(32); return x;
        }
        long nextLong() { return ((long) next(32) << 32) + next(32); }
        boolean nextBoolean() { return next(1) != 0; }
        double nextDouble() { return (((long) next(26) << 27) + next(27)) * 0x1.0p-53; }
        double nextGaussian() {
            if (has) { has = false; return nextG; }
            double v1, v2, q; do { v1 = 2 * nextDouble() - 1; v2 = 2 * nextDouble() - 1; q = v1 * v1 + v2 * v2; } while (q >= 1 || q == 0);
            double m = StrictMath.sqrt(-2 * StrictMath.log(q) / q); nextG = v2 * m; has = true; return v1 * m;
        }
    }
    static final String[] NAMES = {"nextInt", "nextInt(bound)", "nextInt(a,b)", "nextDouble", "nextLong", "nextBoolean", "nextGaussian", "shuffle"};
    public static void main(String[] args) {
        Random pick = new Random(11); int[] cases = new int[8], bad = new int[8]; String[] first = new String[8];
        for (int t = 0; t < 20000; t++) {
            long seed = t < 100 ? t - 50 : pick.nextLong(); Random real = new Random(seed); Model m = new Model(seed);
            for (int k = 0; k < 40; k++) {
                int op = pick.nextInt(8), b = 1 + pick.nextInt(Integer.MAX_VALUE);
                if (k % 3 == 0) b = 1 << pick.nextInt(31); else if (k % 3 == 1) b = 1 + pick.nextInt(100);
                int lo = pick.nextInt(), hi = pick.nextInt(); if (k % 2 == 0) { lo = pick.nextInt(100) - 50; hi = lo + b % 1000000 + 1; }
                if (lo >= hi) { int x = lo; lo = hi; hi = x + 1; }
                Object a, e;
                switch (op) {
                    case 0 -> { a = real.nextInt(); e = m.nextInt(); }
                    case 1 -> { a = real.nextInt(b); e = m.nextInt(b); }
                    case 2 -> { a = real.nextInt(lo, hi); e = m.range(lo, hi); }
                    case 3 -> { a = real.nextDouble(); e = m.nextDouble(); }
                    case 4 -> { a = real.nextLong(); e = m.nextLong(); }
                    case 5 -> { a = real.nextBoolean(); e = m.nextBoolean(); }
                    case 6 -> { a = real.nextGaussian(); e = m.nextGaussian(); }
                    default -> {
                        var x = new ArrayList<Integer>(); for (int i = pick.nextInt(50); i > 0; i--) x.add(i);
                        var y = new ArrayList<>(x); Collections.shuffle(x, real);
                        for (int i = y.size(); i > 1; i--) Collections.swap(y, i - 1, m.nextInt(i));
                        a = x; e = y;
                    }
                }
                cases[op]++;
                if (!a.equals(e) && bad[op]++ == 0) first[op] = "seed " + seed + " bound " + b + " range " + lo + "," + hi + " java " + a + " model " + e;
            }
        }
        for (int i = 0; i < 8; i++) System.out.println("Random " + NAMES[i] + ": cases=" + cases[i] + " mismatches=" + bad[i] + (bad[i] > 0 ? " first: " + first[i] : ""));
    }
}
