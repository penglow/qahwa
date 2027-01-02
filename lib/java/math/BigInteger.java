package java.math;

public class BigInteger extends Number implements Comparable<BigInteger> {
    private static final long MASK = 0xFFFFFFFFL;
    private static final int[] EMPTY = new int[0];

    public static final BigInteger ZERO = new BigInteger(0, EMPTY);
    public static final BigInteger ONE = valueOf(1);
    public static final BigInteger TWO = valueOf(2);
    public static final BigInteger TEN = valueOf(10);

    final int signum;
    // Little-endian unsigned magnitude with no trailing zero words.
    final int[] mag;

    private BigInteger(int signum, int[] mag) {
        this.signum = mag.length == 0 ? 0 : signum;
        this.mag = mag;
    }

    static BigInteger of(int signum, int[] mag) {
        int n = stripLen(mag);
        if (n == 0) return ZERO;
        return new BigInteger(signum, n == mag.length ? mag : trim(mag, n));
    }

    private static int stripLen(int[] a) {
        int n = a.length;
        while (n > 0 && a[n - 1] == 0) n--;
        return n;
    }

    private static int[] trim(int[] a, int n) {
        int[] r = new int[n];
        System.arraycopy(a, 0, r, 0, n);
        return r;
    }

    public static BigInteger valueOf(long val) {
        if (val == 0) return ZERO;
        int sig = val < 0 ? -1 : 1;
        long v = val < 0 ? -val : val;
        int hi = (int) (v >>> 32);
        return new BigInteger(sig, hi == 0 ? new int[] { (int) v } : new int[] { (int) v, hi });
    }

    // The magnitude of a two's-complement byte range.
    private static int[] magnitudeOf(byte[] b, int off, int len) {
        if (b[off] >= 0) return fromBigEndianBytes(b, off, len);
        byte[] t = new byte[len];
        int carry = 1;
        for (int i = len - 1; i >= 0; i--) {
            int v = (~b[off + i] & 0xFF) + carry;
            t[i] = (byte) v;
            carry = v >>> 8;
        }
        return fromBigEndianBytes(t, 0, len);
    }

    public BigInteger(byte[] val) {
        if (val.length == 0) Fail.raise(new NumberFormatException("Zero length BigInteger"), "");
        int[] m = magnitudeOf(val, 0, val.length);
        this.signum = m.length == 0 ? 0 : val[0] < 0 ? -1 : 1;
        this.mag = m;
    }

    public BigInteger(byte[] val, int off, int len) {
        Objects.checkFromIndexSize(off, len, val.length);
        if (len == 0) {
            if (val.length == 0) Fail.raise(new NumberFormatException("Zero length BigInteger"), "");
            this.signum = 0;
            this.mag = EMPTY;
            return;
        }
        int[] m = magnitudeOf(val, off, len);
        this.signum = m.length == 0 ? 0 : val[off] < 0 ? -1 : 1;
        this.mag = m;
    }

    public BigInteger(int signum, byte[] magnitude) {
        this(signum, magnitude, 0, magnitude.length);
    }

    public BigInteger(int signum, byte[] magnitude, int off, int len) {
        int n = magnitude.length;
        if (signum < -1 || signum > 1) Fail.raise(new NumberFormatException("Invalid signum value"), "");
        Objects.checkFromIndexSize(off, len, n);
        int[] m = fromBigEndianBytes(magnitude, off, len);
        if (m.length == 0) {
            this.signum = 0;
            this.mag = EMPTY;
            return;
        }
        if (signum == 0) Fail.raise(new NumberFormatException("signum-magnitude mismatch"), "");
        this.signum = signum;
        this.mag = m;
    }

    private static int[] fromBigEndianBytes(byte[] b, int off, int len) {
        while (len > 0 && b[off] == 0) {
            off++;
            len--;
        }
        if (len == 0) return EMPTY;
        int words = (len + 3) >>> 2;
        int[] m = new int[words];
        int pos = off + len;
        for (int i = 0; i < words; i++) {
            int w = 0;
            for (int s = 0; s < 32 && pos > off; s += 8) {
                w |= (b[--pos] & 0xFF) << s;
            }
            m[i] = w;
        }
        return m;
    }

    public BigInteger(String val) {
        this(val, 10);
    }

