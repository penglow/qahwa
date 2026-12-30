package java.util;

public final class Arrays {
    private Arrays() { }

    static void rangeCheck(int length, int from, int to) {
        if (from > to) Fail.argument("fromIndex(" + from + ") > toIndex(" + to + ")"); //@718
        if (from < 0) outside(from); //@722
        if (to > length) outside(to); //@725
    }
    private static void outside(int i) {
        Fail.raise(new ArrayIndexOutOfBoundsException("Array index out of range: " + i), "");
    }
    private static void wrong(int from, int to) {
        Fail.argument(from + " > " + to);
    }

    // ---- int ----

    public static int[] copyOf(int[] original, int newLength) {
        int n = Math.min(original.length, newLength); //@3588
        int[] copy = new int[newLength]; //@3591
        Mem.copy(copy, 0, original, 0, n);
        return copy;
    }
    public static int[] copyOfRange(int[] original, int from, int to) {
        int n = original.length; //@3922
        if (from > to) wrong(from, to); //@3927
        int[] copy = new int[to - from];
        System.arraycopy(original, from, copy, 0, Math.min(n - from, to - from)); //@3930
        return copy;
    }
    public static boolean equals(int[] a, int[] b) {
        if (a == b) return true;
        if (a == null || b == null || a.length != b.length) return false;
        for (int i = 0; i < a.length; i++)
            if (a[i] != b[i]) return false;
        return true;
    }
    public static void fill(int[] a, int v) {
        for (int i = 0, n = a.length; i < n; i++) a[i] = v; //@3178
    }
    public static void fill(int[] a, int from, int to, int v) {
        rangeCheck(a.length, from, to); //@3200
        for (int i = from; i < to; i++) a[i] = v;
    }
    public static int hashCode(int[] a) {
        if (a == null) return 0;
        int h = 1;
        for (int i = 0; i < a.length; i++) h = 31 * h + a[i];
        return h;
    }
    public static String toString(int[] a) {
        if (a == null) return "null";
        StringBuilder s = new StringBuilder("[");
        for (int i = 0; i < a.length; i++) {
            if (i > 0) s.append(", ");
            s.append(a[i]);
        }
        return s.append(']').toString();
    }
    public static int binarySearch(int[] a, int key) {
        return find(a, 0, a.length, key); //@1656
    }
    public static int binarySearch(int[] a, int from, int to, int key) {
        rangeCheck(a.length, from, to); //@1693
        return find(a, from, to, key);
    }
    private static int find(int[] a, int from, int to, int key) {
        to--;
        while (from <= to) {
            int m = (from + to) >>> 1;
            if (a[m] < key) from = m + 1;
            else if (a[m] > key) to = m - 1;
            else return m;
        }
        return ~from;
    }
    public static void sort(int[] a) {
        Order.sort(a, 0, a.length); //@99
    }
    public static void sort(int[] a, int from, int to) {
        rangeCheck(a.length, from, to); //@122
        Order.sort(a, from, to);
    }

    // ---- long ----

    public static long[] copyOf(long[] original, int newLength) {
        int n = Math.min(original.length, newLength); //@3616
        long[] copy = new long[newLength]; //@3619
        Mem.copy(copy, 0, original, 0, n);
        return copy;
    }
    public static long[] copyOfRange(long[] original, int from, int to) {
        int n = original.length; //@3962
        if (from > to) wrong(from, to); //@3967
        long[] copy = new long[to - from];
        System.arraycopy(original, from, copy, 0, Math.min(n - from, to - from)); //@3970
        return copy;
    }
    public static boolean equals(long[] a, long[] b) {
        if (a == b) return true;
        if (a == null || b == null || a.length != b.length) return false;
        for (int i = 0; i < a.length; i++)
            if (a[i] != b[i]) return false;
        return true;
    }
    public static void fill(long[] a, long v) {
        for (int i = 0, n = a.length; i < n; i++) a[i] = v; //@3143
    }
    public static void fill(long[] a, int from, int to, long v) {
        rangeCheck(a.length, from, to); //@3165
        for (int i = from; i < to; i++) a[i] = v;
    }
    public static int hashCode(long[] a) {
        if (a == null) return 0;
        int h = 1;
        for (int i = 0; i < a.length; i++) h = 31 * h + Long.hashCode(a[i]);
        return h;
    }
    public static String toString(long[] a) {
        if (a == null) return "null";
        StringBuilder s = new StringBuilder("[");
        for (int i = 0; i < a.length; i++) {
            if (i > 0) s.append(", ");
            s.append(a[i]);
        }
        return s.append(']').toString();
    }
    public static int binarySearch(long[] a, long key) {
        return find(a, 0, a.length, key); //@1575
    }
    public static int binarySearch(long[] a, int from, int to, long key) {
        rangeCheck(a.length, from, to); //@1612
        return find(a, from, to, key);
    }
    private static int find(long[] a, int from, int to, long key) {
        to--;
        while (from <= to) {
            int m = (from + to) >>> 1;
            if (a[m] < key) from = m + 1;
            else if (a[m] > key) to = m - 1;
            else return m;
        }
        return ~from;
    }
    public static void sort(long[] a) {
        Order.sort(a, 0, a.length); //@137
    }
    public static void sort(long[] a, int from, int to) {
        rangeCheck(a.length, from, to); //@160
        Order.sort(a, from, to);
    }

