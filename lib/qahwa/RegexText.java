package qahwa;

// Characters as readers see them, for \X and \b{g}, and the equal ways to write them, for CANON_EQ.
class RegexText {
    // Pairs of first and last: letters of Indic scripts that a virama joins into one cluster.
    static final String LETTERS = "\u0915\u0939\u0958\u095f\u0978\u097f\u0995\u09a8\u09aa\u09b0\u09b2\u09b2\u09b6\u09b9\u09dc\u09dd\u09df\u09df\u09f0\u09f1"
        + "\u0a95\u0aa8\u0aaa\u0ab0\u0ab2\u0ab3\u0ab5\u0ab9\u0af9\u0af9\u0b15\u0b28\u0b2a\u0b30\u0b32\u0b33\u0b35\u0b39\u0b5c\u0b5d\u0b5f\u0b5f\u0b71\u0b71"
        + "\u0c15\u0c28\u0c2a\u0c39\u0c58\u0c5a\u0d15\u0d3a";
    static final String VIRAMAS = "\u094d\u094d\u09cd\u09cd\u0acd\u0acd\u0b4d\u0b4d\u0c4d\u0c4d\u0d4d\u0d4d";
    // Marks that start a cluster of their own.
    static final String APART = "\u102b\u102c\u1038\u1038\u1062\u1064\u1067\u106d\u1083\u1083\u1087\u108c\u108f\u108f\u109a\u109c\u1a61\u1a61\u1a63\u1a64"
        + "\uaa7b\uaa7b\uaa7d\uaa7d";
    // Signs that belong to what follows; the second list is of those above U+10000, without the 1.
    static final String BEFORE = "\u0600\u0605\u06dd\u06dd\u070f\u070f\u0890\u0891\u08e2\u08e2\u0d4e\u0d4e";
    static final String BEFORE_HIGH = "\u10bd\u10bd\u10cd\u10cd\u11c2\u11c3\u13d1\u13d1\u193f\u193f\u1941\u1941\u1a3a\u1a3a\u1a84\u1a89\u1d46\u1d46\u1f02\u1f02";
    // Composed characters that text never composes to.
    static final String NEVER = "\u0344\u0344\u0958\u095f\u09dc\u09df\u0a33\u0a5e\u0b5c\u0b5d\u0f43\u0fb9\u2adc\u2adc\ufb1d\ufb4e";

    static final int CONTROL = 1, MARK = 2, JOINER = 3, FLAG = 4, PREPEND = 5, L = 6, V = 7, T = 8, LV = 9, LVT = 10;

    static boolean in(String pairs, int c) {
        for (int i = 0; i < pairs.length(); i += 2) if (c >= pairs.charAt(i) && c <= pairs.charAt(i + 1)) return true;
        return false;
    }

    static int kind(int c) {
        if (c < 0x300) return c < 32 || c >= 127 && c < 160 || c == 0xAD ? CONTROL : 0;
        if (c == 0x200D) return JOINER;
        if (c >= 0x1100 && c < 0x1200) return c < 0x1160 ? L : c < 0x11A8 ? V : T;
        if (c >= 0xAC00 && c <= 0xD7A3) return (c - 0xAC00) % 28 == 0 ? LV : LVT;
        if (c >= 0xA960 && c <= 0xA97C) return L;
        if (c >= 0xD7B0 && c <= 0xD7C6 || c == 0x16D63 || c >= 0x16D67 && c <= 0x16D6A) return V;
        if (c >= 0xD7CB && c <= 0xD7FB) return T;
        if (c >= 0x1F1E6 && c <= 0x1F1FF) return FLAG;
        if (in(BEFORE, c) || c >> 16 == 1 && in(BEFORE_HIGH, c & 0xFFFF)) return PREPEND;
        if (c == 0xE33 || c == 0xEB3 || c == 0x200C || c == 0xFF9E || c == 0xFF9F || c >= 0x1F3FB && c <= 0x1F3FF || c >= 0xE0020 && c <= 0xE007F) return MARK;
        int t = RegexTables.category(c);
        if (t >= 6 && t <= 8) return in(APART, c) ? 0 : MARK;
        return t == 0 || t == 13 || t == 14 || t == 15 || t == 16 || t == 19 ? CONTROL : 0;
    }