    public BigInteger(String val, int radix) {
        int len = val.length();
        if (radix < Character.MIN_RADIX || radix > Character.MAX_RADIX) {
            Fail.raise(new NumberFormatException("Radix out of range"), "");
        }
        if (len == 0) Fail.raise(new NumberFormatException("Zero length BigInteger"), "");
        int i = 0;
        int sig = 1;
        char first = val.charAt(0);
        if (first == '-' || first == '+') {
            if (len == 1) Fail.raise(new NumberFormatException("Zero length BigInteger"), "");
            if (first == '-') sig = -1;
            i = 1;
        }
        for (int k = i; k < len; k++) {
            char c = val.charAt(k);
            if (c == '-' || c == '+') Fail.raise(new NumberFormatException("Illegal embedded sign character"), "");
        }
        while (i < len && Character.digit(val.charAt(i), radix) == 0) i++;
        if (i == len) {
            this.signum = 0;
            this.mag = EMPTY;
            return;
        }
        int start = i;
        int chunk = chunkDigits(radix);
        long base = powInt(radix, chunk);
        int bitsPerDigit = 32 - Integer.numberOfLeadingZeros(radix - 1);
        int estWords = (int) (((long) (len - start) * bitsPerDigit + 31) >>> 5) + 1;
        int[] acc = new int[estWords];
        int accLen = 0;
        while (i < len) {
            int end = Math.min(i + chunk, len);
            long group = 0;
            boolean full = end - i == chunk;
            long mult = full ? base : 1;
            for (; i < end; i++) {
                int d = Character.digit(val.charAt(i), radix);
                if (d < 0) {
                    String m = "For input string: \"" + val.substring(start) + "\"" + (radix == 10 ? "" : " under radix " + radix);
                    Fail.raise(new NumberFormatException(m), "");
                }
                group = group * radix + d;
                if (!full) mult *= radix;
            }
            long carry = group;
            for (int k = 0; k < accLen; k++) {
                long cur = (acc[k] & MASK) * mult + carry;
                acc[k] = (int) cur;
                carry = cur >>> 32;
            }
            if (carry != 0) acc[accLen++] = (int) carry;
        }
        this.signum = sig;
        this.mag = trim(acc, accLen);
    }

    public BigInteger(int numBits, Random rnd) {
        if (numBits < 0) Fail.argument("numBits must be non-negative");
        int n = (numBits + 31) >>> 5;
        if (n == 0) {
            this.signum = 0;
            this.mag = EMPTY;
            return;
        }
        byte[] buf = new byte[(numBits + 7) >>> 3];
        rnd.nextBytes(buf);
        int[] m = fromBigEndianBytes(buf, 0, buf.length);
        int topBits = numBits & 31;
        if (topBits != 0 && m.length == n) m[n - 1] &= (1 << topBits) - 1;
        int len = stripLen(m);
        this.signum = len == 0 ? 0 : 1;
        this.mag = len == 0 ? EMPTY : len == m.length ? m : trim(m, len);
    }

    public BigInteger(int bitLength, int certainty, Random rnd) {
        BigInteger p = probablePrime(bitLength, certainty, rnd);
        this.signum = p.signum;
        this.mag = p.mag;
    }

    public static BigInteger probablePrime(int bitLength, Random rnd) {
        return probablePrime(bitLength, 100, rnd);
    }

    private static BigInteger probablePrime(int bitLength, int certainty, Random rnd) {
        if (bitLength < 2) Fail.arithmetic("bitLength < 2");
        int words = (bitLength + 31) >>> 5;
        int top = bitLength & 31;
        if (top == 0) top = 32;
        while (true) {
            int[] m = new int[words];
            for (int i = words - 1; i >= 0; i--) m[i] = rnd.nextInt();
            m[words - 1] &= top == 32 ? -1 : (1 << top) - 1;
            m[words - 1] |= 1 << (top - 1);
            if (bitLength > 2) m[0] |= 1;
            BigInteger c = of(1, m);
            if (bitLength < 4) return c;
            if (bitLength >= 7 && hasSmallFactor(c)) continue;
            if (primeToCertainty(c, certainty, rnd)) return c;
        }
    }

    private static boolean hasSmallFactor(BigInteger n) {
        for (int i = 0; i < 12; i++) {
            if (n.remainder(valueOf(SMALL_PRIMES[i])).signum() == 0) return true;
        }
        return false;
    }

