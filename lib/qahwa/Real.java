package qahwa;

// Exact steps on floating-point numbers.
class Real {
    // x * 2^n, rounded once.
    static double scale(double x, int n) {
        if (n > 2200) n = 2200;
        if (n < -2200) n = -2200;
        for (; n > 1023; n -= 1023) x *= 0x1p1023;
        // Bits get lost only in the last step, or everything does.
        for (; n < -1022; n += 969) x *= 0x1p-969;
        return x * Mem.real((long) (n + 1023) << 52);
    }

    static float fma(float a, float b, float c) {
        double p = (double) a * b, s = p + c;
        // What the sum lost. If that is not 0, make the last bit 1, so that rounding again goes the right way.
        double t = s - p, lost = p - (s - t) + (c - t);
        if (lost != 0 && lost == lost && (Mem.bits(s) & 1) == 0) s = Mem.real(Mem.bits(s) + (lost > 0 == s > 0 ? 1 : -1));
        return (float) s;
    }

    static double fma(double a, double b, double c) {
        if (a == 0 || b == 0 || c == 0 || !(Mem.abs(a) <= Double.MAX_VALUE && Mem.abs(b) <= Double.MAX_VALUE && Mem.abs(c) <= Double.MAX_VALUE)) {
            if (Mem.abs(a) <= Double.MAX_VALUE && Mem.abs(b) <= Double.MAX_VALUE && Mem.abs(c) > Double.MAX_VALUE) return c;
            return c == 0 && a != 0 && b != 0 ? a * b : a * b + c;
        }
        // Two numbers of 128 bits with the first 1 at bit 123 or 124, times a power of two.
        long x = whole(a), y = whole(b);
        long low = x * y, high = Numbers.upper(x, y) << 19 | low >>> 45;
        low <<= 19;
        long more = whole(c) << 7, less = 0;
        int e = power(a) + power(b) - 19, d = e - (power(c) - 71);
        boolean minus = a < 0 != b < 0, other = c < 0;
        if (d < 0) {
            long t = high;
            high = more;
            more = t;
            less = low;
            low = 0;
            e -= d;
            d = -d;
            boolean m = minus;
            minus = other;
            other = m;
        }
        // The smaller one goes right; a 1 at the end notes what falls off.
        if (d > 127) {
            more = 0;
            less = 1;
        } else if (d > 0) {
            boolean lost = d >= 64 ? less != 0 || d > 64 && more << 128 - d != 0 : less << 64 - d != 0;
            less = d > 64 ? more >>> d - 64 : d == 64 ? more : less >>> d | more << 64 - d;
            more = d >= 64 ? 0 : more >>> d;
            if (lost) less |= 1;
        }
        if (minus == other) {
            long s = low + less;
            high += more + (s + Long.MIN_VALUE < low + Long.MIN_VALUE ? 1 : 0);
            low = s;
        } else {
            high -= more + (low + Long.MIN_VALUE < less + Long.MIN_VALUE ? 1 : 0);
            low -= less;
            if (high < 0) {
                minus = !minus;
                low = -low;
                high = ~high + (low == 0 ? 1 : 0);
            }
        }
        if ((high | low) == 0) return 0;
        if (high == 0) {
            high = low;
            low = 0;
            e -= 64;
        }
        int z = Mem.zeros(high);
        if (z > 0) {
            high = high << z | low >>> 64 - z;
            low <<= z;
        }
        long r = Parse.pack(high, low == -1 ? -2 : low, e + 127 - z, 52, 1075, 0x7FF0000000000000L);
        return Mem.real(minus ? r | Long.MIN_VALUE : r);
    }

    // x = whole(x) * 2^power(x), with a whole number of 53 bits.
    static long whole(double x) {
        long v = Mem.bits(x) & 0xFFFFFFFFFFFFFL;
        return (Mem.bits(x) >>> 52 & 0x7FF) != 0 ? v | 0x10000000000000L : v << Mem.zeros(v) - 11;
    }

    static int power(double x) {
        int e = (int) (Mem.bits(x) >>> 52) & 0x7FF;
        return e != 0 ? e - 1075 : -1074 - (Mem.zeros(Mem.bits(x) & 0xFFFFFFFFFFFFFL) - 11);
    }
}
