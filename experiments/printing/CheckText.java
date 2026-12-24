import java.util.*;
import java.util.function.*;

/** Reading numbers from good and bad text: result or exception, message included, against the JDK. */
final class CheckText {
    static long bad, threw, total;
    static String run(Supplier<Object> s) {
        try { return s.get().toString(); } catch (RuntimeException e) { return e.toString(); }
    }
    static void same(String what, String s, Supplier<Object> mine, Supplier<Object> jdk) {
        String a = run(mine), b = run(jdk);
        total++;
        if (b.contains("Exception")) threw++;
        if (!a.equals(b) && ++bad < 15) System.out.printf("%s [%.80s]%n  mine %.140s%n  jdk  %.140s%n", what, s, a, b);
    }
    static void floats(String s) {
        same("double", s, () -> Double.doubleToLongBits(Num.parseDouble(s)), () -> Double.doubleToLongBits(Double.parseDouble(s)));
        same("float", s, () -> Float.floatToIntBits(Num.parseFloat(s)), () -> Float.floatToIntBits(Float.parseFloat(s)));
    }
    static void ints(String s, int r) {
        same("int/" + r, s, () -> Ints.parse(s, r, 32), () -> Integer.parseInt(s, r));
        same("long/" + r, s, () -> Ints.parse(s, r, 64), () -> Long.parseLong(s, r));
        same("short/" + r, s, () -> Ints.small(s, r, 16), () -> Short.parseShort(s, r));
        same("byte/" + r, s, () -> Ints.small(s, r, 8), () -> Byte.parseByte(s, r));
        same("uint/" + r, s, () -> Ints.unsigned(s, r, 32), () -> Integer.parseUnsignedInt(s, r));
        same("ulong/" + r, s, () -> Ints.unsigned(s, r, 64), () -> Long.parseUnsignedLong(s, r));
        if (s == null) return;
        same("decode int", s, () -> Ints.decode(s, 32), () -> Integer.decode(s));
        same("decode long", s, () -> Ints.decode(s, 64), () -> Long.decode(s));
        same("decode short", s, () -> Ints.decode(s, 16), () -> Short.decode(s));
        same("decode byte", s, () -> Ints.decode(s, 8), () -> Byte.decode(s));
    }
    static void part(String s, int b, int e, int r) {
        same("int " + b + ".." + e + "/" + r, s, () -> Ints.part(s, b, e, r, 32), () -> Integer.parseInt(s, b, e, r));
        same("long " + b + ".." + e + "/" + r, s, () -> Ints.part(s, b, e, r, 64), () -> Long.parseLong(s, b, e, r));
    }
    static String pick(Random r, String alphabet, int max) {
        StringBuilder b = new StringBuilder();
        for (int n = r.nextInt(max + 1); n > 0; n--) b.append(alphabet.charAt(r.nextInt(alphabet.length())));
        return b.toString();
    }
    /** One random edit, so that most of the text stays valid. */
    static String edit(Random r, String s) {
        int i = r.nextInt(s.length() + 1);
        String c = pick(r, "0123456789.eE+-xXpPfFdDaN_ ,\0\u0661", 1);
        return s.substring(0, i) + c + s.substring(Math.min(s.length(), i + r.nextInt(2)));
    }
    public static void main(String[] a) {
        int n = Integer.parseInt(a[0]);
        Random r = new Random(7);
        long t0 = System.nanoTime();
        // Hexadecimal: every value's own text, random texts, and exact halfway points with a digit just beside them.
        for (int i = 0; i < n; i++) {
            double v = Double.longBitsToDouble(r.nextLong());
            float f = Float.intBitsToFloat(r.nextInt());
            floats(Double.toHexString(v)); floats(Float.toHexString(f));
            floats("0x" + pick(r, "0123456789abcdefABCDEF", 24) + "." + pick(r, "00000123456789abcdefABCDEF", 24) + "p" + (r.nextInt(2400) - 1200));
            long half = (r.nextLong() >>> 11 | 1L << 52) << 1 | 1, halfF = (r.nextInt() >>> 8 | 1L << 23) << 1 | 1;
            int e = r.nextInt(2200) - 1150, eF = r.nextInt(300) - 180;
            for (String tail : new String[]{"", ".0000000000000001", ".000000000000000000"}) {
                floats("0x" + Long.toHexString(half) + tail + "p" + e); floats("0x" + Long.toHexString(half - 1) + ".ffffffffff" + "p" + e);
                floats("0x" + Long.toHexString(halfF) + tail + "p" + eF);
            }
            long sub = r.nextLong() >>> r.nextInt(64);          // around the subnormals
            floats("0x" + Long.toHexString(sub) + "p" + (-1074 - r.nextInt(70))); floats("0x" + Long.toHexString(sub) + "p" + (-149 - r.nextInt(70)));
        }
        System.out.println("hexadecimal: " + total + " texts, mismatches " + bad);
        // Wrong text: random characters, and good text with one edit.
        for (int i = 0; i < n; i++) {
            floats(pick(r, "01.eE+-xXpPfd", 8)); floats(pick(r, "0123456789.eE+-xXpPfFdDaINn \t\0", 10));
            floats(edit(r, "" + r.nextInt(1000) / 8.0)); floats(edit(r, "0x1." + r.nextInt(99) + "p" + r.nextInt(9))); floats(edit(r, "Infinity")); floats(edit(r, "-NaN"));
            floats(edit(r, r.nextInt(99) + "e" + (r.nextInt(99) - 50)));
            int radix = new int[]{10, 10, 10, 16, 2, 8, 36, r.nextInt(42) - 2}[r.nextInt(8)];
            ints(pick(r, "0123456789+-xX#aAfFzZ \u0661\uff11", 6), radix); ints(pick(r, "+-", 1) + pick(r, "0123456789", 22), radix);
            long near = new long[]{1L << 7, 1L << 8, 1L << 15, 1L << 31, 1L << 32, Long.MIN_VALUE, 0}[r.nextInt(7)] + r.nextInt(5) - 2;
            for (String s : new String[]{Long.toString(near, 10), "-" + near, "+" + near, Long.toUnsignedString(near), "0x" + Long.toHexString(near), "-#" + Long.toHexString(near), "-0" + Long.toOctalString(near)}) {
                ints(s, 10); ints(s, radix); ints(edit(r, s), radix);
            }
            String s = "ab" + edit(r, Long.toString(near)) + pick(r, "0123456789x-", 5);
            int b = r.nextInt(s.length() + 1);
            part(s, b, b + r.nextInt(s.length() - b + 1), radix); part(s, 2, s.length(), 10);
        }
        ints(null, 10); ints(null, 99); ints("", 10); ints("", 99); ints("-", 99); ints("5", 1);
        for (int len = 990; len < 1100; len++) { floats("12345678".repeat(150).substring(0, len) + "x"); floats(" ".repeat(20) + "3".repeat(len) + "e "); }
        floats("0x" + "1".repeat(3000)); floats("0x" + "1".repeat(3000) + "p-11000"); floats("0x0." + "0".repeat(3000) + "1p12000");
        for (String s : new String[]{"0x1p99999999999", "0x1p-99999999999", "-0x0p99999999999", "1e99999999999", "-1e-99999999999", "0x1p2147483648", "", " ", "\0"}) floats(s);
        System.out.println("all: " + total + " calls, " + threw + " of them throw, mismatches " + bad + ", " + (System.nanoTime() - t0) / 1000000 + " ms");
        if (bad != 0) System.exit(1);
    }
}
