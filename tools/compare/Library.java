/**
 * Random numbers and all characters through the static methods of Integer, Long, Double, Boolean, Character and Math,
 * and System.arraycopy. Prints a sum for each method after every block. Arguments: the seed, the count, and perhaps
 * the number of a method, to see everything that it got and gave.
 */
class Library {
    static long state;
    static long[] sums = new long[200];
    static int watch = -1;
    static String now = "";

    static long random() {
        long z = state += 0x9E3779B97F4A7C15L;
        z = (z ^ z >>> 30) * 0xBF58476D1CE4E5B9L;
        z = (z ^ z >>> 27) * 0x94D049BB133111EBL;
        return z ^ z >>> 31;
    }

    static int random(int n) {
        return (int) ((random() >>> 33) % n);
    }

    static void add(int method, long x) {
        if (method == watch) System.out.println(now + " -> " + x);
        sums[method] = sums[method] * 31 + x;
    }

    static void add(int method, boolean x) {
        add(method, x ? 1L : 0L);
    }

    static void add(int method, double x) {
        if (method == watch) System.out.println(now + " -> " + x);
        sums[method] = sums[method] * 31 + Double.doubleToLongBits(x);
    }

    static void add(int method, String s) {
        if (method == watch) System.out.println(now + " -> " + s);
        sums[method] = sums[method] * 31 + s.hashCode();
    }

    static long whole() {
        long r = random();
        int kind = random(8);
        if (kind == 0) return r % 10;
        if (kind == 1) return (int) r;
        if (kind == 2) return 1L << random(64);
        if (kind == 3) return (1L << random(64)) - 1;
        if (kind == 4) return Long.MIN_VALUE + random(3);
        return r >> random(64);
    }

    static final double[] SPECIAL = {
        0.0, -0.0, 1, -1, 0.5, -0.5, 1.0 / 0, -1.0 / 0, 0.0 / 0, Double.MAX_VALUE, Double.MIN_VALUE, Double.MIN_NORMAL, -Double.MAX_VALUE, -Double.MIN_VALUE, Math.PI, Math.E,
        2, 3, 10, 0.1, 1e10, 709.782712893384, 709.7827128933841, 710.4758600739439, 710.475860073944, -745.1332191019411, 1024, -1075, 0x1p53, 0x1p52, 0x1p63, 0x1p31, 1e300, 1e-300
    };

    static double real() {
        long r = random();
        return switch (random(9)) {
            case 0 -> SPECIAL[random(SPECIAL.length)];
            case 1 -> Double.longBitsToDouble(r);
            case 2 -> r % 1000;
            case 3 -> r % 1000 / 8.0;
            case 4 -> (r >> 11) * 0x1p-53;
            case 5 -> (r >> 11) * 0x1p-53 * 100;
            case 6 -> (r >> 11) * 0x1p-53 * 800;
            case 7 -> 1 + (r >> 11) * 0x1p-53 * Math.scalb(1.0, -random(50));
            default -> (r % 200) * Math.PI / 4 * (1 + (random(5) - 2) * 0x1p-52);
        };
    }