    private static boolean primeToCertainty(BigInteger n, int certainty, Random rnd) {
        if (certainty <= 0) return true;
        BigInteger nMinus1 = n.subtract(ONE);
        int s = nMinus1.getLowestSetBit();
        BigInteger d = nMinus1.shiftRight(s);
        int rounds = (certainty + 1) >>> 1;
        if (rounds > 50) rounds = 50;
        for (int i = 0; i < rounds; i++) {
            BigInteger a;
            do {
                a = new BigInteger(n.bitLength(), rnd);
            } while (a.compareTo(TWO) < 0 || a.compareTo(n) >= 0);
            BigInteger x = a.modPow(d, n);
            if (x.equals(ONE) || x.equals(nMinus1)) continue;
            boolean ok = false;
            for (int r = 1; r < s; r++) {
                x = x.multiply(x).remainder(n);
                if (x.equals(nMinus1)) {
                    ok = true;
                    break;
                }
            }
            if (!ok) return false;
        }
        return true;
    }

    private static int chunkDigits(int radix) {
        long limit = MASK;
        long p = radix;
        int k = 1;
        while (p <= limit / radix) {
            p *= radix;
            k++;
        }
        return k;
    }

    private static long powInt(int base, int exp) {
        long r = 1;
        for (int i = 0; i < exp; i++) r *= base;
        return r;
    }

    public int signum() {
        return signum;
    }

    public BigInteger abs() {
        return signum < 0 ? new BigInteger(1, mag) : this;
    }

    public BigInteger negate() {
        return signum == 0 ? this : new BigInteger(-signum, mag);
    }

    public BigInteger min(BigInteger val) {
        return compareTo(val) < 0 ? this : val;
    }

    public BigInteger max(BigInteger val) {
        return compareTo(val) > 0 ? this : val;
    }

    public int compareTo(BigInteger val) {
        if (signum != val.signum) return signum < val.signum ? -1 : 1;
        if (signum == 0) return 0;
        int c = compareMag(mag, val.mag);
        return signum > 0 ? c : -c;
    }

    static int compareMag(int[] a, int[] b) {
        if (a.length != b.length) return a.length < b.length ? -1 : 1;
        for (int i = a.length - 1; i >= 0; i--) {
            if (a[i] != b[i]) return Integer.compareUnsigned(a[i], b[i]);
        }
        return 0;
    }

    public boolean equals(Object x) {
        if (x == this) return true;
        if (!(x instanceof BigInteger)) return false;
        BigInteger o = (BigInteger) x;
        if (signum != o.signum || mag.length != o.mag.length) return false;
        for (int i = 0; i < mag.length; i++) {
            if (mag[i] != o.mag[i]) return false;
        }
        return true;
    }

    public int hashCode() {
        int h = 0;
        for (int i = mag.length - 1; i >= 0; i--) h = 31 * h + mag[i];
        return h * signum;
    }

    public BigInteger add(BigInteger val) {
        if (val.signum == 0) return this;
        if (signum == 0) return val;
        if (signum == val.signum) return of(signum, addMag(mag, val.mag));
        int cmp = compareMag(mag, val.mag);
        if (cmp == 0) return ZERO;
        return cmp > 0 ? of(signum, subMag(mag, val.mag)) : of(val.signum, subMag(val.mag, mag));
    }

    public BigInteger subtract(BigInteger val) {
        if (val.signum == 0) return this;
        if (signum == 0) return val.negate();
        if (signum != val.signum) return of(signum, addMag(mag, val.mag));
        int cmp = compareMag(mag, val.mag);
        if (cmp == 0) return ZERO;
        return cmp > 0 ? of(signum, subMag(mag, val.mag)) : of(-signum, subMag(val.mag, mag));
    }

    static int[] addMag(int[] a, int[] b) {
        if (a.length < b.length) {
            int[] t = a;
            a = b;
            b = t;
        }
        int n = a.length, m = b.length;
        int[] r = new int[n];
        long carry = 0;
        int i = 0;
        for (; i < m; i++) {
            carry += (a[i] & MASK) + (b[i] & MASK);
            r[i] = (int) carry;
            carry >>>= 32;
        }
        for (; i < n; i++) {
            carry += a[i] & MASK;
            r[i] = (int) carry;
            carry >>>= 32;
        }
        if (carry != 0) {
            int[] g = new int[n + 1];
            System.arraycopy(r, 0, g, 0, n);
            g[n] = (int) carry;
            return g;
        }
        return r;
    }

