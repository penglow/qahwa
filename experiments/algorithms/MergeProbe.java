import java.util.*;

/** Comparator call log of Arrays.sort and List.sort against a model written from Tim Peters' listsort description. */
public class MergeProbe {
    static final class Sorter {
        final Object[] a; final Comparator<Object> c; int minGallop = 7;
        final int[] base = new int[90], len = new int[90]; int size;
        Sorter(Object[] a, Comparator<Object> c) { this.a = a; this.c = c; }
        static IllegalArgumentException broken() { return new IllegalArgumentException("Comparison method violates its general contract!"); }

        void sort() {
            int n = a.length; if (n < 2) return;
            int minRun = n, odd = 0;
            while (minRun >= 32) { odd |= minRun & 1; minRun >>= 1; }
            minRun += odd;
            for (int lo = 0; lo < n; ) {
                int run = run(lo);
                if (run < minRun) { int force = Math.min(n - lo, minRun); insert(lo, lo + force, lo + run); run = force; }
                base[size] = lo; len[size++] = run; lo += run;
                if (n < 32) break;
                collapse();
            }
            while (size > 1) { int i = size - 2; if (i > 0 && len[i - 1] < len[i + 1]) i--; mergeAt(i); }
        }
        int run(int lo) {
            int i = lo + 1; if (i == a.length) return 1;
            if (c.compare(a[i++], a[lo]) < 0) {
                while (i < a.length && c.compare(a[i], a[i - 1]) < 0) i++;
                Collections.reverse(Arrays.asList(a).subList(lo, i));
            } else while (i < a.length && c.compare(a[i], a[i - 1]) >= 0) i++;
            return i - lo;
        }
        void insert(int lo, int hi, int start) {
            for (int i = start; i < hi; i++) {
                Object x = a[i]; int l = lo, r = i;
                while (l < r) { int m = (l + r) >>> 1; if (c.compare(x, a[m]) < 0) r = m; else l = m + 1; }
                System.arraycopy(a, l, a, l + 1, i - l); a[l] = x;
            }
        }
        void collapse() {
            while (size > 1) {
                int i = size - 2;
                if ((i > 0 && len[i - 1] <= len[i] + len[i + 1]) || (i > 1 && len[i - 2] <= len[i - 1] + len[i])) { if (len[i - 1] < len[i + 1]) i--; }
                else if (len[i] > len[i + 1]) break;
                mergeAt(i);
            }
        }
        /** Number of elements before the insertion point; right = after equal elements. */
        int gallop(Object key, Object[] s, int from, int n, int hint, boolean right) {
            int last = 0, ofs = 1;
            if (before(key, s[from + hint], right)) {
                int max = hint + 1;
                while (ofs < max && before(key, s[from + hint - ofs], right)) { last = ofs; ofs = ofs * 2 + 1; }
                ofs = Math.min(ofs, max);
                int t = last; last = hint - ofs; ofs = hint - t;
            } else {
                int max = n - hint;
                while (ofs < max && !before(key, s[from + hint + ofs], right)) { last = ofs; ofs = ofs * 2 + 1; }
                ofs = Math.min(ofs, max);
                last += hint; ofs += hint;
            }
            for (last++; last < ofs; ) { int m = last + ((ofs - last) >>> 1); if (before(key, s[from + m], right)) ofs = m; else last = m + 1; }
            return ofs;
        }
        /** Does key belong before x? */
        boolean before(Object key, Object x, boolean right) { return right ? c.compare(key, x) < 0 : c.compare(key, x) <= 0; }

