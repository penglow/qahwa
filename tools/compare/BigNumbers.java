/**
 * Random values through every method of BigInteger, BigDecimal, MathContext and RoundingMode, with the failures
 * and their messages. Prints a sum for each method. Arguments: the seed and the count.
 */
import java.math.*;
import java.util.*;

class BigNumbers {
    static final long SEED = 1;
    static long state;
    static long[] ok = new long[256];
    static long[] bad = new long[256];
    static int[] nok = new int[256];
    static int[] nbad = new int[256];

    static long random() {
        long z = state += 0x9E3779B97F4A7C15L;
        z = (z ^ z >>> 30) * 0xBF58476D1CE4E5B9L;
        z = (z ^ z >>> 27) * 0x94D049BB133111EBL;
        return z ^ z >>> 31;
    }

    static int next(int n) {
        return (int) ((random() >>> 33) % n);
    }

    static long hash(String s) {
        long h = 1125899906842597L;
        if (s == null) return -1;
        for (int i = 0; i < s.length(); i++) h = 31 * h + s.charAt(i);
        return h;
    }

    static void good(int m, long v) {
        ok[m] = ok[m] * 31 + v;
        nok[m]++;
    }

    static void fail(int m, Throwable t) {
        bad[m] = bad[m] * 31 + hash(t.getClass().getName() + ": " + t.getMessage());
        nbad[m]++;
    }

    static long mixBI(BigInteger x) {
        long h = x.hashCode();
        h = h * 31 + x.signum();
        h = h * 31 + x.bitLength();
        h = h * 31 + x.bitCount();
        h = h * 31 + x.getLowestSetBit();
        h = h * 31 + x.intValue();
        h = h * 31 + x.longValue();
        return h;
    }

    static long mixBD(BigDecimal x) {
        long h = x.hashCode();
        h = h * 31 + x.scale();
        h = h * 31 + x.signum();
        BigInteger u = x.unscaledValue();
        h = h * 31 + u.hashCode();
        h = h * 31 + u.bitLength();
        return h;
    }

    static long mixBytes(byte[] b) {
        long h = b.length;
        for (int i = 0; i < b.length; i++) h = h * 31 + b[i];
        return h;
    }

    static final BigInteger[] SPECIAL_BI = {
        BigInteger.ZERO, BigInteger.ONE, BigInteger.ONE.negate(), BigInteger.TWO, BigInteger.TEN,
        BigInteger.valueOf(-10), BigInteger.valueOf(Integer.MIN_VALUE), BigInteger.valueOf(Integer.MAX_VALUE),
        BigInteger.valueOf(Long.MIN_VALUE), BigInteger.valueOf(Long.MAX_VALUE),
        BigInteger.valueOf(1L << 31), BigInteger.valueOf((1L << 31) - 1),
        BigInteger.valueOf(1L << 32), BigInteger.valueOf((1L << 32) + 1),
        BigInteger.valueOf(1L << 63), BigInteger.valueOf((1L << 63) - 1),
        BigInteger.ONE.shiftLeft(64), BigInteger.ONE.shiftLeft(64).subtract(BigInteger.ONE),
        BigInteger.ONE.shiftLeft(100), BigInteger.ONE.shiftLeft(100).subtract(BigInteger.ONE)
    };

    static BigInteger randomBits(int bits) {
        if (bits <= 0) return BigInteger.ZERO;
        int bytes = (bits + 7) >>> 3;
        byte[] b = new byte[bytes];
        for (int i = 0; i < bytes; i++) b[i] = (byte) random();
        int extra = bytes * 8 - bits;
        if (extra > 0) b[0] = (byte) (b[0] & (0xFF >>> extra));
        BigInteger x = new BigInteger(1, b);
        return next(2) == 0 ? x.negate() : x;
    }

    static BigInteger big() {
        int k = next(100);
        if (k < 10) return SPECIAL_BI[next(SPECIAL_BI.length)];
        if (k < 70) return randomBits(next(64));
        if (k < 94) return randomBits(64 + next(448));
        if (k < 99) return randomBits(512 + next(1536));
        return randomBits(2048 + next(2953));
    }

    static BigInteger med() {
        int k = next(100);
        if (k < 10) return SPECIAL_BI[next(SPECIAL_BI.length)];
        if (k < 75) return randomBits(next(128));
        if (k < 97) return randomBits(128 + next(384));
        return randomBits(512 + next(512));
    }

    static BigInteger small() {
        int k = next(100);
        if (k < 25) return SPECIAL_BI[next(SPECIAL_BI.length)];
        if (k < 70) return BigInteger.valueOf(random());
        return randomBits(next(65));
    }

    static int randomScale() {
        switch (next(12)) {
            case 0: return 0;
            case 1: return 1;
            case 2: return 2;
            case 3: return 3;
            case 4: return -1;
            case 5: return -2;
            case 6: return next(21) - 10;
            case 7: return next(101) - 50;
            case 8: return next(401) - 200;
            case 9: return next(2001) - 1000;
            case 10: return 100 + next(1000);
            default: return -100 - next(1000);
        }
    }

    static BigDecimal dec() {
        if (next(10) == 0) {
            switch (next(8)) {
                case 0: return BigDecimal.ZERO;
                case 1: return BigDecimal.ONE;
                case 2: return BigDecimal.TWO;
                case 3: return BigDecimal.TEN;
                case 4: return BigDecimal.valueOf(random(), randomScale());
                case 5: return new BigDecimal(random());
                case 6: return BigDecimal.valueOf(next(21) - 10);
                default: return new BigDecimal(random());
            }
        }
        return new BigDecimal(big(), randomScale());
    }

