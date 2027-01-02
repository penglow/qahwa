package java.util;

class ComparableTimSort {
    static void sort(Object[] a, int lo, int hi) {
        int n = hi - lo;
        if (n < 2) return;
        if (n < 32) {
            int run = countRunAndMakeAscending(a, lo, hi); //@188
            binarySort(a, lo, hi, lo + run); //@189
            return;
        }
        Merge m = new Merge(a, Merge.NATURAL);
        int least = Merge.least(n);
        do {
            int run = countRunAndMakeAscending(a, lo, hi); //@202
            if (run < least) {
                int force = Math.min(n, least);
                binarySort(a, lo, lo + force, lo + run); //@207
                run = force;
            }
            m.push(lo, run);
            m.collapse(false); //@213
            lo += run;
            n -= run;
        } while (n != 0);
        m.collapse(true); //@222
    }
    private static void binarySort(Object[] a, int lo, int hi, int start) {
        for (; start < hi; start++) {
            Object pivot = a[start];
            int left = lo, right = start;
            while (left < right) {
                int mid = (left + right) >>> 1;
                if (((Comparable<Object>) pivot).compareTo(a[mid]) < 0) right = mid; //@262
                else left = mid + 1;
            }
            Mem.copy(a, left + 1, a, left, start - left);
            Mem.put(a, left, pivot);
        }
    }
    private static int countRunAndMakeAscending(Object[] a, int lo, int hi) {
        int runHi = lo + 1;
        if (runHi == hi) return 1;
        if (((Comparable<Object>) a[runHi++]).compareTo(a[lo]) < 0) { //@320
            while (runHi < hi && ((Comparable<Object>) a[runHi]).compareTo(a[runHi - 1]) < 0) runHi++; //@321
            for (int i = lo, j = runHi - 1; i < j; i++, j--) {
                Object t = a[i];
                Mem.put(a, i, a[j]);
                Mem.put(a, j, t);
            }
        } else {
            while (runHi < hi && ((Comparable<Object>) a[runHi]).compareTo(a[runHi - 1]) >= 0) runHi++; //@325
        }
        return runHi - lo;
    }
}
