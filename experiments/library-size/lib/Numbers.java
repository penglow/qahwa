package lib;

/** Original implementation, from the public API documentation of Integer and Long. */
public final class Numbers {
    static int digits(int v) {
        int n = 1;
        if (v < 0) {
            n = 2;
        } else {
            v = -v;
        }
        while (v <= -10) {
            v /= 10;
            n++;
        }
        return n;
    }

    static void write(int v, char[] out, int end) {
        boolean negative = v < 0;
        if (!negative) {
            v = -v;
        }
        do {
            int q = v / 10;
            end--;
            out[end] = (char) ('0' + (q * 10 - v));
            v = q;
        } while (v != 0);
        if (negative) {
            out[end - 1] = '-';
        }
    }

    public static String toString(int v) {
        int n = digits(v);
        char[] out = new char[n];
        write(v, out, n);
        return new String(out, 0, n);
    }

    public static String toString(long v) {
        char[] out = new char[20];
        int at = 20;
        boolean negative = v < 0;
        if (!negative) {
            v = -v;
        }
        do {
            long q = v / 10;
            at--;
            out[at] = (char) ('0' + (int) (q * 10 - v));
            v = q;
        } while (v != 0);
        if (negative) {
            at--;
            out[at] = '-';
        }
        return new String(out, at, 20 - at);
    }

    public static String toString(int v, int radix) {
        if (radix < 2 || radix > 36) {
            radix = 10;
        }
        char[] out = new char[33];
        int at = 33;
        boolean negative = v < 0;
        if (!negative) {
            v = -v;
        }
        do {
            int d = -(v % radix);
            at--;
            out[at] = (char) (d < 10 ? '0' + d : 'a' - 10 + d);
            v /= radix;
        } while (v != 0);
        if (negative) {
            at--;
            out[at] = '-';
        }
        return new String(out, at, 33 - at);
    }

    static String unsigned(int v, int shift) {
        char[] out = new char[32];
        int at = 32;
        int mask = (1 << shift) - 1;
        do {
            int d = v & mask;
            at--;
            out[at] = (char) (d < 10 ? '0' + d : 'a' - 10 + d);
            v >>>= shift;
        } while (v != 0);
        return new String(out, at, 32 - at);
    }

    public static String toHexString(int v) {
        return unsigned(v, 4);
    }

    public static String toBinaryString(int v) {
        return unsigned(v, 1);
    }

    static int digit(char c, int radix) {
        int d = -1;
        if (c >= '0' && c <= '9') {
            d = c - '0';
        } else if (c >= 'a' && c <= 'z') {
            d = c - 'a' + 10;
        } else if (c >= 'A' && c <= 'Z') {
            d = c - 'A' + 10;
        }
        return d < radix ? d : -1;
    }

    public static int parseInt(String s, int radix) {
        if (s == null) {
            throw new NumberFormatException("Cannot parse null string: null");
        }
        int n = s.length();
        int i = 0;
        boolean negative = false;
        if (n > 0 && (s.charAt(0) == '-' || s.charAt(0) == '+')) {
            negative = s.charAt(0) == '-';
            i = 1;
        }
        if (i == n) {
            throw new NumberFormatException(s);
        }
        long value = 0;
        while (i < n) {
            int d = digit(s.charAt(i), radix);
            value = value * radix + d;
            if (d < 0 || value > 2147483648L) {
                throw new NumberFormatException(s);
            }
            i++;
        }
        if (negative) {
            value = -value;
        }
        if (value > 2147483647L) {
            throw new NumberFormatException(s);
        }
        return (int) value;
    }

    public static int parseInt(String s) {
        return parseInt(s, 10);
    }

    public static int bitCount(int v) {
        int n = 0;
        while (v != 0) {
            v &= v - 1;
            n++;
        }
        return n;
    }

    public static int compare(int a, int b) {
        return a < b ? -1 : a == b ? 0 : 1;
    }
}