    static void wholes(long a, long b, int n) {
        int i = (int) a, j = (int) b, radix = random(39);
        if (watch >= 0) now = a + " " + b + " " + n + " " + radix;
        add(0, Integer.bitCount(i) + 100 * Long.bitCount(a));
        add(1, Integer.compare(i, j) + 10 * Integer.compareUnsigned(i, j) + 100 * Long.compare(a, b) + 1000 * Long.compareUnsigned(a, b));
        if (j != 0) add(2, Integer.divideUnsigned(i, j) + 31L * Integer.remainderUnsigned(i, j));
        if (b != 0) add(3, Long.divideUnsigned(a, b) + 31L * Long.remainderUnsigned(a, b));
        add(4, Integer.hashCode(i) + 31L * Long.hashCode(a) + Boolean.hashCode(i > j));
        add(5, Integer.highestOneBit(i) + 31L * Integer.lowestOneBit(i));
        add(6, Long.highestOneBit(a) + 31L * Long.lowestOneBit(a));
        add(7, Integer.max(i, j) + 31L * Integer.min(i, j) + Long.max(a, b) + 31L * Long.min(a, b));
        add(8, Integer.numberOfLeadingZeros(i) + 100 * Integer.numberOfTrailingZeros(i) + 10000 * Long.numberOfLeadingZeros(a) + 1000000 * Long.numberOfTrailingZeros(a));
        add(9, Integer.reverse(i) + 31L * Integer.reverseBytes(i));
        add(10, Long.reverse(a) + 31L * Long.reverseBytes(a));
        add(11, Integer.rotateLeft(i, n) + 31L * Integer.rotateRight(i, n));
        add(12, Long.rotateLeft(a, n) + 31L * Long.rotateRight(a, n));
        add(13, Integer.signum(i) + 10 * Long.signum(a));
        add(14, Integer.sum(i, j) + Long.sum(a, b) + Integer.toUnsignedLong(i));
        add(15, Integer.toBinaryString(i) + Integer.toHexString(i) + Integer.toOctalString(i));
        add(16, Long.toBinaryString(a) + Long.toHexString(a) + Long.toOctalString(a));
        add(17, Integer.toString(i) + Integer.toString(i, radix) + Integer.toUnsignedString(i) + Integer.toUnsignedString(i, radix));
        add(18, Long.toString(a) + Long.toString(a, radix) + Long.toUnsignedString(a) + Long.toUnsignedString(a, radix));
        int r = Math.min(36, Math.max(2, radix));
        add(19, Integer.parseInt(Integer.toString(i, r), r) + Integer.parseInt((i >= 0 ? "+" : "") + i) + Integer.parseInt("x" + i + "y", 1, 1 + ("" + i).length(), 10));
        add(20, Long.parseLong(Long.toString(a, r).toUpperCase(), r) + Long.parseLong("" + a) + Long.parseLong("x" + a + "y", 1, 1 + ("" + a).length(), 10));
        add(21, Boolean.compare(i > 0, j > 0) + (Boolean.logicalAnd(i > 0, j > 0) ? 2 : 0) + (Boolean.logicalOr(i > 0, j > 0) ? 4 : 0) + (Boolean.logicalXor(i > 0, j > 0) ? 8 : 0));

        add(30, Math.abs(i) + 31L * Math.abs(a));
        if (i != Integer.MIN_VALUE) add(31, Math.absExact(i) + Math.negateExact(i) + Math.decrementExact(i));
        if (i != Integer.MAX_VALUE) add(31, Math.incrementExact(i));
        if (a != Long.MIN_VALUE) add(32, Math.absExact(a) + Math.negateExact(a) + Math.decrementExact(a));
        if (a != Long.MAX_VALUE) add(32, Math.incrementExact(a));
        if ((long) i + j == i + j) add(33, Math.addExact(i, j));
        if ((long) i - j == i - j) add(33, Math.subtractExact(i, j));
        if ((long) i * j == i * j) add(33, Math.multiplyExact(i, j));
        long half = a >> 1, other = b >> 1;
        add(34, Math.addExact(half, other) + 31 * Math.subtractExact(half, other) + Math.multiplyExact((long) i, j) + Math.multiplyExact((long) i, (long) j));
        if (j != 0) {
            add(35, Math.floorDiv(i, j) + 31L * Math.floorMod(i, j) + 961L * Math.ceilDiv(i, j) + 29791L * Math.ceilMod(i, j));
            add(36, Math.floorDiv(a, j) + 31L * Math.floorMod(a, j) + 961L * Math.ceilDiv(a, j) + 29791L * Math.ceilMod(a, j));
            if (i != Integer.MIN_VALUE) add(37, Math.divideExact(i, j));
        }
        if (b != 0) add(38, Math.floorDiv(a, b) + 31L * Math.floorMod(a, b) + 961L * Math.ceilDiv(a, b) + 29791L * Math.ceilMod(a, b));
        add(39, Math.multiplyFull(i, j) + 31 * Math.multiplyHigh(a, b));
        add(40, Math.max(i, j) + 31L * Math.min(i, j) + 961 * Math.max(a, b) + 29791 * Math.min(a, b));
        add(41, Math.clamp(a, Math.min(i, j), Math.max(i, j)) + 31 * Math.clamp((long) n, Math.min(a, b), Math.max(a, b)));
    }