    static int[] subMag(int[] big, int[] small) {
        int n = big.length, m = small.length;
        int[] r = new int[n];
        long borrow = 0;
        int i = 0;
        for (; i < m; i++) {
            long diff = (big[i] & MASK) - (small[i] & MASK) - borrow;
            r[i] = (int) diff;
            borrow = diff < 0 ? 1 : 0;
        }
        for (; i < n; i++) {
            long diff = (big[i] & MASK) - borrow;
            r[i] = (int) diff;
            borrow = diff < 0 ? 1 : 0;
        }
        return r;
    }

    public BigInteger multiply(BigInteger val) {
        if (signum == 0 || val.signum == 0) return ZERO;
        return of(signum == val.signum ? 1 : -1, mulMag(mag, val.mag));
    }

    public BigInteger parallelMultiply(BigInteger val) {
        return multiply(val);
    }

    static int[] mulMag(int[] a, int[] b) {
        int[] r = a.length >= 80 && b.length >= 80 ? karatsuba(a, b) : schoolbook(a, b);
        int n = stripLen(r);
        return n == 0 ? EMPTY : n == r.length ? r : trim(r, n);
    }

    static int[] schoolbook(int[] a, int[] b) {
        // The longer number in the inner loop, which costs less for each word.
        if (a.length > b.length) return schoolbook(b, a);
        int n = a.length, m = b.length;
        if (n == 0 || m == 0) return EMPTY;
        int[] r = new int[n + m];
        for (int i = 0; i < n; i++) {
            long ai = a[i] & MASK;
            long carry = 0;
            for (int j = 0; j < m; j++) {
                long cur = ai * (b[j] & MASK) + (r[i + j] & MASK) + carry;
                r[i + j] = (int) cur;
                carry = cur >>> 32;
            }
            r[i + m] = (int) carry;
        }
        return r;
    }

    static int[] karatsuba(int[] a, int[] b) {
        int half = ((a.length > b.length ? a.length : b.length) + 1) >>> 1;
        int[] a0 = slice(a, 0, half), a1 = slice(a, half, a.length);
        int[] b0 = slice(b, 0, half), b1 = slice(b, half, b.length);
        int[] z0 = mulMag(a0, b0);
        int[] z2 = a1.length == 0 || b1.length == 0 ? EMPTY : mulMag(a1, b1);
        int[] z1 = mulMag(addMag(a0, a1), addMag(b0, b1));
        z1 = subMag(subMag(z1, z0), z2);
        int[] r = new int[a.length + b.length];
        addInto(r, z0, 0);
        addInto(r, z1, half);
        addInto(r, z2, half << 1);
        return r;
    }

    static int[] slice(int[] a, int from, int to) {
        if (from >= a.length || from >= to) return EMPTY;
        if (to > a.length) to = a.length;
        int n = to - from;
        while (n > 0 && a[from + n - 1] == 0) n--;
        if (n <= 0) return EMPTY;
        int[] r = new int[n];
        System.arraycopy(a, from, r, 0, n);
        return r;
    }

    static void addInto(int[] r, int[] a, int off) {
        int len = stripLen(a);
        long carry = 0;
        int i = 0;
        for (; i < len; i++) {
            carry += (r[off + i] & MASK) + (a[i] & MASK);
            r[off + i] = (int) carry;
            carry >>>= 32;
        }
        for (int k = off + i; carry != 0 && k < r.length; k++) {
            carry += r[k] & MASK;
            r[k] = (int) carry;
            carry >>>= 32;
        }
    }

    public BigInteger divide(BigInteger val) {
        return divideAndRemainder(val)[0];
    }

    public BigInteger remainder(BigInteger val) {
        return divideAndRemainder(val)[1];
    }

    public BigInteger[] divideAndRemainder(BigInteger val) {
        if (val.mag.length == 0) Fail.arithmetic("BigInteger divide by zero");
        if (signum == 0) return new BigInteger[] { ZERO, ZERO };
        int cmp = compareMag(mag, val.mag);
        if (cmp < 0) return new BigInteger[] { ZERO, this };
        if (cmp == 0) return new BigInteger[] { signum == val.signum ? ONE : ONE.negate(), ZERO };
        int[][] qr = divMag(mag, val.mag);
        return new BigInteger[] {
            of(signum == val.signum ? 1 : -1, qr[0]),
            of(signum, qr[1])
        };
    }

