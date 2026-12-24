package qahwa;

// What `+` does with strings.
class Text {
    static String of(String x) {
        return x == null ? "null" : x;
    }

    static String of(Object x) {
        if (x == null) return "null";
        String s = x.toString();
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
        Chars to = a.chars();
        if (m == 0) return new String(to, n);
        Chars from = b.chars();
        if (all > Mem.size(to) || Mem.get(to, n) != 0 || Mem.get(from, 0) == 0) {
            Chars old = to;
            to = Mem.chars(all + (all >> 1) + 8);
            Mem.copy(to, 0, old, 0, n);
        }
        Mem.copy(to, n, from, 0, m);
        return new String(to, all);
    }

    // For `switch`.
    static int hash(String s) {
        return s.hashCode();
    }

    static boolean same(String a, String b) {
        return a.equals(b);
    }
}