    static void reals(double a, double b, double c, int n) {
        float f = (float) a, g = (float) b, h = (float) c;
        if (watch >= 0) now = a + " " + b + " " + c + " " + n;
        add(50, Double.compare(a, b) + 10 * Double.compare(a, -a) + (Double.isFinite(a) ? 100 : 0) + (Double.isInfinite(a) ? 1000 : 0) + (Double.isNaN(a) ? 10000 : 0));
        add(51, Double.doubleToLongBits(a) + Double.hashCode(a) + Double.doubleToRawLongBits(a == a ? a : 0));
        add(52, Double.max(a, b));
        add(52, Double.min(a, b) + Double.sum(a, b));
        add(53, Double.toString(a));
        add(54, Double.parseDouble(Double.toString(a)));
        add(55, Math.abs(a));
        add(55, Math.abs(f));
        add(56, Math.ceil(a));
        add(57, Math.floor(a));
        add(58, Math.rint(a));
        add(59, Math.round(a));
        add(60, Math.round(f));
        add(61, Math.max(a, b));
        add(61, Math.min(a, b));
        add(61, Math.max(f, g));
        add(61, Math.min(f, g));
        if (a <= b && Double.compare(a, b) <= 0) add(62, Math.clamp(c, a, b));
        if (f <= g && Double.compare(f, g) <= 0) add(62, Math.clamp(h, f, g));
        if (b == b) add(63, Math.copySign(a, b));
        if (g == g) add(63, Math.copySign(f, g));
        add(64, Math.fma(a, b, c));
        add(64, Math.fma(a, b, -a * b));
        add(64, Math.fma(a, b, -a * b * (1 + random(3) * 0x1p-52)));
        add(65, Math.fma(f, g, h));
        add(65, Math.fma(f, g, -f * g));
        add(66, Math.getExponent(a) + 10000 * Math.getExponent(f));
        add(67, Math.nextUp(a));
        add(67, Math.nextDown(a));
        add(67, Math.nextUp(f));
        add(67, Math.nextDown(f));
        add(68, Math.scalb(a, n));
        add(68, Math.scalb(f, n));
        add(69, Math.signum(a));
        add(69, Math.signum(f));
        add(70, Math.sqrt(a));
        add(71, Math.toDegrees(a));
        add(72, Math.toRadians(a));
        add(73, Math.ulp(a));
        add(73, Math.ulp(f));
        add(80, Math.sin(a));
        add(81, Math.cos(a));
        add(82, Math.tan(a));
        add(83, Math.asin(a));
        add(84, Math.acos(a));
        add(85, Math.atan(a));
        add(86, Math.atan2(a, b));
        add(87, Math.exp(a));
        add(88, Math.expm1(a));
        add(89, Math.log(a));
        add(90, Math.log10(a));
        add(91, Math.log1p(a));
        add(92, Math.pow(a, b));
        add(92, Math.pow(a, n % 20));
        add(92, Math.pow(Math.abs(a), b));
        add(93, Math.sinh(a));
        add(94, Math.cosh(a));
        add(95, Math.tanh(a));
        add(96, Math.cbrt(a));
        add(97, Math.hypot(a, b));
        add(97, Math.hypot(a, a * (1 + n * 0.01)));
    }

    /** Texts of numbers, also long ones and those next to the middle of two numbers. */
    static void texts() {
        StringBuilder b = new StringBuilder(random(10) == 0 ? " " : "");
        if (random(4) == 0) b.append(random(2) == 0 ? '-' : '+');
        int kind = random(6);
        if (kind == 0) {
            b.append("0x");
            for (int i = random(20); i >= 0; i--) b.append(Character.forDigit(random(16), 16));
            if (random(2) == 0) b.append('.');
            for (int i = random(5); i > 0; i--) b.append(Character.forDigit(random(16), 16));
            b.append('p').append(random(2300) - 1150);
        } else if (kind == 1) {
            // The exact middle between two numbers, and a little beside it.
            int bits = random(200) + 60;
            int[] digits = new int[100];
            digits[0] = 1;
            long m = random() >>> 11 | 1L << 52;
            for (int i = 53; i >= 0; i--) twice(digits, i == 0 ? 1 : (int) (m >>> i - 1) & 1);
            for (int i = random(100); i > 0; i--) twice(digits, 0);
            int top = digits.length - 1;
            while (digits[top] == 0) top--;
            if (random(3) == 0 && digits[0] < 9) digits[0]++;
            for (int i = top; i >= 0; i--) {
                b.append(digits[i]);
                if (i == bits) b.append('.');
            }
        } else {
            for (int i = random(kind == 2 ? 60 : 20); i >= 0; i--) b.append(random(10));
            if (random(2) == 0) b.append('.');
            for (int i = random(kind == 3 ? 900 : 10); i > 0; i--) b.append(random(kind == 3 && random(2) == 0 ? 1 : 10));
            if (random(2) == 0) b.append(random(2) == 0 ? 'e' : 'E').append(random(700) - 350);
        }
        if (random(8) == 0) b.append("dDfF".charAt(random(4)));
        if (random(10) == 0) b.append(" \t");
        now = b.toString();
        add(100, Double.parseDouble(now));
    }

    static void twice(int[] digits, int add) {
        for (int i = 0; i < digits.length; i++) {
            int x = 2 * digits[i] + add;
            digits[i] = x % 10;
            add = x / 10;
        }
    }