    // Knuth's Algorithm D on little-endian unsigned magnitudes.
    static int[][] divMag(int[] u, int[] v) {
        int m = u.length, n = v.length;
        if (n == 1) {
            long d = v[0] & MASK;
            int[] q = new int[m];
            long rem = 0;
            for (int i = m - 1; i >= 0; i--) {
                long cur = (rem << 32) | (u[i] & MASK);
                q[i] = (int) Long.divideUnsigned(cur, d);
                rem = Long.remainderUnsigned(cur, d);
            }
            return new int[][] { q, rem == 0 ? EMPTY : new int[] { (int) rem } };
        }
        int shift = Integer.numberOfLeadingZeros(v[n - 1]);
        int[] un = new int[m + 1];
        int[] vn = new int[n];
        if (shift > 0) {
            for (int i = m - 1; i >= 0; i--) {
                un[i + 1] |= u[i] >>> (32 - shift);
                un[i] = u[i] << shift;
            }
            for (int i = n - 1; i > 0; i--) {
                vn[i] = (v[i] << shift) | (v[i - 1] >>> (32 - shift));
            }
            vn[0] = v[0] << shift;
        } else {
            System.arraycopy(u, 0, un, 0, m);
            System.arraycopy(v, 0, vn, 0, n);
        }
        int[] q = new int[m - n + 1];
        long vnTop = vn[n - 1] & MASK;
        long vnNext = vn[n - 2] & MASK;
        for (int j = m - n; j >= 0; j--) {
            long num = ((un[j + n] & MASK) << 32) | (un[j + n - 1] & MASK);
            long qhat = Long.divideUnsigned(num, vnTop);
            long rhat = Long.remainderUnsigned(num, vnTop);
            long unPrev = un[j + n - 2] & MASK;
            while (qhat >= (1L << 32) || Long.compareUnsigned(qhat * vnNext, (rhat << 32) | unPrev) > 0) {
                qhat--;
                rhat += vnTop;
                if (rhat >= (1L << 32)) break;
            }
            long borrow = 0;
            for (int i = 0; i < n; i++) {
                long p = qhat * (vn[i] & MASK);
                long t = (un[j + i] & MASK) - borrow - (p & MASK);
                un[j + i] = (int) t;
                borrow = (p >>> 32) - (t >> 32);
            }
            long t = (un[j + n] & MASK) - borrow;
            un[j + n] = (int) t;
            if (t < 0) {
                qhat--;
                long carry = 0;
                for (int i = 0; i < n; i++) {
                    long s = (un[j + i] & MASK) + (vn[i] & MASK) + carry;
                    un[j + i] = (int) s;
                    carry = s >>> 32;
                }
                un[j + n] += (int) carry;
            }
            q[j] = (int) qhat;
        }
        int[] rem = new int[n];
        if (shift > 0) {
            for (int i = 0; i < n - 1; i++) {
                rem[i] = (un[i] >>> shift) | (un[i + 1] << (32 - shift));
            }
            rem[n - 1] = un[n - 1] >>> shift;
        } else {
            System.arraycopy(un, 0, rem, 0, n);
        }
        return new int[][] { q, rem };
    }

    public BigInteger mod(BigInteger m) {
        if (m.signum <= 0) Fail.arithmetic("BigInteger: modulus not positive");
        BigInteger r = remainder(m);
        return r.signum < 0 ? r.add(m) : r;
    }

    public BigInteger gcd(BigInteger val) {
        if (val.signum == 0) return abs();
        if (signum == 0) return val.abs();
        BigInteger a = abs(), b = val.abs();
        while (b.signum != 0) {
            BigInteger t = a.remainder(b);
            a = b;
            b = t;
        }
        return a;
    }

    public BigInteger modInverse(BigInteger m) {
        if (m.signum <= 0) Fail.arithmetic("BigInteger: modulus not positive");
        if (m.equals(ONE)) return ZERO;
        BigInteger t = ZERO, newT = ONE;
        BigInteger r = m, newR = mod(m);
        while (newR.signum != 0) {
            BigInteger[] qr = r.divideAndRemainder(newR);
            BigInteger tmp = t.subtract(qr[0].multiply(newT));
            t = newT;
            newT = tmp;
            r = newR;
            newR = qr[1];
        }
        if (!r.equals(ONE)) Fail.arithmetic("BigInteger not invertible.");
        return t.signum < 0 ? t.add(m) : t;
    }

