package java.lang;

public final class Long extends Number implements Comparable<Long>, java.lang.constant.Constable, java.lang.constant.ConstantDesc { //@77
    public static final long MIN_VALUE = 0x8000000000000000L;
    public static final long MAX_VALUE = 9223372036854775807L;
    public static final int SIZE = 64;
    public static final int BYTES = 8;
    public static int bitCount(long a) {
        return Mem.ones(a);
    }
    public static int compare(long a, long b) {
        return a < b ? -1 : a == b ? 0 : 1;
    }
    public static int compareUnsigned(long a, long b) {
        return compare(a + 0x8000000000000000L, b + 0x8000000000000000L);
    }
    public static long divideUnsigned(long a, long b) {
        if (b == 0) Fail.divide();
        return Mem.divide(a, b);
    }
    public static int hashCode(long a) {
        return (int) (a ^ a >>> 32);
    }
    public static long highestOneBit(long a) {
        return a & 0x8000000000000000L >>> Mem.zeros(a);
    }
    public static long lowestOneBit(long a) {
        return a & -a;
    }
    public static long max(long a, long b) {
        return a > b ? a : b;
    }
    public static long min(long a, long b) {
        return a < b ? a : b;
    }
    public static int numberOfLeadingZeros(long a) {
        return Mem.zeros(a);
    }
    public static int numberOfTrailingZeros(long a) {
        return Mem.low(a);
    }
    public static long parseLong(CharSequence a, int b, int c, int d) {
        return Parse.part(a, b, c, d, true);
    }
    public static long parseLong(String a) {
        return Parse.integer(a, 10, true, "\njava.lang.Long.parseLong(Long.java:698)");
    }
    public static long parseLong(String a, int b) {
        return Parse.integer(a, b, true, "");
    }
    public static long remainderUnsigned(long a, long b) {
        if (b == 0) Fail.divide();
        return Mem.rest(a, b);
    }
    public static long reverse(long a) {
        return (long) Integer.reverse((int) a) << 32 | Integer.reverse((int) (a >>> 32)) & 0xFFFFFFFFL;
    }
    public static long reverseBytes(long a) {
        return (long) Integer.reverseBytes((int) a) << 32 | Integer.reverseBytes((int) (a >>> 32)) & 0xFFFFFFFFL;
    }
    public static long rotateLeft(long a, int b) {
        return a << b | a >>> -b;
    }
    public static long rotateRight(long a, int b) {
        return a >>> b | a << -b;
    }
    public static int signum(long a) {
        return (int) (a >> 63 | -a >>> 63);
    }
    public static long sum(long a, long b) {
        return a + b;
    }
    public static String toBinaryString(long a) {
        return Numbers.bits(a, 1);
    }
    public static String toHexString(long a) {
        return Numbers.bits(a, 4);
    }
    public static String toOctalString(long a) {
        return Numbers.bits(a, 3);
    }
    public static String toString(long a) {
        return Text.of(a);
    }
    public static String toString(long a, int b) {
        return Numbers.radix(a, b);
    }
    public static String toUnsignedString(long a) {
        return toUnsignedString(a, 10);
    }
    public static String toUnsignedString(long a, int b) {
        if (a >= 0) return Numbers.radix(a, b);
        if (b < 2 || b > 36) b = 10;
        // The last digit apart, because the rest is not negative.
        long q = Mem.divide(a, (long) b);
        return Text.join(Numbers.radix(q, b), Numbers.radix(a - q * b, b));
    }
    private final long value;
    public Long(long a) {
        value = a;
    }
    public Long(String a) {
        value = Parse.integer(a, 10, true, "\njava.lang.Long.<init>(Long.java:1137)");
    }
    public static Long valueOf(String a) {
        return valueOf(Parse.integer(a, 10, true, "\njava.lang.Long.valueOf(Long.java:950)"));
    }
    public static Long valueOf(String a, int b) {
        return valueOf(Parse.integer(a, b, true, "\njava.lang.Long.valueOf(Long.java:923)"));
    }
    // The shared ones, made when they are asked for.
    static Long[] small;
    // Short, so that the engine puts it in place of its calls.
    public static Long valueOf(long a) {
        return a + 128 >>> 8 != 0 ? new Long(a) : shared(a);
    }
    private static Long shared(long a) {
        if (small == null) small = new Long[256];
        Long x = small[(int) a + 128];
        if (x == null) {
            x = new Long(a);
            small[(int) a + 128] = x;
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
        return (int) value;
    }
    public long longValue() {
        return value;
    }
    public short shortValue() {
        return (short) value;
    }
    public int compareTo(Long anotherLong) {
        return compare(value, anotherLong.value); //@1397
    }
    public boolean equals(Object a) {
        return a instanceof Long && value == ((Long) a).value;
    }
    public int hashCode() {
        return hashCode(value);
    }
    public String toString() {
        return Text.of(value);
    }
}
