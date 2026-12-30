package java.lang;

public abstract class Record {
    protected Record() { }

    public abstract boolean equals(Object obj);
    public abstract int hashCode();
    public abstract String toString();

    // What the methods that a record gets by itself are made of.
    static boolean same(float a, float b) {
        return Float.compare(a, b) == 0;
    }
    static boolean same(double a, double b) {
        return Double.compare(a, b) == 0;
    }
    static boolean same(Object a, Object b) {
        return a == b || a != null && a.equals(b);
    }
    static int hash(int h, int v) {
        return h * 31 + v;
    }
    static int hash(int h, long v) {
        return h * 31 + Long.hashCode(v);
    }
    static int hash(int h, float v) {
        return h * 31 + Float.hashCode(v);
    }
    static int hash(int h, double v) {
        return h * 31 + Double.hashCode(v);
    }
    static int hash(int h, boolean v) {
        return h * 31 + Boolean.hashCode(v);
    }
    static int hash(int h, Object v) {
        return h * 31 + (v == null ? 0 : v.hashCode());
    }
}
