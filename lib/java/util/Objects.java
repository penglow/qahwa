package java.util;

public final class Objects {
    private Objects() { }
    public static int checkFromIndexSize(int from, int count, int n) {
        if ((from | count | n) < 0 || count > n - from)
            Fail.range(Fail.size(from, count, n), "FromIndexSize", 118, 397); //@417
        return from;
    }
    public static long checkFromIndexSize(long from, long count, long n) {
        if ((from | count | n) < 0 || count > n - from)
            Fail.range(Fail.size(from, count, n), "FromIndexSize", 136, 543); //@493
        return from;
    }
    public static int checkFromToIndex(int from, int to, int n) {
        if (from < 0 || from > to || to > n)
            Fail.range(Fail.ends(from, to, n), "FromToIndex", 112, 349); //@391
        return from;
    }
    public static long checkFromToIndex(long from, long to, long n) {
        if (from < 0 || from > to || to > n)
            Fail.range(Fail.ends(from, to, n), "FromToIndex", 130, 495); //@467
        return from;
    }
    public static int checkIndex(int i, int n) {
        if (i < 0 || i >= n)
            Fail.range("Index " + i + " out of bounds for length " + n, "Index", 106, 302); //@365
        return i;
    }
    public static long checkIndex(long i, long n) {
        if (i < 0 || i >= n)
            Fail.range("Index " + i + " out of bounds for length " + n, "Index", 124, 448); //@441
        return i;
    }
    public static <T> int compare(T a, T b, Comparator<? super T> c) {
        return a == b ? 0 : c.compare(a, b); //@199
    }
    public static boolean deepEquals(Object a, Object b) {
        if (a == b) return true;
        if (a == null || b == null) return false;
        return Arrays.deepEquals0(a, b); //@86
    }
    public static boolean equals(Object a, Object b) {
        return a == b || a != null && a.equals(b); //@62
    }
    public static int hash(Object... a) {
        return Arrays.hashCode(a); //@126
    }
    public static int hashCode(Object o) {
        return o != null ? o.hashCode() : 0; //@97
    }
    public static boolean isNull(Object o) {
        return o == null;
    }
    public static boolean nonNull(Object o) {
        return o != null;
    }
    public static <T> T requireNonNull(T o) {
        if (o == null) Fail.nothing(null); //@220
        return o;
    }
    public static <T> T requireNonNull(T o, String m) {
        if (o == null) throw new NullPointerException(m); //@246
        return o;
    }
    public static <T> T requireNonNull(T o, Supplier<String> m) {
        if (o == null) throw new NullPointerException(m == null ? null : m.get()); //@340
        return o;
    }
    public static <T> T requireNonNullElse(T o, T defaultObj) {
        return o != null ? o : requireNonNull(defaultObj, "defaultObj"); //@295
    }
    public static <T> T requireNonNullElseGet(T o, Supplier<? extends T> s) {
        return o != null ? o : requireNonNull(requireNonNull(s, "supplier").get(), "supplier.get()"); //@314
    }
    public static String toIdentityString(Object o) {
        requireNonNull(o); //@176
        return o.getClass().getName() + "@" + Integer.toHexString(System.identityHashCode(o));
    }
    public static String toString(Object o) {
        return String.valueOf(o); //@139
    }
    public static String toString(Object o, String other) {
        return o != null ? o.toString() : other; //@153
    }
}
