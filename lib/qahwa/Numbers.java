package qahwa;

class Numbers {
    
    static final int TEXT = 8208;
    static final int POWER = 8240;
    static final int BASE = 8264;
    static final int PRODUCT = 8288;
    static final int DIGITS = 8336;

    static int text(int x) {
        int at = DIGITS + 24;
        int rest = x < 0 ? x : -x;
        do {
            at--;
            Mem.store8(at, '0' - rest % 10);
            rest /= 10;
        } while (rest != 0);
        return finish(x < 0, at);
    }

    static int text(long x) {
        return finish(x < 0, digits(x < 0 ? x : -x));
    }

    // Writes the digits of -x in front of DIGITS + 24, and returns where they start.
    private static int digits(long x) {
        int at = DIGITS + 24;
        // Eight at a time, because steps with an int are faster.
        while (x != (int) x) {
            long rest = x / 100000000;
            int part = (int) (x - rest * 100000000);
            for (int i = 0; i < 8; i++) {
                at--;
                Mem.store8(at, '0' - part % 10);
                part /= 10;
            }
            x = rest;
        }
        int small = (int) x;
        do {
            at--;
            Mem.store8(at, '0' - small % 10);
            small /= 10;
        } while (small != 0);
        return at;
    }

    static int finish(boolean negative, int at) {
        if (negative) {
            at--;
            Mem.store8(at, '-');
        }
        int n = DIGITS + 24 - at;
        Mem.copy(TEXT, at, n);
        return n;
    }

    // For a few bytes this is faster than the instruction. Returns the place after them.
    private static int copy(int to, int from, int n) {
        for (int i = 0; i < n; i++) Mem.store8(to + i, Mem.load8(from + i));
        return to + n;
    }

    // In base 2, 8 or 16: `shift` bits a digit, without a sign.
    static String bits(long x, int shift) {
        int at = DIGITS + 24, mask = (1 << shift) - 1;
        do {
            at--;
            Mem.store8(at, Character.forDigit((int) x & mask, 16));
            x >>>= shift;
        } while (x != 0);
        return Text.ascii(at, DIGITS + 24 - at);
    }

    static String radix(long x, int radix) {
        if (radix < 2 || radix > 36) radix = 10;
        int at = DIGITS + 24;
        boolean minus = x < 0;
        if (!minus) x = -x;
        do {
            at--;
            Mem.store8(at, Character.forDigit((int) -(x % radix), 36));
            x /= radix;
        } while (x != 0);
        if (minus) {
            at--;
            Mem.store8(at, '-');
        }
        return Text.ascii(at, DIGITS + 24 - at);
    }

    static int text(float x) {
        return real(Mem.bits(x) & 0xFFFFFFFFL, 23, 150, 0xFF, 31, 8);
    }

    static int text(double x) {
        return real(Mem.bits(x), 52, 1075, 0x7FF, 63, 3);
    }

    static int put(int at, int c) {
        Mem.store8(at, c);
        return at + 1;
    }

    static int put(String constant) {
        int n = constant.length;
        for (int i = 0; i < n; i++) Mem.store8(TEXT + i, Mem.get(constant.text(), i));
        return n;
    }

    // The powers of ten that `real` needed so far, in two parts each. Every one takes long to work out.
    private static long[] powers;

    static int real(long v, int bits, int bias, int max, int sign, int tiny) {
        boolean negative = (v >>> sign & 1) != 0;
        int exponent = (int) (v >>> bits) & max;
        long c = v & (1L << bits) - 1;
        if (exponent == max) return put(c != 0 ? "NaN" : negative ? "-Infinity" : "Infinity");
        if (exponent == 0 && c == 0) return put(negative ? "-0.0" : "0.0");
        boolean irregular = c == 0 && exponent > 1;
        int q = (exponent > 1 ? exponent : 1) - bias;
        int extra = 0;
        if (exponent != 0) {
            c |= 1L << bits;
        } else if (c < tiny) {
            c *= 10;
            extra = -1;
        }
        int k = q * 315653 - (irregular ? 131008 : 0) >> 20;
        int h = q + (-k * 1741647 >> 19) + 2;
        // `k` is from -324 to 292.
        int place = k + 324 << 1;
        if (powers == null) powers = new long[1234];
        long g0 = powers[place], g1 = powers[place + 1];
        if (g1 == 0) {
            power(-k);
            long high = pair(POWER + 16), low = pair(POWER + 8);
            g0 = high << 62 | low >>> 2;
            g0++;
            g1 = high >>> 2;
            if (g0 == 0) g1++;
            powers[place] = g0;
            powers[place + 1] = g1;
        }
        long odd = c & 1, cb = c << 2;
        long vb = scaled(g1, g0, cb << h);
        long lower = scaled(g1, g0, cb - (irregular ? 1 : 2) << h) + odd;
        long upper = scaled(g1, g0, cb + 2 << h) - odd;
        long s = vb >> 2;
        long u = s / 10 * 40, w = u + 40;
        long d;
        if (s >= 100 && lower <= u != w <= upper) {
            d = (lower <= u ? u : w) >> 2;
        } else {
            boolean down = lower <= s << 2, up = s + 1 << 2 <= upper;
            long half = vb - (4 * s + 2);
            boolean keep = down != up ? down : half < 0 || half == 0 && (s & 1) == 0;
            d = keep ? s : s + 1;
        }
        k += extra;
        if (d % 100000000 == 0) {
            d /= 100000000;
            k += 8;
        }
        while (d % 10 == 0) {
            d /= 10;
            k++;
        }
        int from = digits(-d), n = DIGITS + 24 - from;
        int at = TEXT;
        if (negative) at = put(at, '-');
        int e = k + n - 1;
        if (e < -3 || e > 6) {
            at = put(at, Mem.load8(from));
            at = put(at, '.');
            if (n == 1) at = put(at, '0');
            at = put(copy(at, from + 1, n - 1), 'E');
            if (e < 0) {
                at = put(at, '-');
                e = -e;
            }
            if (e >= 100) at = put(at, '0' + e / 100);
            if (e >= 10) at = put(at, '0' + e / 10 % 10);
            return put(at, '0' + e % 10) - TEXT;
        }
        if (e < 0) {
            at = put(at, '0');
            at = put(at, '.');
            for (; e < -1; e++) at = put(at, '0');
            return copy(at, from, n) - TEXT;
        }
        if (k >= 0) {
            at = copy(at, from, n);
            for (; k > 0; k--) at = put(at, '0');
            at = put(at, '.');
            return put(at, '0') - TEXT;
        }
        at = put(copy(at, from, e + 1), '.');
        return copy(at, from + e + 1, n - e - 1) - TEXT;
    }