    // ---- double ----

    public static double[] copyOf(double[] original, int newLength) {
        int n = Math.min(original.length, newLength); //@3697
        double[] copy = new double[newLength]; //@3700
        Mem.copy(copy, 0, original, 0, n);
        return copy;
    }
    public static double[] copyOfRange(double[] original, int from, int to) {
        int n = original.length; //@4082
        if (from > to) wrong(from, to); //@4087
        double[] copy = new double[to - from];
        System.arraycopy(original, from, copy, 0, Math.min(n - from, to - from)); //@4090
        return copy;
    }
    public static boolean equals(double[] a, double[] b) {
        if (a == b) return true;
        if (a == null || b == null || a.length != b.length) return false;
        for (int i = 0; i < a.length; i++)
            if (Double.compare(a[i], b[i]) != 0) return false;
        return true;
    }
    public static void fill(double[] a, double v) {
        for (int i = 0, n = a.length; i < n; i++) a[i] = v; //@3354
    }
    public static void fill(double[] a, int from, int to, double v) {
        rangeCheck(a.length, from, to); //@3376
        for (int i = from; i < to; i++) a[i] = v;
    }
    public static int hashCode(double[] a) {
        if (a == null) return 0;
        int h = 1;
        for (int i = 0; i < a.length; i++) h = 31 * h + Double.hashCode(a[i]);
        return h;
    }
    public static String toString(double[] a) {
        if (a == null) return "null";
        StringBuilder s = new StringBuilder("[");
        for (int i = 0; i < a.length; i++) {
            if (i > 0) s.append(", ");
            s.append(a[i]);
        }
        return s.append(']').toString();
    }
    public static int binarySearch(double[] a, double key) {
        return find(a, 0, a.length, key); //@1981
    }
    public static int binarySearch(double[] a, int from, int to, double key) {
        rangeCheck(a.length, from, to); //@2019
        return find(a, from, to, key);
    }
    private static int find(double[] a, int from, int to, double key) {
        to--;
        while (from <= to) {
            int m = (from + to) >>> 1;
            int c = Double.compare(a[m], key);
            if (c < 0) from = m + 1;
            else if (c > 0) to = m - 1;
            else return m;
        }
        return ~from;
    }
    public static void sort(double[] a) {
        Order.sort(a, 0, a.length); //@351
    }
    public static void sort(double[] a, int from, int to) {
        rangeCheck(a.length, from, to); //@382
        Order.sort(a, from, to);
    }

    // ---- char ----

    public static char[] copyOf(char[] original, int newLength) {
        int n = Math.min(original.length, newLength); //@3643
        char[] copy = new char[newLength]; //@3646
        Mem.copy(copy, 0, original, 0, n);
        return copy;
    }
    public static char[] copyOfRange(char[] original, int from, int to) {
        int n = original.length; //@4002
        if (from > to) wrong(from, to); //@4007
        char[] copy = new char[to - from];
        System.arraycopy(original, from, copy, 0, Math.min(n - from, to - from)); //@4010
        return copy;
    }
    public static boolean equals(char[] a, char[] b) {
        if (a == b) return true;
        if (a == null || b == null || a.length != b.length) return false;
        for (int i = 0; i < a.length; i++)
            if (a[i] != b[i]) return false;
        return true;
    }
    public static void fill(char[] a, char v) {
        for (int i = 0, n = a.length; i < n; i++) a[i] = v; //@3248
    }
    public static void fill(char[] a, int from, int to, char v) {
        rangeCheck(a.length, from, to); //@3270
        for (int i = from; i < to; i++) a[i] = v;
    }
    public static int hashCode(char[] a) {
        if (a == null) return 0;
        int h = 1;
        for (int i = 0; i < a.length; i++) h = 31 * h + a[i];
        return h;
    }
    public static String toString(char[] a) {
        if (a == null) return "null";
        StringBuilder s = new StringBuilder("[");
        for (int i = 0; i < a.length; i++) {
            if (i > 0) s.append(", ");
            s.append(a[i]);
        }
        return s.append(']').toString();
    }
    public static int binarySearch(char[] a, char key) {
        return find(a, 0, a.length, key); //@1818
    }
    public static int binarySearch(char[] a, int from, int to, char key) {
        rangeCheck(a.length, from, to); //@1855
        return find(a, from, to, key);
    }
    private static int find(char[] a, int from, int to, char key) {
        to--;
        while (from <= to) {
            int m = (from + to) >>> 1;
            if (a[m] < key) from = m + 1;
            else if (a[m] > key) to = m - 1;
            else return m;
        }
        return ~from;
    }
    public static void sort(char[] a) {
        Order.sort(a, 0, a.length); //@213
    }
    public static void sort(char[] a, int from, int to) {
        rangeCheck(a.length, from, to); //@236
        Order.sort(a, from, to);
    }

