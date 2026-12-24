package qahwa;

// Text to numbers. `Fail.inside` gets the lines of the JDK's own code, because students see these errors often.
class Parse {
    static void number(String m, String inside) {
        Fail.raise("java.lang.NumberFormatException", m, inside);
    }

    // The place of the character that does not fit, or -1.
    static int wrong;

    static long digits(Chars c, int from, int to, int radix, boolean wide) {
        boolean minus = false;
        int i = from;
        long x = 0, limit = wide ? -Long.MAX_VALUE : -Integer.MAX_VALUE;
        char first = Mem.get(c, i);
        if (first == '-' || first == '+') {
            if (first == '-') {
                minus = true;
                limit--;
            }
            i++;
        }
        wrong = i;
        if (i == to) return 0;
        // Below 0, because there is one more number there.
        long most = limit / radix;
        for (; i < to; i++) {
            wrong = i;
            int d = Character.digit(Mem.get(c, i), radix);
            if (d < 0 || x < most) return 0;
            x *= radix;
            if (x < limit + d) return 0;
            x -= d;
        }
        wrong = -1;
        return minus ? x : -x;
    }

    // `ten` is for the method without a radix, which calls the other one.
    static long integer(String s, int radix, boolean wide, boolean ten) {
        String m = null;
        int line = 0;
        if (s == null) {
            m = "Cannot parse null string";
            line = wide ? 556 : 527;
        } else if (radix < 2 || radix > 36) {
            m = radix(radix);
            line = radix < 2 ? wide ? 560 : 531 : wide ? 565 : 536;
        } else {
            if (s.length > 0) {
                long x = digits(s.chars(), 0, s.length, radix, wide);
                if (wrong < 0) return x;
                line = wide ? 594 : 565;
            } else {
                line = wide ? 571 : 542;
            }
        }
        String method = wide ? "java.lang.Long.parseLong(Long.java:" : "java.lang.Integer.parseInt(Integer.java:";
        String inside = method + line + ")";
        if (m == null) {
            m = "For input string: \"" + s + "\"" + (radix == 10 ? "" : " under radix " + radix);
            inside = "java.lang.NumberFormatException.forInputString(NumberFormatException.java:67)\n" + inside;
        }
        if (ten) inside = inside + "\n" + method + (wide ? 698 : 662) + ")";
        number(m, inside);
        return 0;
    }

    static String radix(int radix) {
        return "radix " + radix + (radix < 2 ? " less than Character.MIN_RADIX" : " greater than Character.MAX_RADIX");
    }

    static long part(CharSequence s, int from, int to, int radix, boolean wide) {
        if (s == null) Fail.raise("java.lang.NullPointerException", null, "");
        int n = s.length();
        if (from < 0 || from > to || to > n) Fail.raise("java.lang.IndexOutOfBoundsException", Fail.between(from, to, n), "");
        if (radix < 2 || radix > 36) number(radix(radix), "");
        if (from == to) number("For input string: \"\"", "");
        Chars c = Mem.chars(to - from);
        for (int i = from; i < to; i++) Mem.set(c, i - from, s.charAt(i));
        long x = digits(c, 0, to - from, radix, wide);
        if (wrong >= 0) number("Error at index " + wrong + " in: \"" + s.subSequence(from, to) + "\"", "");
        return x;
    }

    static void real(String m, String line) {
        String f = "jdk.internal.math.FloatingDecimal.";
        number(m, f + line + ")\n" + f + "parseDouble(FloatingDecimal.java:110)\njava.lang.Double.parseDouble(Double.java:971)");
    }

    // Java's message has the text before `trim`, and shortens it when it is longer than 1,000.
    static void bad(String s, String line) {
        int n = s.length;
        if (n > 1000) s = s.substring(0, 497) + " ... " + s.substring(n - 498);
        real("For input string: \"" + s + "\"", "check(FloatingDecimal.java:2324)\njdk.internal.math.FloatingDecimal." + line);
    }

