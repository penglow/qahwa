package java.lang;

public final class Short extends Number implements Comparable<Short>, java.lang.constant.Constable { //@63
    public static final short MIN_VALUE = -32768;
    public static final short MAX_VALUE = 32767;
    public static final int SIZE = 16;
    public static final int BYTES = 2;
    private final short value;
    public Short(short a) {
        value = a;
    }
    public Short(String a) {
        value = parse(a, 10, "\njava.lang.Short.<init>(Short.java:380)");
    }
    public static int compare(short a, short b) {
        return a - b;
    }
    public static int compareUnsigned(short a, short b) {
        return toUnsignedInt(a) - toUnsignedInt(b);
    }
    public static native Short decode(String a);
    public static int hashCode(short a) {
        return a;
    }
    static short parse(String a, int b, String last) {
        int x = (int) Parse.integer(a, b, false, "\njava.lang.Short.parseShort(Short.java:138)" + last);
        if (x != (short) x) Parse.number("Value out of range. Value:\"" + a + "\" Radix:" + b, "java.lang.Short.parseShort(Short.java:140)" + last);
        return (short) x;
    }
    public static short parseShort(String a) {
        return parse(a, 10, "\njava.lang.Short.parseShort(Short.java:164)");
    }
    public static short parseShort(String a, int b) {
        return parse(a, b, "");
    }
    public static short reverseBytes(short a) {
        return (short) (a << 8 | a >> 8 & 0xFF);
    }
    public static String toString(short a) {
        return Text.of(a);
    }
    public static int toUnsignedInt(short a) {
        return a & 0xFFFF;
    }
    public static long toUnsignedLong(short a) {
        return a & 0xFFFFL;
    }
    public static Short valueOf(String a) {
        return valueOf(parse(a, 10, "\njava.lang.Short.valueOf(Short.java:194)\njava.lang.Short.valueOf(Short.java:220)"));
    }
    public static Short valueOf(String a, int b) {
        return valueOf(parse(a, b, "\njava.lang.Short.valueOf(Short.java:194)"));
    }
    // The shared ones, made when they are asked for.
    static Short[] small;
    public static Short valueOf(short a) {
        if (a + 128 >>> 8 != 0) return new Short(a);
        if (small == null) small = new Short[256];
        Short x = small[a + 128];
        if (x == null) {
            x = new Short(a);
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
        return value;
    }
    public int compareTo(Short anotherShort) {
        return compare(value, anotherShort.value); //@506
    }
    public boolean equals(Object a) {
        return a instanceof Short && value == ((Short) a).value;
    }
    public int hashCode() {
        return hashCode(value);
    }
    public String toString() {
        return Text.of(value);
    }
}
