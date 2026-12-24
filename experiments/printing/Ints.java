/** Integer.parseInt and its relatives, with Java's messages. */
final class Ints {
    static NumberFormatException error(String m) { return new NumberFormatException(m); }
    static NumberFormatException bad(String s, int radix) {
        return error("For input string: \"" + s + "\"" + (radix == 10 ? "" : " under radix " + radix));
    }
    static void radix(int r) {
        if (r < 2) throw error("radix " + r + " less than Character.MIN_RADIX");
        if (r > 36) throw error("radix " + r + " greater than Character.MAX_RADIX");
    }

    /** bits is 32 or 64. */
    static long parse(String s, int radix, int bits) {
        if (s == null) throw error("Cannot parse null string");
        radix(radix);
        long[] v = new long[1];
        if (scan(s, 0, s.length(), radix, bits, v) >= 0) throw bad(s, radix);
        return v[0];
    }

    /** The part of s from b to e. */
    static long part(String s, int b, int e, int radix, int bits) {
        radix(radix);
        if (b == e) throw bad("", radix);
        long[] v = new long[1];
        int at = scan(s, b, e, radix, bits, v);
        if (at >= 0) throw error("Error at index " + (at - b) + " in: \"" + s.substring(b, e) + "\"");
        return v[0];
    }

    /** Index of the first character that cannot be used, or -1. Counts down, so that the lowest value fits. */
    private static int scan(String s, int b, int e, int radix, int bits, long[] out) {
        boolean neg = b < e && s.charAt(b) == '-';
        int i = neg || b < e && s.charAt(b) == '+' ? b + 1 : b;
        if (i == e) return i;
        long min = -1L << bits - 1, limit = neg ? min : min + 1, v = 0;
        for (; i < e; i++) {
            int d = Character.digit(s.charAt(i), radix);
            if (d < 0 || v < limit / radix || v * radix < limit + d) return i;
            v = v * radix - d;
        }
        out[0] = neg ? v : -v;
        return -1;
    }

    static long unsigned(String s, int radix, int bits) {
        if (s == null) throw error("Cannot parse null string");
        radix(radix);
        int n = s.length();
        if (n == 0) throw bad(s, radix);
        if (s.charAt(0) == '-') throw error("Illegal leading minus sign on unsigned string " + s + ".");
        int i = s.charAt(0) == '+' ? 1 : 0;
        if (i == n) throw bad(s, radix);
        long v = 0, max = bits == 64 ? -1 : 0xFFFFFFFFL;
        for (; i < n; i++) {
            int d = Character.digit(s.charAt(i), radix);
            if (d < 0) throw bad(s, radix);
            if (Long.compareUnsigned(v, Long.divideUnsigned(max - d, radix)) > 0)
                throw error("String value " + s + " exceeds range of unsigned " + (bits == 64 ? "long." : "int."));
            v = v * radix + d;
        }
        return bits == 64 ? v : (int) v;
    }

    /** Short.parseShort and Byte.parseByte. */
    static long small(String s, int radix, int bits) {
        long v = parse(s, radix, 32);
        if (v != v << 64 - bits >> 64 - bits) throw error("Value out of range. Value:\"" + s + "\" Radix:" + radix);
        return v;
    }

    static long decode(String s, int bits) {
        if (bits < 32) {
            long v = decode(s, 32);
            if (v != v << 64 - bits >> 64 - bits) throw error("Value " + v + " out of range from input " + s);
            return v;
        }
        if (s.isEmpty()) throw error("Zero length string");
        boolean neg = s.charAt(0) == '-';
        int i = neg || s.charAt(0) == '+' ? 1 : 0, radix = 10;
        if (s.startsWith("0x", i) || s.startsWith("0X", i)) { i += 2; radix = 16; }
        else if (s.startsWith("#", i)) { i++; radix = 16; }
        else if (s.startsWith("0", i) && s.length() > i + 1) { i++; radix = 8; }
        if (s.startsWith("-", i) || s.startsWith("+", i)) throw error("Sign character in wrong position");
        return parse(neg ? "-" + s.substring(i) : s.substring(i), radix, bits);
    }
}