    static void characters(int from, int to) {
        for (int c = from; c < to; c++) {
            if (watch >= 0) now = Integer.toHexString(c);
            add(110, Character.isLetter(c));
            add(111, Character.isDigit(c));
            add(112, Character.isAlphabetic(c));
            add(113, Character.isLetterOrDigit(c));
            add(114, Character.isLowerCase(c));
            add(115, Character.isUpperCase(c));
            add(116, Character.isWhitespace(c));
            add(117, Character.isSpaceChar(c));
            add(118, Character.toLowerCase(c));
            add(119, Character.toUpperCase(c));
            add(120, Character.getNumericValue(c));
            add(121, Character.digit(c, 10) + 100 * Character.digit(c, 36) + 10000 * Character.digit(c, c % 40));
            add(122, Character.toString(c));
            add(123, Character.toString(c).toUpperCase());
            if (c != 0x3a3) add(124, Character.toString(c).toLowerCase());
            add(125, Character.charCount(c));
            add(126, Character.forDigit(c % 40 - 1, c % 41));
            add(127, Character.highSurrogate(c) + 65536L * Character.lowSurrogate(c));
            if (c > 0xFFFF) continue;
            char x = (char) c;
            add(128, Character.isLetter(x) | Character.isDigit(x) | Character.isLowerCase(x));
            add(129, Character.isHighSurrogate(x) | Character.isSurrogate(x));
            add(130, Character.isLowSurrogate(x));
            add(131, Character.reverseBytes(x) + Character.compare(x, 'a') + Character.hashCode(x));
            add(132, Character.toLowerCase(x) + 65536L * Character.toUpperCase(x));
            add(133, Character.toCodePoint(x, x));
            add(134, Character.isUpperCase(x) | Character.isWhitespace(x) | Character.isSpaceChar(x) | Character.isLetterOrDigit(x));
            add(135, Character.digit(x, 16) + Character.getNumericValue(x));
        }
    }

    static void copies() {
        int n = random(12) + 1, m = random(3) == 0 ? n : random(12) + 1;
        int from = random(n + 1), to = random(m + 1), count = Math.min(n - from, m - to);
        if (count > 0) count -= random(count);
        int[] ints = new int[n], ints2 = m == n ? ints : new int[m];
        long[] longs = new long[n], longs2 = m == n ? longs : new long[m];
        char[] chars = new char[n], chars2 = m == n ? chars : new char[m];
        byte[] bytes = new byte[n], bytes2 = m == n ? bytes : new byte[m];
        double[] doubles = new double[n], doubles2 = m == n ? doubles : new double[m];
        boolean[] booleans = new boolean[n], booleans2 = m == n ? booleans : new boolean[m];
        String[] strings = new String[n], strings2 = m == n ? strings : new String[m];
        Object[] objects = new Object[m];
        for (int i = 0; i < n; i++) {
            ints[i] = i;
            longs[i] = i;
            chars[i] = (char) ('a' + i);
            bytes[i] = (byte) i;
            doubles[i] = i;
            booleans[i] = i % 3 == 0;
            strings[i] = "" + i;
        }
        System.arraycopy(ints, from, ints2, to, count);
        System.arraycopy(longs, from, longs2, to, count);
        System.arraycopy(chars, from, chars2, to, count);
        System.arraycopy(bytes, from, bytes2, to, count);
        System.arraycopy(doubles, from, doubles2, to, count);
        System.arraycopy(booleans, from, booleans2, to, count);
        System.arraycopy(strings, from, strings2, to, count);
        System.arraycopy(strings, 0, objects, 0, Math.min(n, m));
        for (int i = 0; i < m; i++) add(140, ints2[i] + "" + longs2[i] + chars2[i] + bytes2[i] + doubles2[i] + booleans2[i] + strings2[i] + objects[i]);
    }

    public static void main(String[] args) {
        state = Long.parseLong(args[0]);
        int count = Integer.parseInt(args[1]);
        if (args.length > 2) watch = Integer.parseInt(args[2]);
        characters(0, 0x110000);
        for (int i = 1; i <= count; i++) {
            wholes(whole(), whole(), random(140) - 70);
            reals(real(), real(), real(), random(2400) - 1200);
            if (i % 4 == 0) texts();
            if (i % 8 == 0) copies();
            if (i % 50000 == 0 || i == count) {
                System.out.println("after " + i);
                for (int j = 0; j < sums.length; j++) System.out.println(j + " " + sums[j]);
            }
        }
    }
}
