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
    public static native int compare(double a, double b);
    public native int compareTo(Double a);
    public static native long doubleToLongBits(double a);
    public static native long doubleToRawLongBits(double a);
    public native double doubleValue();
    public native boolean equals(Object a);
    public native float floatValue();
    public native int hashCode();
    public static native int hashCode(double a);
    public native int intValue();
    public static native boolean isFinite(double a);
    public native boolean isInfinite();
    public static native boolean isInfinite(double a);
    public native boolean isNaN();
    public static native boolean isNaN(double a);
    public static native double longBitsToDouble(long a);
    public native long longValue();
    public static native double max(double a, double b);
    public static native double min(double a, double b);
    public static native double parseDouble(String a);
    public native short shortValue();
    public static native double sum(double a, double b);
    public native String toString();
    public static native String toString(double a);
    public static native Double valueOf(String a);
    public static native Double valueOf(double a);
}
