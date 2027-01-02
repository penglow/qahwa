package java.util;

class TimSort {
    static void sort(Object[] a, int lo, int hi, Comparator<Object> c) {
        int n = hi - lo;
        if (n < 2) return;
        if (n < 32) {
            int run = countRunAndMakeAscending(a, lo, hi, c); //@220
            binarySort(a, lo, hi, lo + run, c); //@221
            return;
        }
        Merge m = new Merge(a, c);
        int least = Merge.least(n);
        do {
            int run = countRunAndMakeAscending(a, lo, hi, c); //@234
            if (run < least) {
                int force = Math.min(n, least);
                binarySort(a, lo, lo + force, lo + run, c); //@239
                run = force;
            }
            m.push(lo, run);
            m.collapse(false); //@245
            lo += run;
            n -= run;
        } while (n != 0);
        m.collapse(true); //@254
    }
    private static void binarySort(Object[] a, int lo, int hi, int start, Comparator<Object> c) {
        for (; start < hi; start++) {
            Object pivot = a[start];
            int left = lo, right = start;
            while (left < right) {
                int mid = (left + right) >>> 1;
                if (c.compare(pivot, a[mid]) < 0) right = mid; //@296
                else left = mid + 1;
            }
            Mem.copy(a, left + 1, a, left, start - left);
            Mem.put(a, left, pivot);
        }
    }
    private static int countRunAndMakeAscending(Object[] a, int lo, int hi, Comparator<Object> c) {
        int runHi = lo + 1;
        if (runHi == hi) return 1;
        if (c.compare(a[runHi++], a[lo]) < 0) { //@355
            while (runHi < hi && c.compare(a[runHi], a[runHi - 1]) < 0) runHi++; //@356
            for (int i = lo, j = runHi - 1; i < j; i++, j--) {
                Object t = a[i];
                Mem.put(a, i, a[j]);
                Mem.put(a, j, t);
            }
        } else {
            while (runHi < hi && c.compare(a[runHi], a[runHi - 1]) >= 0) runHi++; //@360
        }
        return runHi - lo;
    }
}
