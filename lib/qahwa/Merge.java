package qahwa;

// The second half of the merge sort that Tim Peters describes in listsort.txt: `java.util.TimSort` and
// `ComparableTimSort` find the runs, and this merges them. The order of the comparisons is that of the JDK, but
// a stack trace does not show these methods.
class Merge {
    static final Comparator<Object> NATURAL = new Natural();

    private static class Natural implements Comparator<Object> {
        public int compare(Object a, Object b) {
            return ((Comparable<Object>) a).compareTo(b);
        }
    }

    private final Object[] a;
    private final Comparator<Object> c;
    private int gallop = 7;
    private final int[] base = new int[50], len = new int[50];
    private int size;

    Merge(Object[] array, Comparator<Object> comparator) {
        a = array;
        c = comparator;
    }

    // The shortest run for `n` elements.
    static int least(int n) {
        int odd = 0;
        while (n >= 32) {
            odd |= n & 1;
            n >>= 1;
        }
        return n + odd;
    }

    void push(int from, int n) {
        base[size] = from;
        len[size++] = n;
    }

    // Merges until the lengths fall fast enough, or until one run is left.
    void collapse(boolean all) {
        while (size > 1) {
            int i = size - 2;
            boolean steep = !(i > 0 && len[i - 1] <= len[i] + len[i + 1] || i > 1 && len[i - 2] <= len[i - 1] + len[i]);
            if (!all && steep && len[i] > len[i + 1]) return;
            if (i > 0 && (all || !steep) && len[i - 1] < len[i + 1]) i--;
            merge(i, all);
        }
    }

    private void merge(int i, boolean all) {
        int b1 = base[i], n1 = len[i], b2 = base[i + 1], n2 = len[i + 1];
        len[i] = n1 + n2;
        if (i == size - 3) {
            base[i + 1] = base[i + 2];
            len[i + 1] = len[i + 2];
        }
        size--;
        int k = place(a[b2], a, b1, n1, 0, true);
        b1 += k;
        n1 -= k;
        if (n1 == 0) return;
        n2 = place(a[b1 + n1 - 1], a, b2, n2, n2 - 1, false);
        if (n2 == 0) return;
        if (n1 <= n2 ? !low(b1, n1, b2, n2) : !high(b1, n1, b2, n2)) broken(n1 <= n2, all);
    }

    private void broken(boolean low, boolean all) {
        boolean natural = c == NATURAL;
        String file = natural ? "ComparableTimSort" : "TimSort", in = "java.util." + file + ".", at = "(" + file + ".java:";
        int less = natural ? 33 : 0;
        Fail.raise(new IllegalArgumentException("Comparison method violates its general contract!"),
            in + (low ? "mergeLo" : "mergeHi") + at + ((low ? 781 : 903) - less) + ")\n" + in + "mergeAt" + at + ((low ? 518 : 520) - less) + ")\n"
                + in + (all ? "mergeForceCollapse" : "mergeCollapse") + at + (all ? natural ? 426 : 461 : natural ? 413 : 448) + ")");
    }

    // Does `key` belong before `x`?
    private boolean before(Object key, Object x, boolean right) {
        int r = c.compare(key, x);
        return right ? r < 0 : r <= 0;
    }

    // How many of the `n` elements from `from` on come before `key`, and with `right` also the equal ones. Looks
    // near `hint` first and then further and further away.
    private int place(Object key, Object[] s, int from, int n, int hint, boolean right) {
        int last = 0, next = 1;
        if (before(key, s[from + hint], right)) {
            int most = hint + 1;
            while (next < most && before(key, s[from + hint - next], right)) {
                last = next;
                next = next * 2 + 1;
            }
            int t = last;
            last = hint - Math.min(next, most);
            next = hint - t;
        } else {
            int most = n - hint;
            while (next < most && !before(key, s[from + hint + next], right)) {
                last = next;
                next = next * 2 + 1;
            }
            last += hint;
            next = Math.min(next, most) + hint;
        }
        last++;
        while (last < next) {
            int m = last + ((next - last) >>> 1);
            if (before(key, s[from + m], right)) next = m;
            else last = m + 1;
        }
        return next;
    }