    // Where the cluster ends that starts at `pos`. Its first character counts even if it goes past `end`.
    static int clusterEnd(CharSequence s, int pos, int end) {
        int c = Pattern.cpAt(s, pos, s.length()), i = pos + Character.charCount(c);
        if (i >= end) return i;
        if (c < 0x300 && s.charAt(i) < 0x300 && c != '\r') return i;
        int k = kind(c);
        boolean picture = c > 160 && RegexTables.inProp(10, c), odd = k == FLAG;
        int letter = in(LETTERS, c) ? 1 : 0;
        while (i < end) {
            int d = Pattern.cpAt(s, i, s.length()), m = kind(d);
            boolean joins;
            if (k == CONTROL || m == CONTROL) joins = c == '\r' && d == '\n';
            else if (m == MARK || m == JOINER || k == PREPEND) joins = true;
            else if (k == L) joins = m == L || m == V || m == LV || m == LVT;
            else if (k == LV || k == V) joins = m == V || m == T;
            else if (k == LVT || k == T) joins = m == T;
            else if (k == FLAG) joins = odd && m == FLAG;
            else joins = k == JOINER && picture && RegexTables.inProp(10, d);
            boolean consonant = in(LETTERS, d);
            if (!joins && !(letter == 2 && consonant)) break;
            if (consonant) letter = 1;
            else if (letter > 0) {
                if (in(VIRAMAS, d)) letter = 2;
                else if (m != JOINER && RegexTables.category(d) != 6) letter = 0;
            }
            odd = m == FLAG && !(k == FLAG && odd);
            c = d;
            k = m;
            i += Character.charCount(d);
        }
        return i;
    }

    // The two put together, or -1.
    static int compose(int a, int b) {
        if (a >= 0x1100 && a <= 0x1112 && b >= 0x1161 && b <= 0x1175) return 0xAC00 + ((a - 0x1100) * 21 + b - 0x1161) * 28;
        if (kind(a) == LV && b > 0x11A7 && b <= 0x11C2) return a + b - 0x11A7;
        int[] want = new int[8];
        int n = RegexTables.decompose(a, want, 0);
        want[n++] = b;
        int[] cps = RegexTables.nfd2Cp, off = RegexTables.nfd2Off, data = RegexTables.nfd2Data;
        for (int i = 0; i < cps.length; i++) {
            if (RegexTables.nfd2Len[i] != n || data[off[i] + n - 1] != b) continue;
            int k = 0;
            while (k < n && data[off[i] + k] == want[k]) k++;
            int c = cps[i];
            if (k == n && !in(NEVER, c) && (c < 0x1D15E || c > 0x1D1C0)) return c;
        }
        return -1;
    }

    static int[] decomposed(CharSequence s, int from, int end) {
        int[] a = new int[(end - from) * 4];
        int n = 0;
        while (from < end) {
            int c = Pattern.cpAt(s, from, end);
            n += RegexTables.decompose(c, a, n);
            from += Character.charCount(c);
        }
        for (int i = 1; i < n; i++) {
            int c = a[i], cc = RegexTables.ccc(c), j = i;
            while (cc != 0 && j > 0 && RegexTables.ccc(a[j - 1]) > cc) {
                a[j] = a[j - 1];
                j--;
            }
            a[j] = c;
        }
        return Arrays.copyOf(a, n);
    }

    static int[] composed(int[] a) {
        int[] r = new int[a.length];
        int n = 0, base = -1, before = 0;
        for (int i = 0; i < a.length; i++) {
            int c = a[i], cc = RegexTables.ccc(c);
            int all = base >= 0 && (base == n - 1 || before < cc && before != 0) ? compose(r[base], c) : -1;
            if (all >= 0) {
                r[base] = all;
                continue;
            }
            if (cc == 0) base = n;
            before = cc;
            r[n++] = c;
        }
        return Arrays.copyOf(r, n);
    }