    static boolean is(Chars c, int i, int end, String word) {
        if (end - i != word.length) return false;
        for (int j = 0; j < word.length; j++) if (Mem.get(c, i + j) != Mem.get(word.chars(), j)) return false;
        return true;
    }

    // Decimal or hexadecimal text to the bits of a number with `bits` bits of fraction; see
    // docs/research/f8-printing-numbers.md. The other numbers are as in `Numbers.real`.
    static long real(String s, int bits, int bias, int max, int place) {
        if (s == null) {
            Fail.raise("java.lang.NullPointerException", "Cannot invoke \"String.length()\" because \"in\" is null",
                "jdk.internal.math.FloatingDecimal.readJavaFormatString(FloatingDecimal.java:1861)\njdk.internal.math.FloatingDecimal.parseDouble(FloatingDecimal.java:110)\njava.lang.Double.parseDouble(Double.java:971)");
        }
        Chars c = s.chars();
        int i = s.strip(true, true), n = s.strip(false, true);
        if (i >= n) real("empty String", "readJavaFormatString(FloatingDecimal.java:1866");
        long sign = 0, infinity = (long) max << bits;
        char first = Mem.get(c, i);
        if (first == '-' || first == '+') {
            if (first == '-') sign = 1L << place;
            i++;
        }
        first = i < n ? Mem.get(c, i) : '\0';
        if (is(c, i, n, "NaN")) return infinity | 1L << bits - 1;
        if (is(c, i, n, "Infinity")) return sign | infinity;
        if (first == 'N' || first == 'I') {
            bad(s, "scanSymbolic(FloatingDecimal.java:2297)\njdk.internal.math.FloatingDecimal.readJavaFormatString(FloatingDecimal.java:" + (first == 'N' ? 1893 : 1889));
        }
        boolean hex = first == '0' && i + 1 < n && (Mem.get(c, i + 1) | 32) == 'x';
        if (hex) i += 2;
        int start = i, e = 0, used = 0, keep = hex ? 15 : 18;
        long w = 0;
        boolean dot = false, any = false, more = false;
        for (; i < n; i++) {
            char x = Mem.get(c, i);
            if (x == '.') {
                if (dot) real("multiple points", "checkMultiplePoints(FloatingDecimal.java:2308)\njdk.internal.math.FloatingDecimal.readJavaFormatString(FloatingDecimal.java:1923");
                dot = true;
                continue;
            }
            int d = x < 128 ? Character.digit(x, hex ? 16 : 10) : -1;
            if (d < 0) break;
            any = true;
            if (dot) e--;
            if (used < keep) {
                w = w * (hex ? 16 : 10) + d;
                if (w != 0) used++;
            } else {
                e++;
                more |= d != 0;
            }
        }
        int end = i, x = 0;
        String line = "readJavaFormatString(FloatingDecimal.java:";
        if (!any) bad(s, line + 1928);
        boolean exponent = i < n && (Mem.get(c, i) | 32) == (hex ? 'p' : 'e');
        if (hex && !exponent) bad(s, line + 1961);
        if (exponent) {
            i++;
            boolean minus = i < n && Mem.get(c, i) == '-';
            if (i < n && (minus || Mem.get(c, i) == '+')) i++;
            int from = i;
            for (; i < n && Mem.get(c, i) >= '0' && Mem.get(c, i) <= '9'; i++) if (x < 99999999) x = x * 10 + Mem.get(c, i) - '0';
            if (i == from) bad(s, line + 1950);
            if (minus) x = -x;
        }
        if (i < n) {
            int last = Mem.get(c, i) | 32;
            if (last == 'f' || last == 'd') i++;
        }
        if (i != n) bad(s, line + 1969);
        if (w == 0) return sign;
        if (hex) {
            int z = Mem.zeros(w);
            return sign | pack(w << z, more ? 1 : 0, 63 - z + 4 * e + x, bits, bias, infinity);
        }
        long r = round(w, e + x, bits, bias, infinity);
        // More than 18 digits next to a place where rounding changes: compare exactly.
        if (more && r != round(w + 1, e + x, bits, bias, infinity) && above(c, start, end, x, r, bits, bias)) r++;
        return sign | r;
    }

