package jdk.internal.util;

// Here only because a stack trace can show it.
class ArraysSupport {
    static <T> T[] toArrayReversed(Collection<?> c, T[] a) {
        T[] r = c.toArray(Arrays.copyOfRange(a, 0, 0)); //@960
        int n = r.length;
        if (a.length < n) a = r;
        else if (a.length > n) a[n] = null;
        for (int i = 0, j = n - 1; i <= j; i++, j--) {
            T t = r[i];
            a[i] = r[j];
            a[j] = t;
        }
        return a;
    }
    static int hashCode(Object[] a) {
        int h = 1;
        for (int i = 0; i < a.length; i++) h = 31 * h + Objects.hashCode(a[i]); //@324
        return h;
    }
}