    static long pair(int at) {
        return (long) Mem.load32(at + 4) << 32 | Mem.load32(at) & 0xFFFFFFFFL;
    }

    
    static long upper(long a, long b) {
        long a0 = a & 0xFFFFFFFFL, a1 = a >>> 32, b0 = b & 0xFFFFFFFFL, b1 = b >>> 32;
        long middle = a1 * b0 + (a0 * b0 >>> 32);
        long other = a0 * b1 + (middle & 0xFFFFFFFFL);
        return a1 * b1 + (middle >>> 32) + (other >>> 32);
    }

    
    static long scaled(long g1, long g0, long c) {
        long low = g1 * c;
        long sum = low + upper(g0, c);
        long high = upper(g1, c);
        if (sum + 0x8000000000000000L < low + 0x8000000000000000L) high++;
        return high << 1 | sum >>> 63 | ((sum & 0x7FFFFFFFFFFFFFFFL) != 0 ? 1 : 0);
    }

    
    static void power(int e) {
        for (int i = 0; i < 24; i += 4) {
            Mem.store32(BASE + i, e < 0 ? 0xCCCCCCCC : 0);
            Mem.store32(POWER + i, 0);
        }
        if (e >= 0) Mem.store32(BASE + 20, 0xA0000000);
        Mem.store32(POWER + 20, 0x80000000);
        if (e < 0) e = -e;
        while (true) {
            if ((e & 1) != 0) multiply(POWER);
            e >>= 1;
            if (e == 0) return;
            multiply(BASE);
        }
    }

    
    static boolean multiply(int a) {
        for (int i = 0; i < 24; i += 4) Mem.store32(PRODUCT + i, 0);
        for (int i = 0; i < 24; i += 4) {
            long x = Mem.load32(a + i) & 0xFFFFFFFFL;
            long carry = 0;
            for (int j = 0; j < 24; j += 4) {
                int to = PRODUCT + i + j;
                carry += x * (Mem.load32(BASE + j) & 0xFFFFFFFFL) + (Mem.load32(to) & 0xFFFFFFFFL);
                Mem.store32(to, (int) carry);
                carry >>>= 32;
            }
            Mem.store32(PRODUCT + 24 + i, (int) carry);
        }
        boolean top = Mem.load32(PRODUCT + 44) < 0;
        for (int i = 0; i < 24; i += 4) {
            int x = Mem.load32(PRODUCT + 24 + i);
            Mem.store32(a + i, top ? x : x << 1 | Mem.load32(PRODUCT + 20 + i) >>> 31);
        }
        return top;
    }

    
    static double remainder(double a, double b) {
        long x = Mem.bits(a) & 0x7FFFFFFFFFFFFFFFL, y = Mem.bits(b) & 0x7FFFFFFFFFFFFFFFL;
        long infinity = 0x7FF0000000000000L;
        if (x >= infinity || y > infinity || y == 0) return 0.0 / 0.0;
        if (x < y) return a;
        int ex = (int) (x >>> 52), ey = (int) (y >>> 52);
        x &= 0xFFFFFFFFFFFFFL;
        y &= 0xFFFFFFFFFFFFFL;
        if (ex == 0) ex = 1; else x |= 0x10000000000000L;
        if (ey == 0) ey = 1; else y |= 0x10000000000000L;
        x %= y;
        while (ex > ey && x != 0) {
            int step = ex - ey < 10 ? ex - ey : 10;
            x = (x << step) % y;
            ex -= step;
        }
        while (x != 0 && x < 0x10000000000000L && ey > 1) {
            x <<= 1;
            ey--;
        }
        if (x >= 0x10000000000000L) x += (long) (ey - 1) << 52;
        return Mem.real(x | Mem.bits(a) & 0x8000000000000000L);
    }
}