    // ---- byte ----

    public static byte[] copyOf(byte[] original, int newLength) {
        int n = Math.min(original.length, newLength); //@3534
        byte[] copy = new byte[newLength]; //@3537
        Mem.copy(copy, 0, original, 0, n);
        return copy;
    }
    public static byte[] copyOfRange(byte[] original, int from, int to) {
        int n = original.length; //@3842
        if (from > to) wrong(from, to); //@3847
        byte[] copy = new byte[to - from];
        System.arraycopy(original, from, copy, 0, Math.min(n - from, to - from)); //@3850
        return copy;
    }
    public static boolean equals(byte[] a, byte[] b) {
        if (a == b) return true;
        if (a == null || b == null || a.length != b.length) return false;
        for (int i = 0; i < a.length; i++)
            if (a[i] != b[i]) return false;
        return true;
    }
    public static void fill(byte[] a, byte v) {
        for (int i = 0, n = a.length; i < n; i++) a[i] = v; //@3283
    }
    public static void fill(byte[] a, int from, int to, byte v) {
        rangeCheck(a.length, from, to); //@3305
        for (int i = from; i < to; i++) a[i] = v;
    }
    public static int hashCode(byte[] a) {
        if (a == null) return 0;
        int h = 1;
        for (int i = 0; i < a.length; i++) h = 31 * h + a[i];
        return h;
    }
    public static String toString(byte[] a) {
        if (a == null) return "null";
        StringBuilder s = new StringBuilder("[");
        for (int i = 0; i < a.length; i++) {
            if (i > 0) s.append(", ");
            s.append(a[i]);
        }
        return s.append(']').toString();
    }
    public static int binarySearch(byte[] a, byte key) {
        return find(a, 0, a.length, key); //@1899
    }
    public static int binarySearch(byte[] a, int from, int to, byte key) {
        rangeCheck(a.length, from, to); //@1936
        return find(a, from, to, key);
    }
    private static int find(byte[] a, int from, int to, byte key) {
        to--;
        while (from <= to) {
            int m = (from + to) >>> 1;
            if (a[m] < key) from = m + 1;
            else if (a[m] > key) to = m - 1;
            else return m;
        }
        return ~from;
    }
    public static void sort(byte[] a) {
        Order.sort(a, 0, a.length); //@251
    }
    public static void sort(byte[] a, int from, int to) {
        rangeCheck(a.length, from, to); //@274
        Order.sort(a, from, to);
    }

    // ---- short ----