        void mergeAt(int i) {
            int b1 = base[i], n1 = len[i], b2 = base[i + 1], n2 = len[i + 1];
            len[i] = n1 + n2;
            if (i == size - 3) { base[i + 1] = base[i + 2]; len[i + 1] = len[i + 2]; }
            size--;
            int k = gallop(a[b2], a, b1, n1, 0, true); b1 += k; n1 -= k;
            if (n1 == 0) return;
            n2 = gallop(a[b1 + n1 - 1], a, b2, n2, n2 - 1, false);
            if (n2 == 0) return;
            if (n1 <= n2) mergeLo(b1, n1, b2, n2); else mergeHi(b1, n1, b2, n2);
        }
        void mergeLo(int b1, int n1, int b2, int n2) {
            Object[] t = Arrays.copyOfRange(a, b1, b1 + n1);
            int i = 0, j = b2, d = b1, mg = minGallop;
            a[d++] = a[j++]; n2--;
            outer: if (n2 > 0 && n1 > 1) while (true) {
                int w1 = 0, w2 = 0;
                do {
                    if (c.compare(a[j], t[i]) < 0) { a[d++] = a[j++]; w2++; w1 = 0; if (--n2 == 0) break outer; }
                    else { a[d++] = t[i++]; w1++; w2 = 0; if (--n1 == 1) break outer; }
                } while ((w1 | w2) < mg);
                do {
                    w1 = gallop(a[j], t, i, n1, 0, true);
                    if (w1 != 0) { System.arraycopy(t, i, a, d, w1); d += w1; i += w1; n1 -= w1; if (n1 <= 1) break outer; }
                    a[d++] = a[j++]; if (--n2 == 0) break outer;
                    w2 = gallop(t[i], a, j, n2, 0, false);
                    if (w2 != 0) { System.arraycopy(a, j, a, d, w2); d += w2; j += w2; n2 -= w2; if (n2 == 0) break outer; }
                    a[d++] = t[i++]; if (--n1 == 1) break outer;
                    mg--;
                } while (w1 >= 7 || w2 >= 7);
                mg = Math.max(mg, 0) + 2;
            }
            minGallop = Math.max(mg, 1);
            if (n1 == 1 && n2 > 0) { System.arraycopy(a, j, a, d, n2); a[d + n2] = t[i]; }
            else if (n1 == 0) throw broken();
            else System.arraycopy(t, i, a, d, n1);
        }
        void mergeHi(int b1, int n1, int b2, int n2) {
            Object[] t = Arrays.copyOfRange(a, b2, b2 + n2);
            int i = b1 + n1 - 1, j = n2 - 1, d = b2 + n2 - 1, mg = minGallop;
            a[d--] = a[i--]; n1--;
            outer: if (n1 > 0 && n2 > 1) while (true) {
                int w1 = 0, w2 = 0;
                do {
                    if (c.compare(t[j], a[i]) < 0) { a[d--] = a[i--]; w1++; w2 = 0; if (--n1 == 0) break outer; }
                    else { a[d--] = t[j--]; w2++; w1 = 0; if (--n2 == 1) break outer; }
                } while ((w1 | w2) < mg);
                do {
                    w1 = n1 - gallop(t[j], a, b1, n1, n1 - 1, true);
                    if (w1 != 0) { d -= w1; i -= w1; n1 -= w1; System.arraycopy(a, i + 1, a, d + 1, w1); if (n1 == 0) break outer; }
                    a[d--] = t[j--]; if (--n2 == 1) break outer;
                    w2 = n2 - gallop(a[i], t, 0, n2, n2 - 1, false);
                    if (w2 != 0) { d -= w2; j -= w2; n2 -= w2; System.arraycopy(t, j + 1, a, d + 1, w2); if (n2 <= 1) break outer; }
                    a[d--] = a[i--]; if (--n1 == 0) break outer;
                    mg--;
                } while (w1 >= 7 || w2 >= 7);
                mg = Math.max(mg, 0) + 2;
            }
            minGallop = Math.max(mg, 1);
            if (n2 == 1 && n1 > 0) { d -= n1; i -= n1; System.arraycopy(a, i + 1, a, d + 1, n1); a[d] = t[j]; }
            else if (n2 == 0) throw broken();
            else System.arraycopy(t, 0, a, d - (n2 - 1), n2);
        }
    }

    static List<Long> log;
    static String run(Object[] x, int mode, long seed, java.util.function.BiConsumer<Object[], Comparator<Object>> sort) {
        Random r = new Random(seed); log = new ArrayList<>();
        Comparator<Object> c = (p, q) -> {
            long u = (Long) p, v = (Long) q; log.add(u * 1_000_000 + v);
            if (mode == 1 && r.nextInt(50) == 0) return r.nextInt(3) - 1;   // mostly consistent, sometimes lies
            if (mode == 2) return r.nextInt(3) - 1;
            return Long.compare(u >> 20, v >> 20);
        };
        try { sort.accept(x, c); return "ok"; } catch (IllegalArgumentException e) { return e.getMessage(); }
    }

    public static void main(String[] args) {
        Random r = new Random(7);
        int cases = 0, bad = 0, threw = 0, galloped = 0; String first = "none";
        for (int t = 0; t < 6000; t++) {
            int n = 32 + r.nextInt(t % 10 == 0 ? 20000 : t % 3 == 0 ? 100 : 1500), mode = t % 4 == 3 ? 2 : t % 4 == 2 ? 1 : 0;
            Long[] x = new Long[n];
            int keys = 2 + r.nextInt(t % 2 == 0 ? 10 : 100000), block = 1 + r.nextInt(300);
            for (int i = 0; i < n; i++) {
                long key = t % 5 < 2 ? r.nextInt(keys) : t % 5 == 2 ? i % block : t % 5 == 3 ? (i / block % 2 == 0 ? i : n - i) : (r.nextInt(100) == 0 ? r.nextInt(n) : i);
                x[i] = (key << 20) | i;
            }
            Long[] y = x.clone(); long seed = r.nextLong();
            String real = run(x, mode, seed, t % 2 == 0 ? (a, c) -> Arrays.sort(a, c) : (a, c) -> {
                var list = new ArrayList<>(Arrays.asList(a)); try { list.sort(c); } finally { list.toArray(a); } });
            var realLog = log;
            String mine = run(y, mode, seed, (a, c) -> new Sorter(a, c).sort()); cases++;
            if (!real.equals("ok")) threw++;
            if (!real.equals(mine) || !realLog.equals(log) || !Arrays.equals(x, y)) {
                if (bad++ == 0) { int k = 0; while (k < log.size() && k < realLog.size() && log.get(k).equals(realLog.get(k))) k++;
                    first = "trial " + t + " n=" + n + " mode=" + mode + " call " + k + " of " + realLog.size() + "/" + log.size() + " " + real + "/" + mine + " arraysEqual=" + Arrays.equals(x, y); }
            }
        }
        System.out.println("merge sort model: cases=" + cases + " (threw=" + threw + ") mismatches=" + bad + " first=" + first);
    }
}