    static BigDecimal medDec() {
        return new BigDecimal(med(), randomScale());
    }

    static BigDecimal smallDec() {
        return new BigDecimal(small(), next(11) - 5);
    }

    static MathContext[] contexts() {
        return new MathContext[] {
            MathContext.UNLIMITED, MathContext.DECIMAL32, MathContext.DECIMAL64, MathContext.DECIMAL128,
            new MathContext(5), new MathContext(1, RoundingMode.DOWN), new MathContext(2, RoundingMode.HALF_EVEN),
            new MathContext(17, RoundingMode.FLOOR), new MathContext(40, RoundingMode.CEILING)
        };
    }

    static MathContext context() {
        switch (next(12)) {
            case 0: return MathContext.UNLIMITED;
            case 1: return MathContext.DECIMAL32;
            case 2: return MathContext.DECIMAL64;
            case 3: return MathContext.DECIMAL128;
            case 4: return new MathContext(1 + next(5));
            default:
                return new MathContext(next(40), RoundingMode.values()[next(8)]);
        }
    }

    static RoundingMode mode() {
        return RoundingMode.values()[next(8)];
    }

    static String randDigits(int len, int radix) {
        StringBuilder b = new StringBuilder();
        if (next(4) == 0) b.append('-');
        else if (next(8) == 0) b.append('+');
        for (int i = 0; i < len; i++) {
            int d = next(radix);
            b.append(d < 10 ? (char) ('0' + d) : (char) ('a' + d - 10));
        }
        return b.toString();
    }

    interface Call {
        Object get();
    }

    static void check(int m, Call c) {
        try {
            Object o = c.get();
            bad[m] = bad[m] * 31 + 12345 + (o == null ? 0 : hash(String.valueOf(o)));
        } catch (Throwable t) {
            bad[m] = bad[m] * 31 + hash(t.getClass().getName() + ": " + t.getMessage());
            nbad[m]++;
        }
    }