    public static short[] copyOf(short[] original, int newLength) {
        int n = Math.min(original.length, newLength); //@3561
        short[] copy = new short[newLength]; //@3564
        Mem.copy(copy, 0, original, 0, n);
        return copy;
    }
    public static short[] copyOfRange(short[] original, int from, int to) {
        int n = original.length; //@3882
        if (from > to) wrong(from, to); //@3887
        short[] copy = new short[to - from];
        System.arraycopy(original, from, copy, 0, Math.min(n - from, to - from)); //@3890
        return copy;
    }
    public static boolean equals(short[] a, short[] b) {
        if (a == b) return true;
        if (a == null || b == null || a.length != b.length) return false;
        for (int i = 0; i < a.length; i++)
            if (a[i] != b[i]) return false;
        return true;
    }
    public static void fill(short[] a, short v) {
        for (int i = 0, n = a.length; i < n; i++) a[i] = v; //@3213
    }
    public static void fill(short[] a, int from, int to, short v) {
        rangeCheck(a.length, from, to); //@3235
        for (int i = from; i < to; i++) a[i] = v;
    }
    public static int hashCode(short[] a) {
        if (a == null) return 0;
        int h = 1;
        for (int i = 0; i < a.length; i++) h = 31 * h + a[i];
        return h;
    }
    public static String toString(short[] a) {
        if (a == null) return "null";
        StringBuilder s = new StringBuilder("[");
        for (int i = 0; i < a.length; i++) {
            if (i > 0) s.append(", ");
            s.append(a[i]);
        }
        return s.append(']').toString();
    }
    public static int binarySearch(short[] a, short key) {
        return find(a, 0, a.length, key); //@1737
    }
    public static int binarySearch(short[] a, int from, int to, short key) {
        rangeCheck(a.length, from, to); //@1774
        return find(a, from, to, key);
    }
    private static int find(short[] a, int from, int to, short key) {
        to--;
        while (from <= to) {
            int m = (from + to) >>> 1;
            if (a[m] < key) from = m + 1;
            else if (a[m] > key) to = m - 1;
            else return m;
        }
        return ~from;
    }
    public static void sort(short[] a) {
        Order.sort(a, 0, a.length); //@175
    }
    public static void sort(short[] a, int from, int to) {
        rangeCheck(a.length, from, to); //@198
        Order.sort(a, from, to);
    }

    // ---- float ----

    public static float[] copyOf(float[] original, int newLength) {
        int n = Math.min(original.length, newLength); //@3670
        float[] copy = new float[newLength]; //@3673
        Mem.copy(copy, 0, original, 0, n);
        return copy;
    }
    public static float[] copyOfRange(float[] original, int from, int to) {
        int n = original.length; //@4042
        if (from > to) wrong(from, to); //@4047
        float[] copy = new float[to - from];
        System.arraycopy(original, from, copy, 0, Math.min(n - from, to - from)); //@4050
        return copy;
    }
    public static boolean equals(float[] a, float[] b) {
        if (a == b) return true;
        if (a == null || b == null || a.length != b.length) return false;
        for (int i = 0; i < a.length; i++)
            if (Float.compare(a[i], b[i]) != 0) return false;
        return true;
    }
    public static void fill(float[] a, float v) {
        for (int i = 0, n = a.length; i < n; i++) a[i] = v; //@3389
    }
    public static void fill(float[] a, int from, int to, float v) {
        rangeCheck(a.length, from, to); //@3411
        for (int i = from; i < to; i++) a[i] = v;
    }
    public static int hashCode(float[] a) {
        if (a == null) return 0;
        int h = 1;
        for (int i = 0; i < a.length; i++) h = 31 * h + Float.hashCode(a[i]);
        return h;
    }
    public static String toString(float[] a) {
        if (a == null) return "null";
        StringBuilder s = new StringBuilder("[");
        for (int i = 0; i < a.length; i++) {
            if (i > 0) s.append(", ");
            s.append(a[i]);
        }
        return s.append(']').toString();
    }
    public static int binarySearch(float[] a, float key) {
        return find(a, 0, a.length, key); //@2072
    }
    public static int binarySearch(float[] a, int from, int to, float key) {
        rangeCheck(a.length, from, to); //@2110
        return find(a, from, to, key);
    }
    private static int find(float[] a, int from, int to, float key) {
        to--;
        while (from <= to) {
            int m = (from + to) >>> 1;
            int c = Float.compare(a[m], key);
            if (c < 0) from = m + 1;
            else if (c > 0) to = m - 1;
            else return m;
        }
        return ~from;
    }
    public static void sort(float[] a) {
        Order.sort(a, 0, a.length); //@297
    }
    public static void sort(float[] a, int from, int to) {
        rangeCheck(a.length, from, to); //@328
        Order.sort(a, from, to);
    }

    // ---- boolean ----