    // Both return false if the comparisons contradict each other.
    private boolean low(int b1, int n1, int b2, int n2) {
        Object[] a = this.a, t = Copy.part(a, b1, n1, n1);
        int i = 0, j = b2, d = b1, least = gallop;
        Mem.put(a, d++, a[j++]);
        n2--;
        outer:
        if (n2 > 0 && n1 > 1) {
            while (true) {
                int w1 = 0, w2 = 0;
                do {
                    if (c.compare(a[j], t[i]) < 0) {
                        Mem.put(a, d++, a[j++]);
                        w2++;
                        w1 = 0;
                        if (--n2 == 0) break outer;
                    } else {
                        Mem.put(a, d++, t[i++]);
                        w1++;
                        w2 = 0;
                        if (--n1 == 1) break outer;
                    }
                } while ((w1 | w2) < least);
                do {
                    w1 = place(a[j], t, i, n1, 0, true);
                    if (w1 != 0) {
                        Mem.copy(a, d, t, i, w1);
                        d += w1;
                        i += w1;
                        n1 -= w1;
                        if (n1 <= 1) break outer;
                    }
                    Mem.put(a, d++, a[j++]);
                    if (--n2 == 0) break outer;
                    w2 = place(t[i], a, j, n2, 0, false);
                    if (w2 != 0) {
                        Mem.copy(a, d, a, j, w2);
                        d += w2;
                        j += w2;
                        n2 -= w2;
                        if (n2 == 0) break outer;
                    }
                    Mem.put(a, d++, t[i++]);
                    if (--n1 == 1) break outer;
                    least--;
                } while (w1 >= 7 || w2 >= 7);
                least = Math.max(least, 0) + 2;
            }
        }
        gallop = Math.max(least, 1);
        if (n1 == 1) {
            Mem.copy(a, d, a, j, n2);
            Mem.put(a, d + n2, t[i]);
        } else if (n1 == 0) {
            return false;
        } else {
            Mem.copy(a, d, t, i, n1);
        }
        return true;
    }

    private boolean high(int b1, int n1, int b2, int n2) {
        Object[] a = this.a, t = Copy.part(a, b2, n2, n2);
        int i = b1 + n1 - 1, j = n2 - 1, d = b2 + n2 - 1, least = gallop;
        Mem.put(a, d--, a[i--]);
        n1--;
        outer:
        if (n1 > 0 && n2 > 1) {
            while (true) {
                int w1 = 0, w2 = 0;
                do {
                    if (c.compare(t[j], a[i]) < 0) {
                        Mem.put(a, d--, a[i--]);
                        w1++;
                        w2 = 0;
                        if (--n1 == 0) break outer;
                    } else {
                        Mem.put(a, d--, t[j--]);
                        w2++;
                        w1 = 0;
                        if (--n2 == 1) break outer;
                    }
                } while ((w1 | w2) < least);
                do {
                    w1 = n1 - place(t[j], a, b1, n1, n1 - 1, true);
                    if (w1 != 0) {
                        d -= w1;
                        i -= w1;
                        n1 -= w1;
                        Mem.copy(a, d + 1, a, i + 1, w1);
                        if (n1 == 0) break outer;
                    }
                    Mem.put(a, d--, t[j--]);
                    if (--n2 == 1) break outer;
                    w2 = n2 - place(a[i], t, 0, n2, n2 - 1, false);
                    if (w2 != 0) {
                        d -= w2;
                        j -= w2;
                        n2 -= w2;
                        Mem.copy(a, d + 1, t, j + 1, w2);
                        if (n2 <= 1) break outer;
                    }
                    Mem.put(a, d--, a[i--]);
                    if (--n1 == 0) break outer;
                    least--;
                } while (w1 >= 7 || w2 >= 7);
                least = Math.max(least, 0) + 2;
            }
        }
        gallop = Math.max(least, 1);
        if (n2 == 1) {
            d -= n1;
            i -= n1;
            Mem.copy(a, d + 1, a, i + 1, n1);
            Mem.put(a, d, t[j]);
        } else if (n2 == 0) {
            return false;
        } else {
            Mem.copy(a, d - (n2 - 1), t, 0, n2);
        }
        return true;
    }
}