    static String text(int[] a) {
        return new String(a, 0, a.length);
    }

    static void add(ArrayList<String> all, String s) {
        if (!all.contains(s)) all.add(s);
    }

    // Every order of the marks from `at` on that means the same, and what each composes to.
    static void orders(int[] a, int at, ArrayList<String> all) {
        int n = a.length;
        if (at == n) {
            add(all, text(a));
            int c = n > 1 ? compose(a[0], a[1]) : -1;
            if (c < 0) return;
            int[] b = Arrays.copyOfRange(a, 1, n);
            b[0] = c;
            orders(b, 1, all);
            return;
        }
        for (int i = at; i < n; i++) {
            int c = a[i], j = at;
            while (j < i && RegexTables.ccc(a[j]) != RegexTables.ccc(c)) j++;
            if (j < i) continue;
            int[] b = Arrays.copyOf(a, n);
            for (j = i; j > at; j--) b[j] = b[j - 1];
            b[at] = c;
            orders(b, at + 1, all);
        }
    }

    // The end of the class that opens at `i`, or 0 if nothing closes it.
    static int classEnd(String s, int i) {
        int depth = 0;
        for (; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c == '\\') i++;
            else if (c == '[') depth++;
            else if (c == ']' && --depth == 0) return i + 1;
        }
        return 0;
    }

    // A pattern for CANON_EQ: each character with several spellings becomes a group of them.
    static String spellings(String s) {
        StringBuilder out = new StringBuilder();
        int n = s.length();
        // Whether a class is never closed. What follows counts as plain text then.
        boolean open = false;
        for (int i = 0; i < n;) {
            char c = s.charAt(i);
            int e = c == '[' && !open ? classEnd(s, i) : 0;
            if (c == '[' && e == 0) open = true;
            if (e > 0) {
                out.append(text(composed(decomposed(s, i, e))));
                i = e;
                continue;
            }
            e = i + 1;
            if (c == '\\' && e < n && (s.charAt(e) == '\\' || s.charAt(e) == '[')) e++;
            else if ("\\$()*+.?[]^{|}".indexOf(c) < 0) e = clusterEnd(s, i, n);
            String raw = s.substring(i, e);
            i = e;
            if (raw.length() == 1 && c < 0xC0) {
                out.append(c);
                continue;
            }
            int[] apart = decomposed(raw, 0, raw.length());
            ArrayList<String> all = new ArrayList<>();
            all.add(raw);
            if (apart.length > 1 && RegexTables.category(apart[1]) == 6) {
                orders(apart, 1, all);
            } else {
                String one = text(composed(apart)), two = text(apart);
                if (raw.equals(one) && raw.equals(two)) {
                    out.append(raw);
                    continue;
                }
                all.add(two);
                add(all, one);
            }
            for (int k = 0; k < all.size(); k++) out.append(k == 0 ? "(?:" : "|").append(all.get(k));
            out.append(')');
        }
        return out.toString();
    }

    // For a class in a pattern with CANON_EQ: the longest start of the cluster at `pos` that is one character of the class. -1 if none is.
    static int stepClass(Pattern.Node n, CharSequence s, int pos, int end) {
        int c = Pattern.cpAt(s, pos, s.length()), one = pos + Character.charCount(c), e = clusterEnd(s, pos, end);
        if (e <= one) return Pattern.is(n, c) ? one : -1;
        while (e > one) {
            int[] a = composed(decomposed(s, pos, e));
            if (a.length == 1 && Pattern.is(n, a[0])) return e;
            e--;
            if (Character.isLowSurrogate(s.charAt(e)) && Character.isHighSurrogate(s.charAt(e - 1))) e--;
        }
        return -1;
    }
}