    public static boolean[] copyOf(boolean[] original, int newLength) {
        int n = Math.min(original.length, newLength); //@3724
        boolean[] copy = new boolean[newLength]; //@3727
        Mem.copy(copy, 0, original, 0, n);
        return copy;
    }
    public static boolean[] copyOfRange(boolean[] original, int from, int to) {
        int n = original.length; //@4122
        if (from > to) wrong(from, to); //@4127
        boolean[] copy = new boolean[to - from];
        System.arraycopy(original, from, copy, 0, Math.min(n - from, to - from)); //@4130
        return copy;
    }
    public static boolean equals(boolean[] a, boolean[] b) {
        if (a == b) return true;
        if (a == null || b == null || a.length != b.length) return false;
        for (int i = 0; i < a.length; i++)
            if (a[i] != b[i]) return false;
        return true;
    }
    public static void fill(boolean[] a, boolean v) {
        for (int i = 0, n = a.length; i < n; i++) a[i] = v; //@3318
    }
    public static void fill(boolean[] a, int from, int to, boolean v) {
        rangeCheck(a.length, from, to); //@3341
        for (int i = from; i < to; i++) a[i] = v;
    }
    public static int hashCode(boolean[] a) {
        if (a == null) return 0;
        int h = 1;
        for (int i = 0; i < a.length; i++) h = 31 * h + Boolean.hashCode(a[i]);
        return h;
    }
    public static String toString(boolean[] a) {
        if (a == null) return "null";
        StringBuilder s = new StringBuilder("[");
        for (int i = 0; i < a.length; i++) {
            if (i > 0) s.append(", ");
            s.append(a[i]);
        }
        return s.append(']').toString();
    }

    // ---- objects ----

    public static <T> List<T> asList(T... a) {
        return new ArrayList<T>(a); //@4181
    }
    public static int binarySearch(Object[] a, Object key) {
        return binarySearch0(a, 0, a.length, key); //@2171
    }
    public static int binarySearch(Object[] a, int from, int to, Object key) {
        rangeCheck(a.length, from, to); //@2216
        return binarySearch0(a, from, to, key); //@2217
    }
    private static int binarySearch0(Object[] a, int from, int to, Object key) {
        to--;
        while (from <= to) {
            int m = (from + to) >>> 1;
            Comparable<Object> midVal = (Comparable<Object>) a[m]; //@2229
            int c = midVal.compareTo(key); //@2231
            if (c < 0) from = m + 1;
            else if (c > 0) to = m - 1;
            else return m;
        }
        return ~from;
    }
    public static <T> int binarySearch(T[] a, T key, Comparator<? super T> c) {
        return binarySearch0(a, 0, a.length, key, c); //@2274
    }
    public static <T> int binarySearch(T[] a, int from, int to, T key, Comparator<? super T> c) {
        rangeCheck(a.length, from, to); //@2321
        return binarySearch0(a, from, to, key, c); //@2322
    }
    private static <T> int binarySearch0(T[] a, int from, int to, T key, Comparator<? super T> c) {
        if (c == null) return binarySearch0(a, from, to, key); //@2329
        to--;
        while (from <= to) {
            int m = (from + to) >>> 1;
            int r = c.compare(a[m], key); //@2337
            if (r < 0) from = m + 1;
            else if (r > 0) to = m - 1;
            else return m;
        }
        return ~from;
    }
    public static <T> T[] copyOf(T[] original, int newLength) {
        return (T[]) copyOf(original, newLength, original.getClass()); //@3478
    }
    public static <T, U> T[] copyOf(U[] original, int newLength, Class<? extends T[]> newType) {
        if (newLength < 0) {
            if (newType.getName().equals("[Ljava.lang.Object;")) Fail.size(newLength); //@3509
            Fail.raise(new NegativeArraySizeException(Text.of(newLength)), //@3510
                "java.lang.reflect.Array.newArray(Native Method)\njava.lang.reflect.Array.newInstance(Array.java:76)");
        }
        T[] copy = (T[]) Mem.array(newType.number, newLength);
        System.arraycopy(original, 0, copy, 0, Math.min(original.length, newLength)); //@3511
        return copy;
    }
    public static <T> T[] copyOfRange(T[] original, int from, int to) {
        return (T[]) copyOfRange(original, from, to, original.getClass()); //@3764
    }
    public static <T, U> T[] copyOfRange(U[] original, int from, int to, Class<? extends T[]> newType) {
        if (from > to) wrong(from, to); //@3804
        T[] copy = (T[]) Mem.array(newType.number, to - from);
        System.arraycopy(original, from, copy, 0, Math.min(original.length - from, to - from)); //@3810
        return copy;
    }
    public static boolean deepEquals(Object[] a, Object[] b) {
        if (a == b) return true;
        if (a == null || b == null || a.length != b.length) return false;
        for (int i = 0; i < a.length; i++) {
            Object x = a[i], y = b[i];
            if (x == y) continue;
            if (x == null) return false;
            boolean same = deepEquals0(x, y); //@4661
            if (!same) return false;
        }
        return true;
    }
    static boolean deepEquals0(Object a, Object b) {
        if (a instanceof Object[] && b instanceof Object[]) return deepEquals((Object[]) a, (Object[]) b); //@4673
        if (a instanceof int[] && b instanceof int[]) return equals((int[]) a, (int[]) b);
        if (a instanceof long[] && b instanceof long[]) return equals((long[]) a, (long[]) b);
        if (a instanceof double[] && b instanceof double[]) return equals((double[]) a, (double[]) b);
        if (a instanceof char[] && b instanceof char[]) return equals((char[]) a, (char[]) b);
        if (a instanceof byte[] && b instanceof byte[]) return equals((byte[]) a, (byte[]) b);
        if (a instanceof short[] && b instanceof short[]) return equals((short[]) a, (short[]) b);
        if (a instanceof float[] && b instanceof float[]) return equals((float[]) a, (float[]) b);
        if (a instanceof boolean[] && b instanceof boolean[]) return equals((boolean[]) a, (boolean[]) b);
        return a.equals(b); //@4691
    }
    public static int deepHashCode(Object[] a) {
        if (a == null) return 0;
        int h = 1;
        for (int i = 0; i < a.length; i++) {
            Object e = a[i];
            int x;
            if (e instanceof Object[])
                x = deepHashCode((Object[]) e); //@4583
            else
                x = deep(e); //@4581
            h = 31 * h + x;
        }
        return h;
    }
    private static int deep(Object e) {
        if (e == null) return 0;
        if (e instanceof int[]) return hashCode((int[]) e);
        if (e instanceof long[]) return hashCode((long[]) e);
        if (e instanceof double[]) return hashCode((double[]) e);
        if (e instanceof char[]) return hashCode((char[]) e);
        if (e instanceof byte[]) return hashCode((byte[]) e);
        if (e instanceof short[]) return hashCode((short[]) e);
        if (e instanceof float[]) return hashCode((float[]) e);
        if (e instanceof boolean[]) return hashCode((boolean[]) e);
        return e.hashCode();
    }
    public static String deepToString(Object[] a) {
        if (a == null) return "null";
        StringBuilder s = new StringBuilder();
        deepToString(a, s, null); //@5011
        return s.toString();
    }
    private static class Around {
        final Object[] array;
        final Around next;

