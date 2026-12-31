package qahwa;

// What `+` does with strings.
class Text {
    static String of(String x) {
        return x == null ? "null" : x;
    }

    static String of(Object x) {
        String s = String.valueOf(x);
        return s == null ? "null" : s;
    }

    static String of(boolean x) {
        return x ? "true" : "false";
    }

    static String of(char x) {
        Chars c = Mem.chars(1);
        Mem.set(c, 0, x);
        return new String(c, 1);
    }

    static String of(int x) {
        return ascii(Numbers.TEXT, Numbers.text(x));
    }

    static String of(long x) {
        return ascii(Numbers.TEXT, Numbers.text(x));
    }

    static String of(float x) {
        return ascii(Numbers.TEXT, Numbers.text(x));
    }

    static String of(double x) {
        return ascii(Numbers.TEXT, Numbers.text(x));
    }

    // For sizes that can be larger than engines allow.
    static Chars room(int n) {
        if (n > 536870000) Fail.size(n);
        return Mem.chars(n);
    }

    // A string of bytes in memory.
    static String ascii(int at, int size) {
        Chars c = Mem.chars(size);
        for (int i = 0; i < size; i++) Mem.set(c, i, Mem.load8(at + i));
        return new String(c, size);
    }

    // A string can be the first part of a larger array. If the next place there is still 0, nobody has
    // used the rest, and `b` goes there without copying `a`. So `s = s + x` in a loop stays fast. `b` may
    // not start with 0, which would look unused.
    static String join(String a, String b) {
        int n = a.length, m = b.length, all = n + m;
        Chars to = a.text();
        if (m == 0) return new String(to, n);
        Chars from = b.text();
        if (all > Mem.size(to) || Mem.get(to, n) != 0 || Mem.get(from, 0) == 0) {
            Chars old = to;
            to = room(all > 300000000 ? all : all + (all >> 1) + 8);
            Mem.copy(to, 0, old, 0, n);
        }
        Mem.copy(to, n, from, 0, m);
        return new String(to, all);
    }

    // The character at `i`, together with the next unit if they are two halves.
    static int codePoint(Chars c, int i, int end) {
        char a = Mem.get(c, i);
        if (a >>> 10 == 54 && i + 1 < end) {
            char b = Mem.get(c, i + 1);
            if (b >>> 10 == 55) return (a - 0xD800 << 10) + (b - 0xDC00) + 0x10000;
        }
        return a;
    }

    // The same, but the unit at `i` can also be the second half.
    static int around(Chars c, int start, int i, int end) {
        if (i > start && Mem.get(c, i) >>> 10 == 55 && Mem.get(c, i - 1) >>> 10 == 54) i--;
        return codePoint(c, i, end);
    }

    // The first copy is in place. Double the filled prefix until the remaining part fits.
    static void repeat(Chars c, int at, int n, int total) {
        while (n < total) {
            int more = n < total - n ? n : total - n;
            Mem.copy(c, at + n, c, at, more);
            n += more;
        }
    }

    // The first place from `from` on where the first `n` units of `c` have the `m` units of `d`, or -1.
    static int find(Chars c, int n, Chars d, int m, int from) {
        if (from < 0) from = 0;
        if (m == 0) return from < n ? from : n;
        char first = Mem.get(d, 0);
        for (int i = from; i <= n - m; i++) {
            if (Mem.get(c, i) == first) {
                int j = 1;
                while (j < m && Mem.get(c, i + j) == Mem.get(d, j)) j++;
                if (j == m) return i;
            }
        }
        return -1;
    }

    static int findLast(Chars c, int n, Chars d, int m, int from) {
        for (int i = from < n - m ? from : n - m; i >= 0; i--) {
            int j = 0;
            while (j < m && Mem.get(c, i + j) == Mem.get(d, j)) j++;
            if (j == m) return i;
        }
        return -1;
    }

    // The same for one character, which can be two units.
    static int find(Chars c, int ch, int from, int end) {
        if (ch >>> 16 == 0) {
            for (int i = from; i < end; i++) if (Mem.get(c, i) == ch) return i;
        } else {
            for (int i = from; i < end; i++) if (codePoint(c, i, end) == ch) return i;
        }
        return -1;
    }

    static int findLast(Chars c, int n, int ch, int from) {
        for (int i = from < n ? from : n - 1; i >= 0; i--) if (ch >>> 16 == 0 ? Mem.get(c, i) == ch : codePoint(c, i, n) == ch) return i;
        return -1;
    }

    // For `switch`.
    static int hash(String s) {
        return s.hashCode();
    }

    static boolean same(String a, String b) {
        return a.equals(b);
    }
}
