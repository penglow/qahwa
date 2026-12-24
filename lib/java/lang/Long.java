package java.lang;

public final class Long {
    public static final long MIN_VALUE = 0x8000000000000000L;
    public static final long MAX_VALUE = 9223372036854775807L;
    public static final int SIZE = 64;
    public static final int BYTES = 8;
    public native Long(String a) { }
    public native Long(long a) { }
    public static native int bitCount(long a);
    public native byte byteValue();
    public static native int compare(long a, long b);
    public native int compareTo(Long a);
    public static native int compareUnsigned(long a, long b);
    public static native long divideUnsigned(long a, long b);
    public native double doubleValue();
    public native boolean equals(Object a);
    public native float floatValue();
    public native int hashCode();
    public static native int hashCode(long a);
    public static native long highestOneBit(long a);
    public native int intValue();
    public native long longValue();
    public static native long lowestOneBit(long a);
    public static native long max(long a, long b);
    public static native long min(long a, long b);
    public static native int numberOfLeadingZeros(long a);
    public static native int numberOfTrailingZeros(long a);
    public static native long parseLong(CharSequence a, int b, int c, int d);
    public static native long parseLong(String a);
    public static native long parseLong(String a, int b);
    public static native long remainderUnsigned(long a, long b);
    public static native long reverse(long a);
    public static native long reverseBytes(long a);
    public static native long rotateLeft(long a, int b);
    public static native long rotateRight(long a, int b);
    public native short shortValue();
    public static native int signum(long a);
    public static native long sum(long a, long b);
    public static native String toBinaryString(long a);
    public static native String toHexString(long a);
    public static native String toOctalString(long a);
    public native String toString();
    public static native String toString(long a);
    public static native String toString(long a, int b);
    public static native String toUnsignedString(long a);
    public static native String toUnsignedString(long a, int b);
    public static native Long valueOf(String a);
    public static native Long valueOf(String a, int b);
    public static native Long valueOf(long a);
}