    public BigInteger pow(int exponent) {
        if (exponent < 0) Fail.arithmetic("Negative exponent");
        if (exponent == 0) return ONE;
        if (signum == 0) return ZERO;
        if (exponent == 1) return this;
        if ((long) (bitLength() - 1) * exponent + 1 > Integer.MAX_VALUE) Fail.arithmetic("BigInteger would overflow supported range");
        BigInteger base = this;
        BigInteger res = ONE;
        while (exponent > 0) {
            if ((exponent & 1) != 0) res = res.multiply(base);
            exponent >>>= 1;
            if (exponent > 0) base = base.multiply(base);
        }
        return res;
    }

    public BigInteger modPow(BigInteger exponent, BigInteger m) {
        if (m.signum <= 0) Fail.arithmetic("BigInteger: modulus not positive");
        if (m.equals(ONE)) return ZERO;
        if (exponent.signum == 0) return ONE;
        boolean inv = exponent.signum < 0;
        BigInteger exp = inv ? exponent.negate() : exponent;
        BigInteger base = inv ? modInverse(m) : mod(m);
        BigInteger res = ONE;
        int bits = exp.bitLength();
        for (int i = bits - 1; i >= 0; i--) {
            res = res.multiply(res).remainder(m);
            if (exp.testBit(i)) res = res.multiply(base).remainder(m);
        }
        return res;
    }

    public BigInteger sqrt() {
        if (signum < 0) Fail.arithmetic("Negative BigInteger");
        if (signum == 0) return ZERO;
        BigInteger x = ONE.shiftLeft((bitLength() + 1) >>> 1);
        while (true) {
            BigInteger y = x.add(this.divide(x)).shiftRight(1);
            if (y.compareTo(x) >= 0) return x;
            x = y;
        }
    }

    public BigInteger[] sqrtAndRemainder() {
        BigInteger s = sqrt();
        return new BigInteger[] { s, this.subtract(s.multiply(s)) };
    }

    public BigInteger shiftLeft(int n) {
        if (n == 0 || signum == 0) return this;
        if (n < 0) {
            if (n == Integer.MIN_VALUE) return signum < 0 ? ONE.negate() : ZERO;
            return shiftRight(-n);
        }
        if ((long) bitLength() + n > Integer.MAX_VALUE) Fail.arithmetic("BigInteger would overflow supported range");
        int words = n >>> 5;
        int bits = n & 31;
        int newLen = mag.length + words + (bits == 0 ? 0 : 1);
        int[] r = new int[newLen];
        if (bits == 0) {
            System.arraycopy(mag, 0, r, words, mag.length);
        } else {
            int carry = 0;
            for (int i = 0; i < mag.length; i++) {
                int w = mag[i];
                r[i + words] = (w << bits) | carry;
                carry = w >>> (32 - bits);
            }
            r[mag.length + words] = carry;
        }
        return of(signum, r);
    }

    public BigInteger shiftRight(int n) {
        if (n == 0 || signum == 0) return this;
        if (n < 0) {
            if (n == Integer.MIN_VALUE) Fail.arithmetic("BigInteger would overflow supported range");
            return shiftLeft(-n);
        }
        int words = n >>> 5;
        int bits = n & 31;
        if (words >= mag.length) return signum < 0 ? ONE.negate() : ZERO;
        int newLen = mag.length - words;
        int[] r = new int[newLen];
        if (bits == 0) {
            System.arraycopy(mag, words, r, 0, newLen);
        } else {
            for (int i = 0; i < newLen - 1; i++) {
                r[i] = (mag[i + words] >>> bits) | (mag[i + words + 1] << (32 - bits));
            }
            r[newLen - 1] = mag[mag.length - 1] >>> bits;
        }
        BigInteger res = of(signum, r);
        if (signum < 0) {
            boolean lost = false;
            for (int i = 0; i < words && !lost; i++) lost = mag[i] != 0;
            if (!lost && bits > 0) lost = (mag[words] & ((1 << bits) - 1)) != 0;
            if (lost) res = res.subtract(ONE);
        }
        return res;
    }

    private int firstNonZeroWord() {
        int i = 0;
        while (i < mag.length && mag[i] == 0) i++;
        return i;
    }

