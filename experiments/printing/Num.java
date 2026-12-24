/** Shortest decimal text for double and float, and back, with no tables. */
final class Num {
    // 192-bit mantissa, top bit set, limb 0 lowest. The exponent follows from log2p10.
    private static final int N = 6;
    private static final long M = 0xFFFFFFFFL;
    static int cachedE = Integer.MIN_VALUE;
    static long gHi, gLo;
    /** 1 if the last mul had to shift, that is, if the product of the mantissas was below 2. */
    static int shifted;

    /** floor(log2(10^e)) */
    static int log2p10(int e) { return e * 1741647 >> 19; }

    /** Upper 192 bits of a*b, normalized. */
    static int[] mul(int[] a, int[] b) {
        int[] r = new int[2 * N];
        for (int i = 0; i < N; i++) {
            long carry = 0;
            for (int j = 0; j < N; j++) {
                long t = (a[i] & M) * (b[j] & M) + (r[i + j] & M) + carry;
                r[i + j] = (int) t;
                carry = t >>> 32;
            }
            r[i + N] = (int) carry;
        }
        int s = shifted = r[2 * N - 1] < 0 ? 0 : 1;
        int[] m = new int[N];
        for (int i = 0; i < N; i++)
            m[i] = s == 0 ? r[i + N] : r[i + N] << 1 | r[i + N - 1] >>> 31;
        return m;
    }

    /** Mantissa of 10^e, by repeated squaring of 10 or 1/10. */
    static int[] pow10(int e) {
        int[] b = new int[N], r = new int[N];
        r[N - 1] = 1 << 31;
        if (e < 0) { java.util.Arrays.fill(b, 0xCCCCCCCC); e = -e; }
        else b[N - 1] = 0xA0000000;
        while (true) {
            if ((e & 1) != 0) r = mul(r, b);
            if ((e >>= 1) == 0) return r;
            b = mul(b, b);
        }
    }

    static long pair(int[] m, int i) { return (long) m[i + 1] << 32 | m[i] & M; }

    /** Sets g = floor(10^e * 2^(125 - floor(log2 10^e))) + 1, 126 bits. */
    static void setG(int e) {
        if (e == cachedE) return;
        int[] m = pow10(e);
        long hi = pair(m, 4), lo = pair(m, 2);
        gLo = (hi << 62 | lo >>> 2) + 1;
        gHi = (hi >>> 2) + (gLo == 0 ? 1 : 0);
        cachedE = e;
    }

    static long mulHi(long a, long b) {
        long al = a & M, ah = a >>> 32, bl = b & M, bh = b >>> 32;
        long t = al * bh + (al * bl >>> 32), u = ah * bl + (t & M);
        return ah * bh + (t >>> 32) + (u >>> 32);
    }

    /** g * cp / 2^127, rounded to odd. */
    static long rop(long cp) {
        long lo = gHi * cp, hi = mulHi(gHi, cp), x = mulHi(gLo, cp);
        lo += x;
        if (Long.compareUnsigned(lo, x) < 0) hi++;
        return hi << 1 | lo >>> 63 | ((lo & Long.MAX_VALUE) != 0 ? 1 : 0);
    }

    static String toString(double v) {
        long b = Double.doubleToRawLongBits(v);
        return text(b < 0, (int) (b >>> 52) & 0x7FF, b & (1L << 52) - 1, 52, 1075, 0x7FF, 3);
    }

    static String toString(float v) {
        int b = Float.floatToRawIntBits(v);
        return text(b < 0, b >>> 23 & 0xFF, b & (1 << 23) - 1, 23, 150, 0xFF, 8);
    }

    private static String text(boolean neg, int be, long c, int bits, int bias, int max, int tiny) {
        if (be == max) return c != 0 ? "NaN" : neg ? "-Infinity" : "Infinity";
        String sign = neg ? "-" : "";
        if (be == 0 && c == 0) return sign + "0.0";
        boolean irregular = c == 0 && be > 1;
        int q = Math.max(be, 1) - bias, dk = 0;
        if (be != 0) c |= 1L << bits;
        else if (c < tiny) { c *= 10; dk = -1; }   // so that two digits are always available

        int k = q * 315653 - (irregular ? 131008 : 0) >> 20;
        int h = q + log2p10(-k) + 2;
        setG(-k);
        long out = c & 1, cb = c << 2;
        long vb = rop(cb << h);
        long lo = rop(cb - (irregular ? 1 : 2) << h) + out, hi = rop(cb + 2 << h) - out;
        long s = vb >> 2, f;
        long u = s / 10 * 40, w = u + 40;
        if (s >= 100 && (lo <= u) != (w <= hi)) f = (lo <= u ? u : w) >> 2;
        else {
            boolean uin = lo <= s << 2, win = (s + 1 << 2) <= hi;
            long cmp = vb - (4 * s + 2);
            f = (uin != win ? uin : cmp < 0 || cmp == 0 && (s & 1) == 0) ? s : s + 1;
        }
        k += dk;
        while (f % 10 == 0) { f /= 10; k++; }

        String d = Long.toString(f);
        int n = d.length(), e = k + n - 1;
        if (e < -3 || e > 6)
            return sign + d.charAt(0) + "." + (n == 1 ? "0" : d.substring(1)) + "E" + e;
        if (e < 0) return sign + "0." + "0".repeat(-e - 1) + d;
        if (k >= 0) return sign + d + "0".repeat(k) + ".0";
        return sign + d.substring(0, e + 1) + "." + d.substring(e + 1);
    }