    public static void main(String[] args) {
        long seed = args.length > 0 ? Long.parseLong(args[0]) : SEED;
        int count = args.length > 1 ? Integer.parseInt(args[1]) : 10000;
        state = seed;

        // Explicit failures and edge constructions.
        check(40, () -> new BigInteger((byte[]) null));
        check(40, () -> new BigInteger(new byte[0]));
        check(40, () -> new BigInteger(new byte[0], 0, 0));
        check(40, () -> new BigInteger(new byte[]{1, 2}, -1, 1));
        check(40, () -> new BigInteger(new byte[]{1, 2}, 0, -1));
        check(40, () -> new BigInteger(new byte[]{1, 2}, 2, 2));
        check(40, () -> new BigInteger(new byte[]{1, 2}, 1, 0));
        check(40, () -> new BigInteger((byte[]) null, 0, 1));
        check(40, () -> new BigInteger(2, new byte[]{1}));
        check(40, () -> new BigInteger(-2, new byte[]{1}));
        check(40, () -> new BigInteger(0, new byte[]{1}));
        check(40, () -> new BigInteger(1, new byte[0]));
        check(40, () -> new BigInteger(2, (byte[]) null));
        check(40, () -> new BigInteger(0, new byte[]{0}));
        check(40, () -> new BigInteger(1, new byte[]{1, 2}, 3, 1));
        check(40, () -> new BigInteger(0, new byte[]{1, 2}, 3, 0));
        check(40, () -> new BigInteger(1, new byte[]{1, 2}, 1, 0));
        check(40, () -> new BigInteger(2, new byte[]{1}, 3, 0));
        check(40, () -> new BigInteger((String) null));
        check(40, () -> new BigInteger((String) null, 1));
        check(40, () -> new BigInteger(""));
        check(40, () -> new BigInteger("-"));
        check(40, () -> new BigInteger("+"));
        check(40, () -> new BigInteger("1", 1));
        check(40, () -> new BigInteger("", 1));
        check(40, () -> new BigInteger("1", 37));
        check(40, () -> new BigInteger("1+2"));
        check(40, () -> new BigInteger("-+1"));
        check(40, () -> new BigInteger("00x"));
        check(40, () -> new BigInteger("+12x", 16));
        check(40, () -> new BigInteger(" 1", 16));
        check(40, () -> new BigInteger("zz", 36));
        check(40, () -> new BigInteger(-1, new Random(1)));
        check(40, () -> new BigInteger(1, (Random) null));
        check(40, () -> BigInteger.probablePrime(1, new Random(1)));
        check(40, () -> BigInteger.probablePrime(-1, new Random(1)));
        check(40, () -> BigInteger.probablePrime(2, null));
        check(40, () -> new BigInteger(1, 1, null));
        check(40, () -> BigInteger.ONE.add(null));
        check(40, () -> BigInteger.ONE.subtract(null));
        check(40, () -> BigInteger.ONE.multiply(null));
        check(40, () -> BigInteger.ONE.parallelMultiply(null));
        check(40, () -> BigInteger.ONE.divide((BigInteger) null));
        check(40, () -> BigInteger.ONE.remainder(null));
        check(40, () -> BigInteger.ONE.divideAndRemainder(null));
        check(40, () -> BigInteger.ONE.gcd(null));
        check(40, () -> BigInteger.ONE.mod(null));
        check(40, () -> BigInteger.ONE.modPow(null, BigInteger.TEN));
        check(40, () -> BigInteger.ONE.modPow(BigInteger.ONE, null));
        check(40, () -> BigInteger.ONE.modInverse(null));
        check(40, () -> BigInteger.ONE.compareTo(null));
        check(40, () -> BigInteger.ONE.min(null));
        check(40, () -> BigInteger.ONE.max(null));
        check(40, () -> BigInteger.ONE.and(null));
        check(40, () -> BigInteger.ONE.or(null));
        check(40, () -> BigInteger.ONE.xor(null));
        check(40, () -> BigInteger.ONE.andNot(null));
        check(40, () -> BigInteger.ONE.divide(BigInteger.ZERO));
        check(40, () -> BigInteger.ONE.remainder(BigInteger.ZERO));
        check(40, () -> BigInteger.ONE.divideAndRemainder(BigInteger.ZERO));
        check(40, () -> BigInteger.ONE.mod(BigInteger.ZERO));
        check(40, () -> BigInteger.ONE.mod(BigInteger.valueOf(-2)));
        check(40, () -> BigInteger.ONE.modInverse(BigInteger.ZERO));
        check(40, () -> BigInteger.valueOf(2).modInverse(BigInteger.valueOf(4)));
        check(40, () -> BigInteger.ONE.pow(-1));
        check(40, () -> BigInteger.TWO.modPow(BigInteger.ONE.negate(), BigInteger.valueOf(4)));
        check(40, () -> BigInteger.TWO.modPow(BigInteger.ONE, BigInteger.ZERO));
        check(40, () -> BigInteger.ONE.testBit(-1));
        check(40, () -> BigInteger.ONE.setBit(-1));
        check(40, () -> BigInteger.ONE.clearBit(-1));
        check(40, () -> BigInteger.ONE.flipBit(-1));
        check(40, () -> BigInteger.valueOf(-1).nextProbablePrime());
        check(40, () -> BigInteger.ONE.shiftLeft(Integer.MIN_VALUE));
        check(40, () -> BigInteger.ONE.shiftRight(Integer.MIN_VALUE));
        check(40, () -> BigInteger.ONE.shiftLeft(Integer.MAX_VALUE));
        check(40, () -> BigInteger.ONE.shiftRight(Integer.MAX_VALUE));
        check(40, () -> BigInteger.valueOf(-4).sqrt());
        check(40, () -> BigInteger.valueOf(-4).sqrtAndRemainder());
        check(40, () -> BigInteger.valueOf(128).byteValueExact());
        check(40, () -> BigInteger.valueOf(32768).shortValueExact());
        check(40, () -> BigInteger.ONE.shiftLeft(31).intValueExact());
        check(40, () -> BigInteger.ONE.shiftLeft(63).longValueExact());
        check(40, () -> BigInteger.ONE.pow(2147483647));
        check(40, () -> BigInteger.TEN.pow(2147483647));
        check(41, () -> new BigDecimal((BigInteger) null));
        check(41, () -> new BigDecimal((BigInteger) null, 1));
        check(41, () -> new BigDecimal(BigInteger.ONE, null));
        check(41, () -> new BigDecimal(BigInteger.ONE, 1, null));
        check(41, () -> new BigDecimal((String) null));
        check(41, () -> new BigDecimal((String) null, MathContext.DECIMAL32));
        check(41, () -> new BigDecimal(""));
        check(41, () -> new BigDecimal("."));
        check(41, () -> new BigDecimal("1e"));
        check(41, () -> new BigDecimal("1e+"));
        check(41, () -> new BigDecimal("1e1x"));
        check(41, () -> new BigDecimal("1x"));
        check(41, () -> new BigDecimal(" 1"));
        check(41, () -> new BigDecimal("1 "));
        check(41, () -> new BigDecimal("1.2.3"));
        check(41, () -> new BigDecimal("1e99999999999999999999"));
        check(41, () -> new BigDecimal("1e2147483649"));
        check(41, () -> new BigDecimal("1e-2147483648"));
        check(41, () -> new BigDecimal((char[]) null));
        check(41, () -> new BigDecimal((char[]) null, MathContext.DECIMAL32));
        check(41, () -> new BigDecimal(new char[]{'1'}, (MathContext) null));
        check(41, () -> new BigDecimal(new char[]{'1', '2'}, -1, 1));
        check(41, () -> new BigDecimal(new char[]{'1', '2'}, 0, -1));
        check(41, () -> new BigDecimal(new char[]{'1', '2'}, 1, 2));
        check(41, () -> new BigDecimal(new char[]{'1', '2'}, 0, 0));
        check(41, () -> new BigDecimal(new char[]{'1', '2'}, 2, 0));
        check(41, () -> new BigDecimal(new char[]{'1', '2'}, 0, 1, null));
        check(41, () -> new BigDecimal(new char[0]));
        check(41, () -> new BigDecimal(1, (MathContext) null));
        check(41, () -> new BigDecimal(1L, (MathContext) null));
        check(41, () -> new BigDecimal(1.0, (MathContext) null));
        check(41, () -> new BigDecimal(Double.POSITIVE_INFINITY));
        check(41, () -> new BigDecimal(Double.NaN));
        check(41, () -> BigDecimal.valueOf(Double.NaN));
        check(41, () -> BigDecimal.valueOf(Double.NEGATIVE_INFINITY));
        check(41, () -> BigDecimal.ONE.add((BigDecimal) null));
        check(41, () -> BigDecimal.ONE.add(null, MathContext.DECIMAL32));
        check(41, () -> BigDecimal.ONE.add(BigDecimal.ONE, null));
        check(41, () -> BigDecimal.ONE.add(null, null));
        check(41, () -> BigDecimal.ONE.subtract((BigDecimal) null));
        check(41, () -> BigDecimal.ONE.subtract(null, MathContext.DECIMAL32));
        check(41, () -> BigDecimal.ONE.subtract(null, MathContext.UNLIMITED));
        check(41, () -> BigDecimal.ONE.subtract(BigDecimal.ONE, null));
        check(41, () -> BigDecimal.ONE.multiply((BigDecimal) null));
        check(41, () -> BigDecimal.ONE.multiply(null, MathContext.DECIMAL32));
        check(41, () -> BigDecimal.ONE.multiply(BigDecimal.ONE, null));
        check(41, () -> BigDecimal.ONE.divide((BigDecimal) null));
        check(41, () -> BigDecimal.ONE.divide(null, MathContext.DECIMAL32));
        check(41, () -> BigDecimal.ONE.divide(null, MathContext.UNLIMITED));
        check(41, () -> BigDecimal.ONE.divide(null, (MathContext) null));
        check(41, () -> BigDecimal.ONE.divide(null, (RoundingMode) null));
        check(41, () -> BigDecimal.ONE.divide(null, 2, RoundingMode.DOWN));
        check(41, () -> BigDecimal.ONE.divide(null, 2, null));
        check(41, () -> BigDecimal.ONE.divide(null, 2));
        check(41, () -> BigDecimal.ONE.divide(null));
        check(41, () -> BigDecimal.ONE.divide(BigDecimal.ZERO));
        check(41, () -> BigDecimal.ONE.divide(BigDecimal.ZERO, RoundingMode.DOWN));
        check(41, () -> BigDecimal.ONE.divide(BigDecimal.ZERO, 2, RoundingMode.DOWN));
        check(41, () -> BigDecimal.ONE.divide(BigDecimal.ZERO, 2, (RoundingMode) null));
        check(41, () -> BigDecimal.ONE.divide(BigDecimal.ZERO, MathContext.DECIMAL32));
        check(41, () -> BigDecimal.ONE.divide(BigDecimal.ZERO, MathContext.UNLIMITED));
        check(41, () -> BigDecimal.ONE.divide(new BigDecimal(3)));
        check(41, () -> new BigDecimal(1).divide(BigDecimal.ONE, 9));
        check(41, () -> new BigDecimal(1).divide(BigDecimal.ONE, 2, 9));
        check(41, () -> BigDecimal.ONE.divideToIntegralValue(null));
        check(41, () -> BigDecimal.ONE.divideToIntegralValue(null, null));
        check(41, () -> BigDecimal.ONE.divideToIntegralValue(null, MathContext.DECIMAL32));
        check(41, () -> BigDecimal.ONE.divideToIntegralValue(null, MathContext.UNLIMITED));
        check(41, () -> BigDecimal.ONE.divideToIntegralValue(BigDecimal.ZERO));
        check(41, () -> BigDecimal.ONE.divideToIntegralValue(BigDecimal.ZERO, MathContext.DECIMAL32));
        check(41, () -> BigDecimal.ONE.divideToIntegralValue(BigDecimal.ONE, null));
        check(41, () -> BigDecimal.ONE.remainder(null));
        check(41, () -> BigDecimal.ONE.remainder(null, null));
        check(41, () -> BigDecimal.ONE.remainder(null, MathContext.DECIMAL32));
        check(41, () -> BigDecimal.ONE.remainder(BigDecimal.ZERO));
        check(41, () -> BigDecimal.ONE.remainder(BigDecimal.ZERO, MathContext.DECIMAL32));
        check(41, () -> BigDecimal.ONE.remainder(BigDecimal.ONE, null));
        check(41, () -> BigDecimal.ONE.divideAndRemainder(null));
        check(41, () -> BigDecimal.ONE.divideAndRemainder(null, null));
        check(41, () -> BigDecimal.ONE.divideAndRemainder(null, MathContext.DECIMAL32));
        check(41, () -> BigDecimal.ONE.divideAndRemainder(BigDecimal.ZERO));
        check(41, () -> BigDecimal.ONE.divideAndRemainder(BigDecimal.ZERO, MathContext.DECIMAL32));
        check(41, () -> BigDecimal.ONE.divideAndRemainder(BigDecimal.ONE, null));
        check(41, () -> BigDecimal.ONE.sqrt(null));
        check(41, () -> BigDecimal.ONE.negate().sqrt(MathContext.DECIMAL32));
        check(41, () -> BigDecimal.TWO.sqrt(MathContext.UNLIMITED));
        check(41, () -> BigDecimal.ONE.pow(-1));
        check(41, () -> BigDecimal.ONE.pow(1000000000));
        check(41, () -> BigDecimal.ONE.pow(1000000000, MathContext.DECIMAL32));
        check(41, () -> BigDecimal.ONE.pow(2, null));
        check(41, () -> BigDecimal.ONE.pow(-1, MathContext.UNLIMITED));
        check(41, () -> BigDecimal.ONE.round(null));
        check(41, () -> BigDecimal.ONE.plus(null));
        check(41, () -> BigDecimal.ONE.abs(null));
        check(41, () -> BigDecimal.ONE.negate(null));
        check(41, () -> new BigDecimal("1.23").setScale(1, RoundingMode.UNNECESSARY));
        check(41, () -> new BigDecimal("1.23").setScale(0));
        check(41, () -> BigDecimal.ONE.setScale(2, (RoundingMode) null));
        check(41, () -> BigDecimal.ONE.setScale(2, 9));
        check(41, () -> BigDecimal.ONE.setScale(2, -1));
        check(41, () -> new BigDecimal("1.5").toBigIntegerExact());
        check(41, () -> new BigDecimal("1.5").intValueExact());
        check(41, () -> new BigDecimal("1.5").longValueExact());
        check(41, () -> new BigDecimal("128").byteValueExact());
        check(41, () -> new BigDecimal("32768").shortValueExact());
        check(41, () -> new BigDecimal("1e1000000000").toBigInteger());
        check(41, () -> BigDecimal.ONE.movePointLeft(Integer.MIN_VALUE));
        check(41, () -> BigDecimal.ONE.movePointRight(Integer.MIN_VALUE));
        check(41, () -> BigDecimal.ONE.scaleByPowerOfTen(Integer.MIN_VALUE));
        check(41, () -> BigDecimal.ONE.scaleByPowerOfTen(Integer.MAX_VALUE));
        check(41, () -> BigDecimal.ONE.setScale(Integer.MIN_VALUE));
        check(41, () -> BigDecimal.ONE.setScale(Integer.MAX_VALUE));
        check(41, () -> BigDecimal.ONE.movePointRight(Integer.MAX_VALUE));
        check(41, () -> BigDecimal.ONE.divide(BigDecimal.ONE, Integer.MAX_VALUE, RoundingMode.DOWN));
        check(41, () -> new BigDecimal("1E+2000000000").multiply(new BigDecimal("1E+2000000000")));
        check(41, () -> new BigDecimal("1E+2000000000").add(new BigDecimal("1E-2000000000")));
        check(41, () -> new BigDecimal("1E-2000000000").add(new BigDecimal("1E+2000000000")));
        check(41, () -> new BigDecimal("12345").divideToIntegralValue(BigDecimal.ONE, new MathContext(2)));
        check(41, () -> new BigDecimal("10").remainder(BigDecimal.valueOf(3), new MathContext(1)));
        check(41, () -> new BigDecimal("3").sqrt(new MathContext(2, RoundingMode.UNNECESSARY)));
        check(41, () -> new BigDecimal("12321").sqrt(new MathContext(2, RoundingMode.UNNECESSARY)));
        check(42, () -> new MathContext((String) null));
        check(42, () -> new MathContext(-1));
        check(42, () -> new MathContext(1, null));
        check(42, () -> new MathContext("x"));
        check(42, () -> new MathContext("precision=7"));
        check(42, () -> new MathContext("precision=7 roundingMode=BAD"));
        check(42, () -> new MathContext("precision=7 roundingMode=HALF_UP x"));
        check(42, () -> new MathContext("precision=-1 roundingMode=HALF_UP"));
        check(42, () -> new MathContext("precision= 7 roundingMode=HALF_UP"));
        check(42, () -> new MathContext("precision=7  roundingMode=HALF_UP"));
        check(43, () -> RoundingMode.valueOf(-1));
        check(43, () -> RoundingMode.valueOf(8));
        check(43, () -> RoundingMode.valueOf((String) null));
        check(43, () -> RoundingMode.valueOf("NOPE"));

        for (int i = 0; i < count; i++) {
            int m = next(110);
            try {
                long acc = 0;
                if (m < 50) {
                    BigInteger a, b;
                    switch (m) {
                        case 0: a = big(); b = big(); acc = mixBI(a.add(b)); break;
                        case 1: a = big(); b = big(); acc = mixBI(a.subtract(b)); break;
                        case 2: a = big(); b = big(); acc = mixBI(a.multiply(b)); break;
                        case 3: a = med(); b = med(); acc = mixBI(a.parallelMultiply(b)); break;
                        case 4: a = med(); b = randomBits(next(257)); acc = mixBI(a.divide(b.signum() == 0 ? BigInteger.ONE : b)); break;
                        case 5: a = med(); b = randomBits(next(257)); acc = mixBI(a.remainder(b.signum() == 0 ? BigInteger.ONE : b)); break;
                        case 6: a = med(); b = randomBits(next(257)); {
                            BigInteger[] q = a.divideAndRemainder(b.signum() == 0 ? BigInteger.ONE : b);
                            acc = mixBI(q[0]) * 31 + mixBI(q[1]);
                            break;
                        }
                        case 7: a = med(); b = med(); acc = mixBI(a.gcd(b)); break;
                        case 8: a = med(); b = randomBits(1 + next(128)); acc = mixBI(a.mod(b)); break;
                        case 9: a = small(); b = randomBits(2 + next(64)); {
                            if (b.signum() == 0) b = BigInteger.valueOf(7);
                            if (!b.testBit(0)) b = b.add(BigInteger.ONE);
                            acc = mixBI(a.modInverse(b));
                            break;
                        }
                        case 10: a = next(50) == 0 ? med() : small(); b = BigInteger.valueOf(next(12)); acc = mixBI(a.pow(b.intValue())); break;
                        case 11: a = randomBits(next(512)); acc = mixBI(a.sqrt()); break;
                        case 12: a = randomBits(next(384)); {
                            BigInteger[] q = a.sqrtAndRemainder();
                            acc = mixBI(q[0]) * 31 + mixBI(q[1]);
                            break;
                        }
                        case 13: a = med(); b = randomBits(next(48)); {
                            BigInteger mod = randomBits(2 + next(64));
                            if (mod.signum() == 0) mod = BigInteger.valueOf(3);
                            acc = mixBI(a.modPow(b, mod));
                            break;
                        }
                        case 14: a = randomBits(next(512)); b = BigInteger.valueOf(next(161) - 80); acc = mixBI(a.shiftLeft(b.intValue())); break;
                        case 15: a = randomBits(next(512)); b = BigInteger.valueOf(next(161) - 80); acc = mixBI(a.shiftRight(b.intValue())); break;
                        case 16: a = randomBits(next(512)); b = randomBits(next(512)); if (next(2) == 0) a = a.negate(); if (next(2) == 0) b = b.negate(); acc = mixBI(a.and(b)); break;
                        case 17: a = randomBits(next(512)); b = randomBits(next(512)); if (next(2) == 0) a = a.negate(); if (next(2) == 0) b = b.negate(); acc = mixBI(a.or(b)); break;
                        case 18: a = randomBits(next(512)); b = randomBits(next(512)); if (next(2) == 0) a = a.negate(); if (next(2) == 0) b = b.negate(); acc = mixBI(a.xor(b)); break;
                        case 19: a = randomBits(next(512)); if (next(2) == 0) a = a.negate(); acc = mixBI(a.not()); break;
                        case 20: a = randomBits(next(512)); b = randomBits(next(512)); if (next(2) == 0) a = a.negate(); if (next(2) == 0) b = b.negate(); acc = mixBI(a.andNot(b)); break;
                        case 21: a = randomBits(next(512)); if (next(2) == 0) a = a.negate(); acc = a.testBit(next(a.bitLength() + 8)) ? 1 : 0; break;
                        case 22: a = randomBits(next(512)); if (next(2) == 0) a = a.negate(); acc = mixBI(a.setBit(next(a.bitLength() + 8))); break;
                        case 23: a = randomBits(next(512)); if (next(2) == 0) a = a.negate(); acc = mixBI(a.clearBit(next(a.bitLength() + 8))); break;
                        case 24: a = randomBits(next(512)); if (next(2) == 0) a = a.negate(); acc = mixBI(a.flipBit(next(a.bitLength() + 8))); break;
                        case 25: a = big(); acc = a.getLowestSetBit(); break;
                        case 26: a = big(); acc = a.bitLength(); break;
                        case 27: a = big(); acc = a.bitCount(); break;
                        case 28: a = med(); acc = a.isProbablePrime(next(2) == 0 ? next(3) - 2 : 100) ? 1 : 0; break;
                        case 29: a = BigInteger.valueOf(next(200001) - 100000); acc = mixBI(a.nextProbablePrime()); break;
                        case 30: a = big(); b = big(); acc = a.compareTo(b); break;
                        case 31: a = med(); b = next(2) == 0 ? a : med(); acc = a.equals(b) ? 1 : 0; break;
                        case 32: a = big(); b = big(); acc = mixBI(a.min(b)); break;
                        case 33: a = big(); b = big(); acc = mixBI(a.max(b)); break;
                        case 34: a = big(); acc = a.hashCode(); break;
                        case 35: a = next(4) == 0 ? big() : med(); acc = hash(a.toString()); break;
                        case 36: a = med(); acc = hash(a.toString(next(2) == 0 ? 2 + next(35) : next(40))); break;
                        case 37: a = med(); acc = mixBytes(a.toByteArray()); break;
                        case 38: a = med(); acc = a.intValue() * 31 + a.longValue() * 131 + a.byteValue() * 7 + a.shortValue(); break;
                        case 39: a = med(); acc = Double.doubleToLongBits(a.doubleValue()) * 31 + Float.floatToIntBits(a.floatValue()); break;
                        case 40: a = small(); {
                            int op = next(2);
                            if (op == 0) acc = a.intValueExact();
                            else acc = a.longValueExact();
                            acc = acc * 31 + a.byteValueExact() * 7 + a.shortValueExact();
                            break;
                        }
                        case 41: a = med(); {
                            byte[] bs = a.toByteArray();
                            int off = bs.length == 0 ? 0 : next(bs.length + 1);
                            int len = bs.length - off;
                            BigInteger x = next(2) == 0 ? new BigInteger(bs) : new BigInteger(bs, off, len);
                            BigInteger y = new BigInteger(next(3) - 1, bs);
                            int radix = 2 + next(35);
                            BigInteger z = new BigInteger(a.abs().toString(radix), radix);
                            BigInteger w = new BigInteger(next(33) - 16, 2 + next(35), new Random(next(1000)));
                            acc = mixBI(x) + mixBI(y) * 31 + mixBI(z) * 131 + mixBI(w) * 17;
                            break;
                        }
                        case 42: a = small(); {
                            int radix = 2 + next(35);
                            if (a.signum() < 0) a = a.negate();
                            BigInteger x = new BigInteger(a.toString(radix), radix);
                            acc = mixBI(x);
                            break;
                        }
                        case 43: {
                            int bits = next(80);
                            Random r = new Random(next(100000));
                            BigInteger x = new BigInteger(bits, r);
                            BigInteger y = new BigInteger(2 + next(30), next(6) - 1, new Random(next(100000)));
                            BigInteger z = BigInteger.probablePrime(2 + next(32), new Random(next(100000)));
                            acc = mixBI(x) + mixBI(y) * 31 + mixBI(z) * 131;
                            break;
                        }
                        case 44: acc = mixBI(BigInteger.valueOf(random())); break;
                        case 45: acc = mixBI(BigInteger.ONE.shiftLeft(next(400)).subtract(BigInteger.ONE)); break;
                        case 46: a = med(); b = small(); acc = mixBI(a.multiply(b)); break;
                        case 47: a = small(); acc = a.negate().signum() + a.abs().intValue(); break;
                        case 48: a = randomBits(next(400)); acc = a.divideAndRemainder(BigInteger.TEN)[1].intValue(); break;
                        default: a = randomBits(next(300)); { BigInteger r = a.modPow(BigInteger.valueOf(next(100)), BigInteger.valueOf(2 + next(100000))); acc = mixBI(r); break; }
                    }
                } else if (m < 100) {
                    BigDecimal a, b;
                    MathContext mc;
                    RoundingMode rm;
                    switch (m) {
                        case 50: a = dec(); b = dec(); acc = mixBD(a.add(b)); break;
                        case 51: a = medDec(); b = medDec(); mc = context(); acc = mixBD(a.add(b, mc)); break;
                        case 52: a = dec(); b = dec(); acc = mixBD(a.subtract(b)); break;
                        case 53: a = medDec(); b = medDec(); mc = context(); acc = mixBD(a.subtract(b, mc)); break;
                        case 54: a = dec(); b = dec(); acc = mixBD(a.multiply(b)); break;
                        case 55: a = medDec(); b = medDec(); mc = context(); acc = mixBD(a.multiply(b, mc)); break;
                        case 56: a = medDec(); b = smallDec(); {
                            if (b.signum() == 0) b = BigDecimal.ONE;
                            acc = mixBD(a.divide(b));
                            break;
                        }
                        case 57: a = medDec(); b = smallDec(); {
                            if (b.signum() == 0) b = BigDecimal.ONE;
                            rm = mode();
                            acc = mixBD(a.divide(b, next(41) - 20, rm));
                            break;
                        }
                        case 58: a = smallDec(); b = smallDec(); {
                            if (b.signum() == 0) b = BigDecimal.TWO;
                            rm = mode();
                            acc = mixBD(a.divide(b, rm));
                            break;
                        }
                        case 59: a = smallDec(); b = smallDec(); {
                            if (b.signum() == 0) b = BigDecimal.TWO;
                            acc = mixBD(a.divide(b, next(8)));
                            break;
                        }
                        case 60: a = medDec(); b = smallDec(); {
                            if (b.signum() == 0) b = BigDecimal.ONE;
                            mc = context();
                            acc = mixBD(a.divide(b, mc));
                            break;
                        }
                        case 61: a = smallDec(); b = smallDec(); {
                            if (b.signum() == 0) b = BigDecimal.TWO;
                            acc = mixBD(a.divideToIntegralValue(b));
                            break;
                        }
                        case 62: a = smallDec(); b = smallDec(); {
                            if (b.signum() == 0) b = BigDecimal.TWO;
                            mc = context();
                            acc = mixBD(a.divideToIntegralValue(b, mc));
                            break;
                        }
                        case 63: a = smallDec(); b = smallDec(); {
                            if (b.signum() == 0) b = BigDecimal.TWO;
                            acc = mixBD(a.remainder(b));
                            break;
                        }
                        case 64: a = smallDec(); b = smallDec(); {
                            if (b.signum() == 0) b = BigDecimal.TWO;
                            mc = context();
                            acc = mixBD(a.remainder(b, mc));
                            break;
                        }
                        case 65: a = smallDec(); b = smallDec(); {
                            if (b.signum() == 0) b = BigDecimal.TWO;
                            BigDecimal[] q = a.divideAndRemainder(b);
                            acc = mixBD(q[0]) * 31 + mixBD(q[1]);
                            break;
                        }
                        case 66: a = smallDec(); b = smallDec(); {
                            if (b.signum() == 0) b = BigDecimal.TWO;
                            mc = context();
                            BigDecimal[] q = a.divideAndRemainder(b, mc);
                            acc = mixBD(q[0]) * 31 + mixBD(q[1]);
                            break;
                        }
                        case 67: a = medDec(); {
                            if (a.signum() < 0) a = a.negate();
                            mc = context();
                            acc = mixBD(a.sqrt(mc));
                            break;
                        }
                        case 68: a = smallDec(); acc = mixBD(a.pow(next(15))); break;
                        case 69: a = smallDec(); mc = context(); acc = mixBD(a.pow(next(15) - 5, mc)); break;
                        case 70: a = dec(); acc = mixBD(a.abs()); break;
                        case 71: a = medDec(); mc = context(); acc = mixBD(a.abs(mc)); break;
                        case 72: a = dec(); acc = mixBD(a.negate()); break;
                        case 73: a = medDec(); mc = context(); acc = mixBD(a.negate(mc)); break;
                        case 74: a = dec(); acc = mixBD(a.plus()); break;
                        case 75: a = medDec(); mc = context(); acc = mixBD(a.plus(mc)); break;
                        case 76: a = medDec(); mc = context(); acc = mixBD(a.round(mc)); break;
                        case 77: a = smallDec(); acc = mixBD(a.setScale(next(21) - 10)); break;
                        case 78: a = medDec(); rm = mode(); acc = mixBD(a.setScale(next(31) - 15, rm)); break;
                        case 79: a = smallDec(); acc = mixBD(a.setScale(next(21) - 10, next(8))); break;
                        case 80: a = medDec(); acc = mixBD(a.movePointLeft(next(21) - 10)); break;
                        case 81: a = medDec(); acc = mixBD(a.movePointRight(next(21) - 10)); break;
                        case 82: a = medDec(); acc = mixBD(a.scaleByPowerOfTen(next(21) - 10)); break;
                        case 83: a = medDec(); acc = mixBD(a.stripTrailingZeros()); break;
                        case 84: a = dec(); b = dec(); acc = a.compareTo(b); break;
                        case 85: a = smallDec(); b = next(2) == 0 ? a : dec(); acc = a.equals(b) ? 1 : 0; break;
                        case 86: a = dec(); b = dec(); acc = mixBD(a.min(b)); break;
                        case 87: a = dec(); b = dec(); acc = mixBD(a.max(b)); break;
                        case 88: a = dec(); acc = a.hashCode(); break;
                        case 89: a = next(10) == 0 ? dec() : medDec(); acc = hash(a.toString()); break;
                        case 90: a = next(10) == 0 ? dec() : medDec(); acc = hash(a.toEngineeringString()); break;
                        case 91: a = new BigDecimal(med(), -20 + next(41)); acc = hash(a.toPlainString()); break;
                        case 92: a = medDec(); acc = mixBI(a.toBigInteger()) * 31 + mixBI(a.toBigIntegerExact()); break;
                        case 93: a = smallDec(); acc = a.intValue() + a.longValue() * 31 + a.intValueExact() * 131 + a.longValueExact() * 7 + a.byteValueExact() + a.shortValueExact() * 17; break;
                        case 94: a = medDec(); acc = Double.doubleToLongBits(a.doubleValue()) * 31 + Float.floatToIntBits(a.floatValue()); break;
                        case 95: a = dec(); acc = mixBD(a.ulp()); break;
                        case 96: a = dec(); acc = a.precision() * 31 + a.scale() * 131 + a.signum() * 7 + a.unscaledValue().hashCode(); break;
                        case 97: {
                            long lv = random();
                            int iv = (int) random();
                            double dv = Double.longBitsToDouble(random());
                            if (dv != dv || Double.isInfinite(dv)) dv = 1.25;
                            String s = (next(2) == 0 ? "-" : "") + Math.abs(next(10000)) + "." + Math.abs(next(10000)) + "e" + (next(21) - 10);
                            char[] cs = s.toCharArray();
                            BigDecimal x = new BigDecimal(iv);
                            BigDecimal y = new BigDecimal(lv, context());
                            BigDecimal z = new BigDecimal(s, context());
                            BigDecimal w = new BigDecimal(cs);
                            BigDecimal u = new BigDecimal(cs, 0, cs.length);
                            BigDecimal v = new BigDecimal(dv, context());
                            BigDecimal q = BigDecimal.valueOf(lv, next(21) - 10);
                            acc = mixBD(x) + mixBD(y) * 31 + mixBD(z) * 131 + mixBD(w) * 7 + mixBD(u) * 17 + mixBD(v) * 23 + mixBD(q) * 29;
                            break;
                        }
                        case 98: {
                            RoundingMode rm2 = mode();
                            BigInteger bc = BigInteger.valueOf(random());
                            BigDecimal a2 = new BigDecimal(bc, next(11) - 5, context());
                            BigDecimal b2 = new BigDecimal(next(7) - 3, context());
                            acc = mixBD(a2) * 31 + mixBD(b2) + rm2.ordinal() + rm2.name().hashCode() + rm2.toString().hashCode();
                            break;
                        }
                        default: {
                            MathContext mc2 = new MathContext(next(30));
                            MathContext mc3 = new MathContext("precision=" + next(30) + " roundingMode=" + mode().name());
                            acc = mc2.toString().hashCode() + 31 * mc3.toString().hashCode() + (mc2.equals(mc3) ? 1 : 0) + mc3.getPrecision() * 7 + mc3.getRoundingMode().ordinal() * 17;
                            break;
                        }
                    }
                } else {
                    int op = m - 100;
                    switch (op) {
                        case 0: check(42, () -> new MathContext("precision=5 roundingMode=HALF_UP")); acc = 1; break;
                        case 1: check(42, () -> new MathContext(5).equals(null)); acc = 1; break;
                        case 2: check(43, () -> RoundingMode.valueOf(3)); acc = 1; break;
                        case 3: check(43, () -> RoundingMode.valueOf("HALF_EVEN")); acc = 1; break;
                        case 4: check(43, () -> RoundingMode.values().length); acc = 1; break;
                        case 5: check(40, () -> BigInteger.valueOf(42).compareTo(BigInteger.valueOf(42))); acc = 1; break;
                        case 6: check(41, () -> BigDecimal.valueOf(42).compareTo(BigDecimal.valueOf(42))); acc = 1; break;
                        case 7: check(41, () -> new BigDecimal("1.2300").stripTrailingZeros()); acc = 1; break;
                        case 8: check(41, () -> new BigDecimal("0.000").sqrt(MathContext.DECIMAL32)); acc = 1; break;
                        default: check(41, () -> new BigDecimal("-0.0").toPlainString()); acc = 1; break;
                    }
                }
                good(m, acc);
            } catch (Throwable t) {
                fail(m, t);
            }
        }

        System.out.println("BigNumbers seed " + seed + " count " + count);
        for (int i = 0; i < 110; i++) {
            if (nok[i] != 0 || nbad[i] != 0) {
                System.out.println(i + ": " + nok[i] + " " + ok[i] + " " + nbad[i] + " " + bad[i]);
            }
        }
    }

}