        Around(Object[] a, Around n) {
            array = a;
            next = n;
        }
    }
    private static void deepToString(Object[] a, StringBuilder s, Around next) {
        Around all = new Around(a, next);
        s.append('[');
        for (int i = 0; i < a.length; i++) {
            if (i > 0) s.append(", ");
            Object e = a[i];
            if (e instanceof Object[]) {
                Around x = all;
                while (x != null && x.array != e) x = x.next;
                if (x != null) s.append("[...]");
                else deepToString((Object[]) e, s, all); //@5058
            } else if (e instanceof int[]) s.append(toString((int[]) e));
            else if (e instanceof long[]) s.append(toString((long[]) e));
            else if (e instanceof double[]) s.append(toString((double[]) e));
            else if (e instanceof char[]) s.append(toString((char[]) e));
            else if (e instanceof byte[]) s.append(toString((byte[]) e));
            else if (e instanceof short[]) s.append(toString((short[]) e));
            else if (e instanceof float[]) s.append(toString((float[]) e));
            else if (e instanceof boolean[]) s.append(toString((boolean[]) e));
            else if (e == null) s.append("null");
            else s.append(e.toString()); //@5061
        }
        s.append(']');
    }
    public static boolean equals(Object[] a, Object[] b) {
        if (a == b) return true;
        if (a == null || b == null || a.length != b.length) return false;
        for (int i = 0; i < a.length; i++)
            if (!Objects.equals(a[i], b[i])) return false; //@2976
        return true;
    }
    public static void fill(Object[] a, Object v) {
        for (int i = 0, n = a.length; i < n; i++) //@3426
            a[i] = v; //@3427
    }
    public static void fill(Object[] a, int from, int to, Object v) {
        rangeCheck(a.length, from, to); //@3450
        for (int i = from; i < to; i++)
            a[i] = v; //@3452
    }
    public static int hashCode(Object[] a) {
        return a == null ? 0 : jdk.internal.util.ArraysSupport.hashCode(a); //@4537
    }
    public static void sort(Object[] a) {
        ComparableTimSort.sort(a, 0, a.length); //@1038
    }
    public static void sort(Object[] a, int from, int to) {
        rangeCheck(a.length, from, to); //@1100
        ComparableTimSort.sort(a, from, to); //@1104
    }
    public static <T> void sort(T[] a, Comparator<? super T> c) {
        if (c == null) sort(a); //@1225
        else TimSort.sort(a, 0, a.length, (Comparator<Object>) c); //@1230
    }
    public static <T> void sort(T[] a, int from, int to, Comparator<? super T> c) {
        if (c == null) {
            sort(a, from, to); //@1298
        } else {
            rangeCheck(a.length, from, to); //@1300
            TimSort.sort(a, from, to, (Comparator<Object>) c); //@1304
        }
    }
    public static <T> void parallelPrefix(T[] array, BinaryOperator<T> op) {
        Objects.requireNonNull(op); //@1384
        int n = array.length; //@1385
        for (int i = 1; i < n; i++)
            array[i] = op.apply(array[i - 1], array[i]); //@1387
    }
    public static <T> void parallelPrefix(T[] array, int fromIndex, int toIndex, BinaryOperator<T> op) {
        Objects.requireNonNull(op); //@1408
        rangeCheck(array.length, fromIndex, toIndex); //@1409
        if (toIndex - fromIndex > 1)
            for (int i = fromIndex + 1; i < toIndex; i++)
                array[i] = op.apply(array[i - 1], array[i]); //@1412
    }
    public static void parallelPrefix(long[] array, LongBinaryOperator op) {
        Objects.requireNonNull(op); //@1430
        int n = array.length; //@1431
        for (int i = 1; i < n; i++)
            array[i] = op.applyAsLong(array[i - 1], array[i]); //@1433
    }
    public static void parallelPrefix(long[] array, int fromIndex, int toIndex, LongBinaryOperator op) {
        Objects.requireNonNull(op); //@1453
        rangeCheck(array.length, fromIndex, toIndex); //@1454
        if (toIndex - fromIndex > 1)
            for (int i = fromIndex + 1; i < toIndex; i++)
                array[i] = op.applyAsLong(array[i - 1], array[i]); //@1457
    }
    public static void parallelPrefix(double[] array, DoubleBinaryOperator op) {
        Objects.requireNonNull(op); //@1478
        int n = array.length; //@1479
        for (int i = 1; i < n; i++)
            array[i] = op.applyAsDouble(array[i - 1], array[i]); //@1481
    }
    public static void parallelPrefix(double[] array, int fromIndex, int toIndex, DoubleBinaryOperator op) {
        Objects.requireNonNull(op); //@1501
        rangeCheck(array.length, fromIndex, toIndex); //@1502
        if (toIndex - fromIndex > 1)
            for (int i = fromIndex + 1; i < toIndex; i++)
                array[i] = op.applyAsDouble(array[i - 1], array[i]); //@1505
    }
    public static void parallelPrefix(int[] array, IntBinaryOperator op) {
        Objects.requireNonNull(op); //@1523
        int n = array.length; //@1524
        for (int i = 1; i < n; i++)
            array[i] = op.applyAsInt(array[i - 1], array[i]); //@1526
    }
    public static void parallelPrefix(int[] array, int fromIndex, int toIndex, IntBinaryOperator op) {
        Objects.requireNonNull(op); //@1546
        rangeCheck(array.length, fromIndex, toIndex); //@1547
        if (toIndex - fromIndex > 1)
            for (int i = fromIndex + 1; i < toIndex; i++)
                array[i] = op.applyAsInt(array[i - 1], array[i]); //@1550
    }
    public static <T> void setAll(T[] array, IntFunction<? extends T> generator) {
        Objects.requireNonNull(generator); //@5096
        int n = array.length; //@5097
        for (int i = 0; i < n; i++)
            array[i] = generator.apply(i); //@5098
    }
    public static void setAll(int[] array, IntUnaryOperator generator) {
        Objects.requireNonNull(generator); //@5152
        int n = array.length; //@5153
        for (int i = 0; i < n; i++)
            array[i] = generator.applyAsInt(i); //@5154
    }
    public static void setAll(long[] array, IntToLongFunction generator) {
        Objects.requireNonNull(generator); //@5207
        int n = array.length; //@5208
        for (int i = 0; i < n; i++)
            array[i] = generator.applyAsLong(i); //@5209
    }
    public static void setAll(double[] array, IntToDoubleFunction generator) {
        Objects.requireNonNull(generator); //@5262
        int n = array.length; //@5263
        for (int i = 0; i < n; i++)
            array[i] = generator.applyAsDouble(i); //@5264
    }
    public static String toString(Object[] a) {
        if (a == null) return "null";
        StringBuilder s = new StringBuilder("[");
        for (int i = 0; i < a.length; i++) {
            if (i > 0) s.append(", ");
            s.append(String.valueOf(a[i])); //@4963
        }
        return s.append(']').toString();
    }