    private int twosWord(int i, int fnz) {
        int w = i < mag.length ? mag[i] : 0;
        if (signum >= 0) return w;
        return i < fnz ? 0 : i == fnz ? -w : ~w;
    }

    private int intLength() {
        return mag.length;
    }

    private BigInteger bitOp(BigInteger val, int op) {
        int vlen = val.intLength();
        int len = Math.max(mag.length, vlen) + 1;
        int fnzA = signum < 0 ? firstNonZeroWord() : 0;
        int fnzB = val.signum < 0 ? val.firstNonZeroWord() : 0;
        int[] r = new int[len];
        for (int i = 0; i < len; i++) {
            int a = twosWord(i, fnzA);
            int b = val.twosWord(i, fnzB);
            r[i] = op == 0 ? (a & b) : op == 1 ? (a | b) : op == 2 ? (a ^ b) : (a & ~b);
        }
        return fromTwosWords(r, r[len - 1] < 0);
    }

    private static BigInteger fromTwosWords(int[] r, boolean neg) {
        if (!neg) return of(1, r);
        int carry = 1;
        for (int i = 0; i < r.length; i++) {
            long v = (~r[i] & MASK) + carry;
            r[i] = (int) v;
            carry = (int) (v >>> 32);
        }
        return of(-1, r);
    }

    public BigInteger and(BigInteger val) {
        return bitOp(val, 0);
    }

    public BigInteger or(BigInteger val) {
        return bitOp(val, 1);
    }

    public BigInteger xor(BigInteger val) {
        return bitOp(val, 2);
    }

    public BigInteger andNot(BigInteger val) {
        return bitOp(val, 3);
    }

    public BigInteger not() {
        return negate().subtract(ONE);
    }

    public boolean testBit(int n) {
        if (n < 0) Fail.arithmetic("Negative bit address");
        int w = n >>> 5;
        return (twosWord(w, signum < 0 ? firstNonZeroWord() : 0) & (1 << (n & 31))) != 0;
    }

    public BigInteger setBit(int n) {
        if (n < 0) Fail.arithmetic("Negative bit address");
        return or(ONE.shiftLeft(n));
    }

    public BigInteger clearBit(int n) {
        if (n < 0) Fail.arithmetic("Negative bit address");
        return andNot(ONE.shiftLeft(n));
    }

    public BigInteger flipBit(int n) {
        if (n < 0) Fail.arithmetic("Negative bit address");
        return xor(ONE.shiftLeft(n));
    }

    public int bitLength() {
        if (signum == 0) return 0;
        int n = mag.length;
        int magBits = ((n - 1) << 5) + (32 - Integer.numberOfLeadingZeros(mag[n - 1]));
        if (signum > 0) return magBits;
        boolean pow2 = Integer.bitCount(mag[n - 1]) == 1;
        for (int i = 0; i < n - 1 && pow2; i++) pow2 = mag[i] == 0;
        return pow2 ? magBits - 1 : magBits;
    }

    public int bitCount() {
        if (signum == 0) return 0;
        if (signum < 0) return not().bitCount();
        int count = 0;
        for (int w : mag) count += Integer.bitCount(w);
        return count;
    }

    public int getLowestSetBit() {
        if (signum == 0) return -1;
        int fnz = firstNonZeroWord();
        return (fnz << 5) + Integer.numberOfTrailingZeros(mag[fnz]);
    }

    private static final int[] SMALL_PRIMES = {
        3, 5, 7, 11, 13, 17, 19, 23, 29, 31, 37, 41, 43, 47, 53, 59, 61, 67, 71, 73, 79, 83, 89, 97
    };