    static double parseDouble(String s) { return Double.longBitsToDouble(parse(s, 52, 1075, 0x7FF, 63)); }
    static float parseFloat(String s) { return Float.intBitsToFloat((int) parse(s, 23, 150, 0xFF, 31)); }

    /** Decimal text to IEEE bits. Hexadecimal text is not handled. */
    private static long parse(String t, int bits, int bias, int max, int signBit) {
        t = t.trim();
        int i = 0, n = t.length();
        long sign = 0, inf = (long) max << bits;
        if (n > 0 && (t.charAt(0) == '-' || t.charAt(0) == '+')) { if (t.charAt(0) == '-') sign = 1L << signBit; i++; }
        if (t.startsWith("NaN", i) && n == i + 3) return inf | 1L << bits - 1;
        if (t.startsWith("Infinity", i) && n == i + 8) return sign | inf;
        long w = 0;
        int e = 0, used = 0, start = i;
        boolean dot = false, any = false, more = false;
        for (; i < n; i++) {
            char ch = t.charAt(i);
            if (ch == '.' && !dot) { dot = true; continue; }
            if (ch < '0' || ch > '9') break;
            any = true;
            if (dot) e--;
            if (used < 18) { w = w * 10 + ch - '0'; if (w != 0) used++; }
            else { e++; more |= ch != '0'; }
        }
        int end = i;
        if (!any) throw new NumberFormatException(t);
        int x = 0;
        if (i < n && (t.charAt(i) | 32) == 'e') {
            boolean neg = ++i < n && t.charAt(i) == '-';
            if (i < n && (neg || t.charAt(i) == '+')) i++;
            int from = i;
            for (; i < n && t.charAt(i) >= '0' && t.charAt(i) <= '9'; i++) x = Math.min(x * 10 + t.charAt(i) - '0', 99999999);
            if (i == from) throw new NumberFormatException(t);
            if (neg) x = -x;
        }
        if (i < n && "fFdD".indexOf(t.charAt(i)) >= 0) i++;
        if (i != n) throw new NumberFormatException(t);
        if (w == 0) return sign;
        long r = round(w, e + x, bits, bias, inf);
        if (more && r != round(w + 1, e + x, bits, bias, inf)) {
            // More than 18 digits next to a rounding boundary: compare exactly.
            var exact = new java.math.BigDecimal(t.substring(start, end)).scaleByPowerOfTen(x);
            long c = r & (1L << bits) - 1;
            int be = (int) (r >>> bits);
            if (be != 0) c |= 1L << bits;
            int q = Math.max(be, 1) - bias;
            var two = new java.math.BigDecimal(2);
            var half = new java.math.BigDecimal(2 * c + 1);
            half = q > 0 ? half.multiply(two.pow(q - 1)) : half.divide(two.pow(1 - q));
            int cmp = exact.compareTo(half);
            if (cmp > 0 || cmp == 0 && (r & 1) != 0) r++;
        }
        return sign | r;
    }

    /** The nearest value to w * 10^e, ties to even; w has at most 18 digits (or is 10^18). */
    private static long round(long w, int e, int bits, int bias, long inf) {
        if (e > 310) return inf;
        if (e < -345) return 0;
        int z = Long.numberOfLeadingZeros(w);
        int[] a = new int[N];
        a[5] = (int) (w << z >>> 32);
        a[4] = (int) (w << z);
        int[] m = mul(a, pow10(e));
        int top = 64 - z + log2p10(e) - shifted;   // value is in [2^top, 2^(top+1))
        int be = top + bias - bits;
        if (be >= (int) (inf >>> bits)) return inf;
        int drop = 63 - bits + (be < 1 ? 1 - be : 0);
        if (drop > 64) return 0;
        long hi = pair(m, 4), mid = pair(m, 2);
        long c = drop == 64 ? 0 : hi >>> drop;
        long halfBit = 1L << drop - 1, rest = hi & (halfBit << 1) - 1;
        boolean tie = rest == halfBit && mid == 0 || rest == halfBit - 1 && mid == -1;
        if (tie ? (c & 1) != 0 : Long.compareUnsigned(rest, halfBit) >= 0) c++;
        long r = be < 1 ? c : ((long) (be - 1) << bits) + c;
        return Math.min(r, inf);
    }
}