    private static class ArrayList<E> extends AbstractList<E> implements RandomAccess, java.io.Serializable {
        private final E[] a;

        ArrayList(E[] array) {
            a = Objects.requireNonNull(array); //@4197
        }
        Source source() {
            return new Source.Array(a, 0, a.length);
        }
        public int size() {
            return a.length;
        }
        public Object[] toArray() {
            return Copy.part(a, 0, a.length, a.length);
        }
        public <T> T[] toArray(T[] a) {
            int n = size();
            if (a.length < n) //@4214
                return (T[]) Arrays.copyOf(this.a, n, a.getClass()); //@4215
            System.arraycopy(this.a, 0, a, 0, n); //@4217
            if (a.length > n) a[n] = null;
            return a;
        }
        public E get(int i) {
            return a[i]; //@4225
        }
        public E set(int i, E e) {
            E old = a[i]; //@4230
            a[i] = e; //@4231
            return old;
        }
        public int indexOf(Object o) {
            for (int i = 0; i < a.length; i++)
                if (o == null ? a[i] == null : o.equals(a[i])) return i; //@4244
            return -1;
        }
        public boolean contains(Object o) {
            return indexOf(o) >= 0; //@4252
        }
        public void sort(Comparator<? super E> c) {
            Arrays.sort(a, c); //@4279
        }
        public void forEach(Consumer<? super E> action) {
            Objects.requireNonNull(action); //@4262
            for (int i = 0; i < a.length; i++)
                action.accept(a[i]); //@4264
        }
        public void replaceAll(UnaryOperator<E> operator) {
            Objects.requireNonNull(operator); //@4270
            for (int i = 0; i < a.length; i++)
                a[i] = (E) operator.apply(a[i]); //@4273
        }
        public Iterator<E> iterator() {
            return new ArrayItr<E>(a);
        }
    }
    private static class ArrayItr<E> implements Iterator<E> {
        private int cursor;
        private final E[] a;