    // The nearest number to w * 10^e, or the even one of two; w has at most 18 digits, or is 10^18.
    static long round(long w, int e, int bits, int bias, long infinity) {
        if (e > 310) return infinity;
        if (e < -345) return 0;
        int z = Mem.zeros(w);
        w <<= z;
        Numbers.power(e);
        for (int i = 0; i < 16; i += 4) Mem.store32(Numbers.BASE + i, 0);
        Mem.store32(Numbers.BASE + 16, (int) w);
        Mem.store32(Numbers.BASE + 20, (int) (w >>> 32));
        int top = 63 - z + (e * 1741647 >> 19);
        if (Numbers.multiply(Numbers.POWER)) top++;
        return pack(Numbers.pair(Numbers.POWER + 16), Numbers.pair(Numbers.POWER + 8), top, bits, bias, infinity);
    }

    // Rounds a number in [2^top, 2^(top + 1)) that starts with the bits of `high`, the first of which is 1, and `next`.
    static long pack(long high, long next, int top, int bits, int bias, long infinity) {
        int e = top + bias - bits;
        if (e >= (int) (infinity >>> bits)) return infinity;
        int drop = 63 - bits + (e < 1 ? 1 - e : 0);
        if (drop > 64) return 0;
        long c = drop == 64 ? 0 : high >>> drop;
        long half = 1L << drop - 1, rest = high & (half << 1) - 1;
        boolean tie = rest == half && next == 0 || rest == half - 1 && next == -1;
        if (tie ? (c & 1) != 0 : rest + Long.MIN_VALUE >= half + Long.MIN_VALUE) c++;
        long r = e < 1 ? c : ((long) (e - 1) << bits) + c;
        return r < infinity ? r : infinity;
    }

    // Is the text above the middle between the number `r` and the next one, or on it and `r` is odd?
    static boolean above(Chars c, int start, int end, int x, long r, int bits, int bias) {
        int[] a = new int[260], b = new int[260];
        int e = (int) (r >>> bits), used = 0;
        long m = r & (1L << bits) - 1;
        if (e != 0) m |= 1L << bits;
        int two = (e > 1 ? e : 1) - bias - 1;
        m = 2 * m + 1;
        b[0] = (int) m;
        b[1] = (int) (m >>> 32);
        // No middle has more than 770 digits, so of the rest only counts whether something follows.
        boolean dot = false, more = false;
        for (int i = start; i < end; i++) {
            if (Mem.get(c, i) == '.') {
                dot = true;
                continue;
            }
            int d = Mem.get(c, i) - '0';
            if (dot) x--;
            if (used < 800) {
                times(a, 10, d);
                if (used > 0 || d > 0) used++;
            } else {
                x++;
                more |= d > 0;
            }
        }
        int[] ten = x < 0 ? b : a, half = two < 0 ? a : b;
        for (int i = x < 0 ? -x : x; i > 0; i--) times(ten, 10, 0);
        for (int i = two < 0 ? -two : two; i > 0; i -= 16) times(half, i < 16 ? 1 << i : 65536, 0);
        for (int i = a.length - 1; i >= 0; i--) if (a[i] != b[i]) return a[i] + 0x80000000 > b[i] + 0x80000000;
        return more || (r & 1) != 0;
    }

    static void times(int[] a, int by, int add) {
        long carry = add;
        for (int i = 0; i < a.length; i++) {
            carry += (a[i] & 0xFFFFFFFFL) * by;
            a[i] = (int) carry;
            carry >>>= 32;
        }
    }
}
