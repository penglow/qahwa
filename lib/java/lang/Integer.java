package java.lang;

public final class Integer extends Number implements Comparable<Integer>, java.lang.constant.Constable, java.lang.constant.ConstantDesc { //@77
    public static final int MIN_VALUE = -2147483648;
    public static final int MAX_VALUE = 2147483647;
    public static final int SIZE = 32;
    public static final int BYTES = 4;
    public static int bitCount(int a) {
        return Mem.ones(a);
    }
    public static int compare(int a, int b) {
        return a < b ? -1 : a == b ? 0 : 1;
    }
    public static int compareUnsigned(int a, int b) {
        return compare(a + 0x80000000, b + 0x80000000);
    }
    public static int divideUnsigned(int a, int b) {
        if (b == 0) Fail.divide();
        return Mem.divide(a, b);
    }
    public static int hashCode(int a) {
        return a;
    }
    public static int highestOneBit(int a) {
        return a & 0x80000000 >>> Mem.zeros(a);
    }
    public static int lowestOneBit(int a) {
        return a & -a;
    }
    public static int max(int a, int b) {
        return a > b ? a : b;
    }
    public static int min(int a, int b) {
        return a < b ? a : b;
    }
    public static int numberOfLeadingZeros(int a) {
        return Mem.zeros(a);
    }
    public static int numberOfTrailingZeros(int a) {
        return Mem.low(a);
    }
    public static int parseInt(CharSequence a, int b, int c, int d) {
        return (int) Parse.part(a, b, c, d, false);
    }
    public static int parseInt(String a) {
        return (int) Parse.integer(a, 10, false, "\njava.lang.Integer.parseInt(Integer.java:662)");
    }
    public static int parseInt(String a, int b) {
        return (int) Parse.integer(a, b, false, "");
    }
    public static int remainderUnsigned(int a, int b) {
        if (b == 0) Fail.divide();
        return Mem.rest(a, b);
    }
    public static int reverse(int a) {
        a = a >>> 1 & 0x55555555 | (a & 0x55555555) << 1;
        a = a >>> 2 & 0x33333333 | (a & 0x33333333) << 2;
        return reverseBytes(a >>> 4 & 0x0F0F0F0F | (a & 0x0F0F0F0F) << 4);
    }
    public static int reverseBytes(int a) {
        return a << 24 | (a & 0xFF00) << 8 | a >>> 8 & 0xFF00 | a >>> 24;
    }
    public static int rotateLeft(int a, int b) {
        return a << b | a >>> -b;
    }
    public static int rotateRight(int a, int b) {
        return a >>> b | a << -b;
    }
    public static int signum(int a) {
        return a >> 31 | -a >>> 31;
    }
    public static int sum(int a, int b) {
        return a + b;
    }
    public static String toBinaryString(int a) {
        return Numbers.bits(a & 0xFFFFFFFFL, 1);
    }
    public static String toHexString(int a) {
        return Numbers.bits(a & 0xFFFFFFFFL, 4);
    }
    public static String toOctalString(int a) {
        return Numbers.bits(a & 0xFFFFFFFFL, 3);
    }
    public static String toString(int a) {
        return Text.of(a);
    }
    public static String toString(int a, int b) {
        return Numbers.radix(a, b);
    }
    public static long toUnsignedLong(int a) {
        return a & 0xFFFFFFFFL;
    }
    public static String toUnsignedString(int a) {
        return Text.of(a & 0xFFFFFFFFL);
    }
    public static String toUnsignedString(int a, int b) {
        return Numbers.radix(a & 0xFFFFFFFFL, b);
    }
    private final int value;
    public Integer(int a) {
        value = a;
    }
    public Integer(String a) {
        value = (int) Parse.integer(a, 10, false, "\njava.lang.Integer.<init>(Integer.java:1052)");
    }
    public static Integer valueOf(String a) {
        return valueOf((int) Parse.integer(a, 10, false, "\njava.lang.Integer.valueOf(Integer.java:912)"));
    }
    public static Integer valueOf(String a, int b) {
        return valueOf((int) Parse.integer(a, b, false, "\njava.lang.Integer.valueOf(Integer.java:886)"));
    }
    // The shared ones, made when they are asked for.
    static Integer[] small;
    // Short, so that the engine puts it in place of its calls.
    public static Integer valueOf(int a) {
        return a + 128 >>> 8 != 0 ? new Integer(a) : shared(a);
    }
    private static Integer shared(int a) {
        if (small == null) small = new Integer[256];
        Integer x = small[a + 128];
        if (x == null) {
            x = new Integer(a);
            small[a + 128] = x;
        }
        return x;
    }
    public byte byteValue() {
        return (byte) value;
    }
    public double doubleValue() {
        return value;
    }
    public float floatValue() {
        return value;
    }
    public int intValue() {
        return value;
    }
    public long longValue() {
        return value;
    }
    public short shortValue() {
        return (short) value;
    }
    public int compareTo(Integer anotherInteger) {
        return compare(value, anotherInteger.value); //@1392
    }
    public boolean equals(Object a) {
        return a instanceof Integer && value == ((Integer) a).value;
    }
    public int hashCode() {
        return hashCode(value);
    }
    public String toString() {
        return Text.of(value);
    }
}
