package java.lang;

public final class Double {
    public static final double POSITIVE_INFINITY = 1.0 / 0.0;
    public static final double NEGATIVE_INFINITY = -1.0 / 0.0;
    public static final double NaN = 0.0 / 0.0;
    public static final double MAX_VALUE = 1.7976931348623157E308;
    public static final double MIN_NORMAL = 2.2250738585072014E-308;
    public static final double MIN_VALUE = 4.9E-324;
    public static final int SIZE = 64;
    public static final int PRECISION = 53;
    public static final int MAX_EXPONENT = 1023;
    public static final int MIN_EXPONENT = -1022;
    public static final int BYTES = 8;
    public native Double(double a) { }
    public native Double(String a) { }
    public native byte byteValue();
    public static int compare(double a, double b) {
        if (a < b) return -1;
        if (a > b) return 1;
        return Long.compare(doubleToLongBits(a), doubleToLongBits(b));
    }
    public native int compareTo(Double a);
    public static long doubleToLongBits(double a) {
        return a != a ? 0x7FF8000000000000L : Mem.bits(a);
    }
    public static long doubleToRawLongBits(double a) {
        return Mem.bits(a);
    }
    public native double doubleValue();
    public native boolean equals(Object a);
    public native float floatValue();
    public native int hashCode();
    public static int hashCode(double a) {
        return Long.hashCode(doubleToLongBits(a));
    }
    public native int intValue();
    public static boolean isFinite(double a) {
        return Mem.abs(a) <= MAX_VALUE;
    }
    public native boolean isInfinite();
    public static boolean isInfinite(double a) {
        return Mem.abs(a) > MAX_VALUE;
    }
    public native boolean isNaN();
    public static boolean isNaN(double a) {
        return a != a;
    }
    public static double longBitsToDouble(long a) {
        return Mem.real(a);
    }
    public native long longValue();
    public static double max(double a, double b) {
        return Mem.max(a, b);
    }
    public static double min(double a, double b) {
        return Mem.min(a, b);
    }
    public static double parseDouble(String a) {
        return Mem.real(Parse.real(a, 52, 1075, 0x7FF, 63));
    }
    public native short shortValue();
    public static double sum(double a, double b) {
        return a + b;
    }
    public native String toString();
    public static String toString(double a) {
        return Text.of(a);
    }
    public static native Double valueOf(String a);
    public static native Double valueOf(double a);
}
