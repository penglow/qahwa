package qahwa;

// System.arraycopy.
class Copy {
    static final String HERE = "java.lang.System.arraycopy(Native Method)";

    static void copy(Object a, int from, Object b, int to, int n) {
        if (a == null || b == null) Fail.raise("java.lang.NullPointerException", null, HERE);
        if (a instanceof Object[] && b instanceof Object[]) {
            Object[] x = (Object[]) a, y = (Object[]) b;
            check(x.length, y.length, "object array[", from, to, n);
            Fail.from = a;
            Fail.to = b;
            if (x == y && from < to) for (int i = n - 1; i >= 0; i--) y[to + i] = x[from + i];
            else for (int i = 0; i < n; i++) y[to + i] = x[from + i];
            Fail.from = null;
        } else if (a instanceof int[] && b instanceof int[]) {
            int[] x = (int[]) a, y = (int[]) b;
            check(x.length, y.length, "int[", from, to, n);
            Mem.copy(y, to, x, from, n);
        } else if (a instanceof char[] && b instanceof char[]) {
            char[] x = (char[]) a, y = (char[]) b;
            check(x.length, y.length, "char[", from, to, n);
            Mem.copy(y, to, x, from, n);
        } else if (a instanceof long[] && b instanceof long[]) {
            long[] x = (long[]) a, y = (long[]) b;
            check(x.length, y.length, "long[", from, to, n);
            Mem.copy(y, to, x, from, n);
        } else if (a instanceof double[] && b instanceof double[]) {
            double[] x = (double[]) a, y = (double[]) b;
            check(x.length, y.length, "double[", from, to, n);
            Mem.copy(y, to, x, from, n);
        } else if (a instanceof boolean[] && b instanceof boolean[]) {
            boolean[] x = (boolean[]) a, y = (boolean[]) b;
            check(x.length, y.length, "boolean[", from, to, n);
            Mem.copy(y, to, x, from, n);
        } else if (a instanceof byte[] && b instanceof byte[]) {
            byte[] x = (byte[]) a, y = (byte[]) b;
            check(x.length, y.length, "byte[", from, to, n);
            Mem.copy(y, to, x, from, n);
        } else if (a instanceof short[] && b instanceof short[]) {
            short[] x = (short[]) a, y = (short[]) b;
            check(x.length, y.length, "short[", from, to, n);
            Mem.copy(y, to, x, from, n);
        } else if (a instanceof float[] && b instanceof float[]) {
            float[] x = (float[]) a, y = (float[]) b;
            check(x.length, y.length, "float[", from, to, n);
            Mem.copy(y, to, x, from, n);
        } else {
            String x = name(a), y = name(b);
            if (x == null) x = "source type " + Fail.nameOf(a) + " is not an array";
            else if (y == null) x = "destination type " + Fail.nameOf(b) + " is not an array";
            else x = "type mismatch: can not copy " + x + " into " + y;
            Fail.raise("java.lang.ArrayStoreException", "arraycopy: " + x, HERE);
        }
    }

    // A new array with `n` elements from `from` on, and room for `size`.
    static Object[] part(Object[] a, int from, int n, int size) {
        Object[] b = new Object[size];
        Mem.copy(b, 0, a, from, n);
        return b;
    }

    // What the message calls the type of an array, or null if it is something else.
    static String name(Object a) {
        String s = Fail.nameOf(a);
        if (s.charAt(0) != '[') return null;
        return a instanceof Object[] ? "object array[]" : Class.element(s, 1) + "[]";
    }

    static void check(int x, int y, String type, int from, int to, int n) {
        String m;
        if (from < 0) m = "source index " + from + " out of bounds for " + type + x + "]";
        else if (to < 0) m = "destination index " + to + " out of bounds for " + type + y + "]";
        else if (n < 0) m = "length " + n + " is negative";
        else if (n > x - from) m = "last source index " + ((from + n) & 0xFFFFFFFFL) + " out of bounds for " + type + x + "]";
        else if (n > y - to) m = "last destination index " + ((to + n) & 0xFFFFFFFFL) + " out of bounds for " + type + y + "]";
        else return;
        Fail.raise("java.lang.ArrayIndexOutOfBoundsException", "arraycopy: " + m, HERE);
    }
}
