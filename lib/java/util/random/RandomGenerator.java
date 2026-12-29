package java.util.random;

public interface RandomGenerator {
    default boolean nextBoolean() {
        return nextInt() < 0;
    }
    default void nextBytes(byte[] bytes) {
        if (bytes == null) Fail.nothing("Cannot read the array length because \"bytes\" is null");
        int i = 0, len = bytes.length;
        for (int words = len >> 3; words-- > 0; ) {
            long rnd = nextLong();
            for (int n = 8; n-- > 0; rnd >>>= 8) bytes[i++] = (byte) rnd;
        }
        if (i < len)
            for (long rnd = nextLong(); i < len; rnd >>>= 8) bytes[i++] = (byte) rnd;
    }
    default double nextDouble() {
        return (nextLong() >>> 11) * 0x1.0p-53;
    }
    default double nextDouble(double bound) {
        if (!(bound > 0.0 && bound < Double.POSITIVE_INFINITY)) Fail.argument("bound must be finite and positive");
        double r = nextDouble() * bound;
        return r >= bound ? Math.nextDown(bound) : r;
    }
    default double nextDouble(double origin, double bound) {
        if (!(origin < bound) || origin == Double.NEGATIVE_INFINITY || origin == Double.POSITIVE_INFINITY
            || bound == Double.NEGATIVE_INFINITY || bound == Double.POSITIVE_INFINITY) {
            Fail.argument("bound must be greater than origin");
        }
        double r = nextDouble(), d = bound - origin;
        double v = d == Double.POSITIVE_INFINITY ? (origin / 2 + r * (bound / 2 - origin / 2)) * 2 : origin + r * d;
        if (v < origin) v = origin;
        if (v >= bound) v = Math.nextDown(bound);
        return v;
    }
    default float nextFloat() {
        return (nextInt() >>> 8) * 0x1.0p-24f;
    }
    default float nextFloat(float bound) {
        if (!(bound > 0.0f && bound < Float.POSITIVE_INFINITY)) Fail.argument("bound must be finite and positive");
        float r = nextFloat() * bound;
        return r >= bound ? Math.nextDown(bound) : r;
    }
    default float nextFloat(float origin, float bound) {
        if (!(origin < bound) || origin == Float.NEGATIVE_INFINITY || origin == Float.POSITIVE_INFINITY
            || bound == Float.NEGATIVE_INFINITY || bound == Float.POSITIVE_INFINITY) {
            Fail.argument("bound must be greater than origin");
        }
        float r = nextFloat(), d = bound - origin;
        float v = d == Float.POSITIVE_INFINITY ? (origin / 2 + r * (bound / 2 - origin / 2)) * 2 : origin + r * d;
        if (v < origin) v = origin;
        if (v >= bound) v = Math.nextDown(bound);
        return v;
    }
    default int nextInt() {
        return (int) (nextLong() >>> 32);
    }
    default int nextInt(int bound) {
        if (bound <= 0) Fail.argument("bound must be positive");
        int r = nextInt(), n = bound, m = n - 1;
        if ((n & m) == 0) r &= m;
        else for (int u = r >>> 1; u + m - (r = u % n) < 0; u = nextInt() >>> 1) { }
        return r;
    }
    default int nextInt(int origin, int bound) {
        if (origin >= bound) Fail.argument("bound must be greater than origin");
        int n = bound - origin, m = n - 1, r = nextInt();
        if ((n & m) == 0) r = (r & m) + origin;
        else if (n > 0) {
            for (int u = r >>> 1; u + m - (r = u % n) < 0; u = nextInt() >>> 1) { }
            r += origin;
        } else while (r < origin || r >= bound) r = nextInt();
        return r;
    }
    long nextLong();
    default long nextLong(long bound) {
        if (bound <= 0) Fail.argument("bound must be positive");
        long r = nextLong(), m = bound - 1;
        if ((bound & m) == 0) r &= m;
        else for (long u = r >>> 1; u + m - (r = u % bound) < 0; u = nextLong() >>> 1) { }
        return r;
    }
    default long nextLong(long origin, long bound) {
        if (origin >= bound) Fail.argument("bound must be greater than origin");
        long n = bound - origin, m = n - 1, r = nextLong();
        if ((n & m) == 0) r = (r & m) + origin;
        else if (n > 0) {
            for (long u = r >>> 1; u + m - (r = u % n) < 0; u = nextLong() >>> 1) { }
            r += origin;
        } else while (r < origin || r >= bound) r = nextLong();
        return r;
    }
    default double nextGaussian() {
        return Zig.normal(this);
    }
    default double nextGaussian(double mean, double stddev) {
        if (stddev < 0) Fail.argument("standard deviation must be non-negative");
        return mean + stddev * Zig.normal(this);
    }
}
