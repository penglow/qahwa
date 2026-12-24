/** Prints random numbers of every type and the results of `%` and casts. `tools/compare/run` changes SEED. */
class Printing {
    static final long SEED = 1;
    static final int COUNT = 125000;
    static long state = SEED * 0x9E3779B97F4A7C15L;

    static long next() {
        long z = state += 0x9E3779B97F4A7C15L;
        z = (z ^ z >>> 30) * 0xBF58476D1CE4E5B9L;
        z = (z ^ z >>> 27) * 0x94D049BB133111EBL;
        return z ^ z >>> 31;
    }

    static double scale(double x, int e) {
        for (; e >= 512; e -= 512) x *= 0x1p512;
        for (; e <= -512; e += 512) x *= 0x1p-512;
        for (; e > 0; e--) x *= 2;
        for (; e < 0; e++) x /= 2;
        return x;
    }

    /** Any exponent, and few or many digits. */
    static double real() {
        long r = next();
        int kind = (int) (r >>> 60);
        if (kind == 0) return r % 100000 / 1000.0;
        if (kind == 1) return r % 1000000;
        if (kind == 2) return (double) (r % 1000000) * 0.01;
        if (kind == 3) return scale(1, (int) (next() % 1100));
        return scale(next() >> 11, (int) (next() % 1130));
    }

    static float small() {
        long r = next();
        if ((r & 7) == 0) return (r >> 40) / 100f;
        return (float) scale((int) r >> 8, (int) (next() % 175));
    }

    public static void main(String[] args) {
        if (SEED == 1) {
            double up = 1, down = 1;
            for (int i = 0; i < 330; i++) {
                System.out.println(up);
                System.out.println(-down);
                up *= 10;
                down /= 10;
            }
            System.out.println(4.9e-324);
            float f = 1, g = 1;
            for (int i = 0; i < 50; i++) {
                System.out.println(f);
                System.out.println(g);
                f *= 10;
                g /= 10;
            }
            for (int s = 0; s < 64; s++) {
                System.out.println(1L << s);
                System.out.println((1L << s) - 1);
                System.out.println(1 << s);
                System.out.println(-(1 << s) + 1);
            }
        }
        for (int i = 0; i < COUNT; i++) {
            double x = real();
            float y = small();
            long z = next() >> (int) (next() & 63);
            System.out.println(x);
            System.out.println(y);
            System.out.println(z);
            System.out.println((int) z);
            if (i % 8 != 0) continue;
            double w = real();
            System.out.println(x % w);
            System.out.println(w % x);
            System.out.println(y % small());
            System.out.println((float) x);
            System.out.println((int) w);
            System.out.println((long) x);
            System.out.println((byte) y);
            System.out.println((char) (z & 0xFFFF));
            System.out.println((double) z);
            System.out.println((float) z);
        }
    }
}