        ArrayItr(E[] array) {
            a = array;
        }
        public boolean hasNext() {
            return cursor < a.length;
        }
        public E next() {
            if (cursor >= a.length) Fail.element(); //@4305
            return a[cursor++];
        }
    }
    public static <T> Stream<T> stream(T[] array) {
        return stream(array, 0, array.length);
    }
    public static <T> Stream<T> stream(T[] array, int startInclusive, int endExclusive) {
        return new Ref<T>(new Source.Array(Objects.requireNonNull(array), startInclusive, endExclusive));
    }
    public static IntStream stream(int[] array) {
        return stream(array, 0, array.length);
    }
    public static IntStream stream(int[] array, int startInclusive, int endExclusive) {
        return new Ints(new Source.IntArray(Objects.requireNonNull(array), startInclusive, endExclusive));
    }
    public static LongStream stream(long[] array) {
        return stream(array, 0, array.length);
    }
    public static LongStream stream(long[] array, int startInclusive, int endExclusive) {
        return new Longs(new Source.LongArray(Objects.requireNonNull(array), startInclusive, endExclusive));
    }
    public static DoubleStream stream(double[] array) {
        return stream(array, 0, array.length);
    }
    public static DoubleStream stream(double[] array, int startInclusive, int endExclusive) {
        return new Doubles(new Source.DoubleArray(Objects.requireNonNull(array), startInclusive, endExclusive));
    }
    public static native boolean equals(boolean[] a, int from, int to, boolean[] b, int fromB, int toB);
    public static native boolean equals(byte[] a, int from, int to, byte[] b, int fromB, int toB);
    public static native boolean equals(Object[] a, int from, int to, Object[] b, int fromB, int toB);
    public static native boolean equals(float[] a, int from, int to, float[] b, int fromB, int toB);
    public static native boolean equals(double[] a, int from, int to, double[] b, int fromB, int toB);
    public static native boolean equals(int[] a, int from, int to, int[] b, int fromB, int toB);
    public static native boolean equals(char[] a, int from, int to, char[] b, int fromB, int toB);
    public static native boolean equals(long[] a, int from, int to, long[] b, int fromB, int toB);
    public static native boolean equals(short[] a, int from, int to, short[] b, int fromB, int toB);
    public static native <T> boolean equals(T[] a, T[] b, Comparator<? super T> c);
    public static native <T> boolean equals(T[] a, int from, int to, T[] b, int fromB, int toB, Comparator<? super T> c);
}
