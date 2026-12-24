package java.lang;

public final class Integer {
    public static final int MIN_VALUE = -2147483648;
    public static final int MAX_VALUE = 2147483647;
    public static final int SIZE = 32;
    public static final int BYTES = 4;
    public native Integer(int a) { }
    public native Integer(String a) { }
    public static native int bitCount(int a);
    public native byte byteValue();
    public static native int compare(int a, int b);
    public native int compareTo(Integer a);
    public static native int compareUnsigned(int a, int b);
    public static native int divideUnsigned(int a, int b);
    public native double doubleValue();
    public native boolean equals(Object a);
    public native float floatValue();
    public native int hashCode();
    public static native int hashCode(int a);
    public static native int highestOneBit(int a);
    public native int intValue();
    public native long longValue();
    public static native int lowestOneBit(int a);
    public static native int max(int a, int b);
    public static native int min(int a, int b);
    public static native int numberOfLeadingZeros(int a);
    public static native int numberOfTrailingZeros(int a);
    public static native int parseInt(CharSequence a, int b, int c, int d);
    public static native int parseInt(String a);
    public static native int parseInt(String a, int b);
    public static native int remainderUnsigned(int a, int b);
    public static native int reverse(int a);
    public static native int reverseBytes(int a);
    public static native int rotateLeft(int a, int b);
    public static native int rotateRight(int a, int b);
    public native short shortValue();
    public static native int signum(int a);
    public static native int sum(int a, int b);
    public static native String toBinaryString(int a);
    public static String toHexString(int a) {
        int at = Numbers.TEXT + 8;
        do {
            at--;
            int d = a & 15;
            Mem.store8(at, d < 10 ? '0' + d : 'a' + d - 10);
            a >>>= 4;
        } while (a != 0);
        return Text.ascii(at, Numbers.TEXT + 8 - at);
    }
    public static native String toOctalString(int a);
    public native String toString();
    public static native String toString(int a);
    public static native String toString(int a, int b);
    public static native long toUnsignedLong(int a);
    public static native String toUnsignedString(int a);
    public static native String toUnsignedString(int a, int b);
    public static native Integer valueOf(String a);
    public static native Integer valueOf(String a, int b);
    public static native Integer valueOf(int a);
}