    public boolean isProbablePrime(int certainty) {
        if (certainty <= 0) return true;
        BigInteger n = abs();
        if (n.compareTo(TWO) < 0) return false;
        if (n.equals(TWO)) return true;
        if (!n.testBit(0)) return false;
        for (int p : SMALL_PRIMES) {
            BigInteger bp = valueOf(p);
            if (n.equals(bp)) return true;
            if (n.remainder(bp).signum == 0) return false;
        }
        BigInteger nMinus1 = n.subtract(ONE);
        int s = nMinus1.getLowestSetBit();
        BigInteger d = nMinus1.shiftRight(s);
        int rounds = Math.max(1, (certainty + 1) >>> 1);
        if (rounds > 50) rounds = 50;
        int[] det = { 2, 3, 5, 7, 11, 13, 17, 19, 23, 29, 31, 37 };
        Random rnd = null;
        for (int i = 0; i < rounds; i++) {
            BigInteger a;
            if (i < det.length) {
                a = valueOf(det[i]);
                if (a.compareTo(nMinus1) >= 0) continue;
            } else {
                if (rnd == null) rnd = new Random(0x9E3779B97F4A7C15L ^ n.hashCode());
                do {
                    a = new BigInteger(n.bitLength(), rnd);
                } while (a.compareTo(TWO) < 0 || a.compareTo(nMinus1) >= 0);
            }
            BigInteger x = a.modPow(d, n);
            if (x.equals(ONE) || x.equals(nMinus1)) continue;
            boolean ok = false;
            for (int r = 1; r < s; r++) {
                x = x.multiply(x).remainder(n);
                if (x.equals(nMinus1)) {
                    ok = true;
                    break;
                }
            }
            if (!ok) return false;
        }
        return true;
    }

    public BigInteger nextProbablePrime() {
        if (signum < 0) Fail.arithmetic("start < 0: " + this);
        if (compareTo(TWO) < 0) return TWO;
        BigInteger c = testBit(0) ? add(TWO) : add(ONE);
        while (!c.isProbablePrime(100)) c = c.add(TWO);
        return c;
    }

    public byte[] toByteArray() {
        int byteLen = bitLength() / 8 + 1;
        byte[] r = new byte[byteLen];
        int fnz = signum < 0 ? firstNonZeroWord() : 0;
        for (int i = 0; i < byteLen; i++) {
            int w = twosWord(i >>> 2, fnz);
            r[byteLen - 1 - i] = (byte) (w >>> ((i & 3) << 3));
        }
        return r;
    }

    public int intValue() {
        return twosWord(0, signum < 0 ? firstNonZeroWord() : 0);
    }

    public long longValue() {
        int fnz = signum < 0 ? firstNonZeroWord() : 0;
        return ((long) twosWord(1, fnz) << 32) | (twosWord(0, fnz) & MASK);
    }

    public int intValueExact() {
        if (mag.length <= 1 && bitLength() <= 31) return intValue();
        Fail.arithmetic("BigInteger out of int range");
        return 0;
    }

    public long longValueExact() {
        if (mag.length <= 2 && bitLength() <= 63) return longValue();
        Fail.arithmetic("BigInteger out of long range");
        return 0;
    }

    public short shortValueExact() {
        if (bitLength() <= 15) return shortValue();
        Fail.arithmetic("BigInteger out of short range");
        return 0;
    }

    public byte byteValueExact() {
        if (bitLength() <= 7) return byteValue();
        Fail.arithmetic("BigInteger out of byte range");
        return 0;
    }

    public float floatValue() {
        return Float.parseFloat(toString());
    }

    public double doubleValue() {
        return Double.parseDouble(toString());
    }

    public String toString() {
        return toString(10);
    }

    public String toString(int radix) {
        if (signum == 0) return "0";
        if (radix < Character.MIN_RADIX || radix > Character.MAX_RADIX) radix = 10;
        int chunk = chunkDigits(radix);
        long base = powInt(radix, chunk);
        int[] cur = trim(mag, mag.length);
        int curLen = cur.length;
        String[] parts = new String[Math.max(4, curLen * 2)];
        int nParts = 0;
        while (curLen > 0) {
            long rem = 0;
            for (int i = curLen - 1; i >= 0; i--) {
                long v = (rem << 32) | (cur[i] & MASK);
                cur[i] = (int) Long.divideUnsigned(v, base);
                rem = Long.remainderUnsigned(v, base);
            }
            while (curLen > 0 && cur[curLen - 1] == 0) curLen--;
            String s = Long.toString(rem, radix);
            if (nParts == parts.length) {
                String[] grown = new String[parts.length * 2];
                System.arraycopy(parts, 0, grown, 0, nParts);
                parts = grown;
            }
            parts[nParts++] = s;
        }
        StringBuilder sb = new StringBuilder(nParts * chunk + 1);
        if (signum < 0) sb.append('-');
        sb.append(parts[nParts - 1]);
        for (int i = nParts - 2; i >= 0; i--) {
            String p = parts[i];
            for (int z = p.length(); z < chunk; z++) sb.append('0');
            sb.append(p);
        }
        return sb.toString();
    }
}
