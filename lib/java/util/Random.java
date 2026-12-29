package java.util;

public class Random implements java.util.random.RandomGenerator, java.io.Serializable {
    private long state;
    private double spare;
    private boolean hasSpare;

    public Random() {
        this((long) (Mem.random() * (1L << 48)));
    }
    public Random(long seed) {
        setSeed(seed);
    }
    public void setSeed(long seed) {
        state = (seed ^ 0x5DEECE66DL) & 0xFFFFFFFFFFFFL;
        hasSpare = false;
    }
    protected int next(int bits) {
        state = (state * 0x5DEECE66DL + 0xBL) & 0xFFFFFFFFFFFFL;
        return (int) (state >>> (48 - bits));
    }
    public void nextBytes(byte[] bytes) {
        if (bytes == null) Fail.nothing("Cannot read the array length because \"bytes\" is null");
        for (int i = 0; i < bytes.length; )
            for (int rnd = nextInt(), n = Math.min(bytes.length - i, 4); n-- > 0; rnd >>= 8)
                bytes[i++] = (byte) rnd;
    }
    public int nextInt() {
        return next(32);
    }
    public int nextInt(int bound) {
        if (bound <= 0) Fail.argument("bound must be positive"); //@551
        if ((bound & -bound) == bound) return (int) ((bound * (long) next(31)) >> 31);
        int bits, val;
        do {
            bits = next(31);
            val = bits % bound;
        } while (bits - val + (bound - 1) < 0);
        return val;
    }
    public long nextLong() {
        return ((long) next(32) << 32) + next(32);
    }
    public boolean nextBoolean() {
        return next(1) != 0;
    }
    public float nextFloat() {
        return next(24) / ((float) (1 << 24));
    }
    public double nextDouble() {
        return (((long) next(26) << 27) + next(27)) * 0x1.0p-53;
    }
    public IntStream ints() {
        return Source.ints(() -> nextInt(), -1);
    }
    public IntStream ints(long streamSize) {
        return Source.ints(() -> nextInt(), Source.checkSize(streamSize));
    }
    public IntStream ints(int randomNumberOrigin, int randomNumberBound) {
        return Source.ints(this, randomNumberOrigin, randomNumberBound, -1);
    }
    public IntStream ints(long streamSize, int randomNumberOrigin, int randomNumberBound) {
        return Source.ints(this, randomNumberOrigin, randomNumberBound, Source.checkSize(streamSize));
    }
    public LongStream longs() {
        return Source.longs(() -> nextLong(), -1);
    }
    public LongStream longs(long streamSize) {
        return Source.longs(() -> nextLong(), Source.checkSize(streamSize));
    }
    public LongStream longs(long randomNumberOrigin, long randomNumberBound) {
        return Source.longs(this, randomNumberOrigin, randomNumberBound, -1);
    }
    public LongStream longs(long streamSize, long randomNumberOrigin, long randomNumberBound) {
        return Source.longs(this, randomNumberOrigin, randomNumberBound, Source.checkSize(streamSize));
    }
    public DoubleStream doubles() {
        return Source.doubles(() -> nextDouble(), -1);
    }
    public DoubleStream doubles(long streamSize) {
        return Source.doubles(() -> nextDouble(), Source.checkSize(streamSize));
    }
    public DoubleStream doubles(double randomNumberOrigin, double randomNumberBound) {
        return Source.doubles(this, randomNumberOrigin, randomNumberBound, -1);
    }
    public DoubleStream doubles(long streamSize, double randomNumberOrigin, double randomNumberBound) {
        return Source.doubles(this, randomNumberOrigin, randomNumberBound, Source.checkSize(streamSize));
    }
    public double nextGaussian() {
        if (hasSpare) {
            hasSpare = false;
            return spare;
        }
        double v1, v2, q;
        do {
            v1 = 2 * nextDouble() - 1;
            v2 = 2 * nextDouble() - 1;
            q = v1 * v1 + v2 * v2;
        } while (q >= 1 || q == 0);
        double m = Mem.sqrt(-2 * Sun.log(q) / q);
        spare = v2 * m;
        hasSpare = true;
        return v1 * m;
    }
}
