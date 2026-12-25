package java.lang;

public final class Byte extends Number implements Comparable<Byte>, java.lang.constant.Constable { //@63
    public static final byte MIN_VALUE = -128;
    public static final byte MAX_VALUE = 127;
    public static final int SIZE = 8;
    public static final int BYTES = 1;
    private final byte value;
    public Byte(byte a) {
        value = a;
    }
    public Byte(String a) {
        value = parse(a, 10, "\njava.lang.Byte.<init>(Byte.java:374)");
    }
    public static int compare(byte a, byte b) {
        return a - b;
    }
    public static int compareUnsigned(byte a, byte b) {
        return toUnsignedInt(a) - toUnsignedInt(b);
    }
    public static native Byte decode(String a);
    public static int hashCode(byte a) {
        return a;
    }
    static byte parse(String a, int b, String last) {
        int x = (int) Parse.integer(a, b, false, "\njava.lang.Byte.parseByte(Byte.java:195)" + last);
        if (x != (byte) x) Parse.number("Value out of range. Value:\"" + a + "\" Radix:" + b, "java.lang.Byte.parseByte(Byte.java:197)" + last);
        return (byte) x;
    }
    public static byte parseByte(String a) {
        return parse(a, 10, "\njava.lang.Byte.parseByte(Byte.java:221)");
    }
    public static byte parseByte(String a, int b) {
        return parse(a, b, "");
    }
    public static String toString(byte a) {
        return Text.of(a);
    }
    public static int toUnsignedInt(byte a) {
        return a & 0xFF;
    }
    public static long toUnsignedLong(byte a) {
        return a & 0xFFL;
    }
    public static Byte valueOf(String a) {
        return valueOf(parse(a, 10, "\njava.lang.Byte.valueOf(Byte.java:251)\njava.lang.Byte.valueOf(Byte.java:277)"));
    }
    public static Byte valueOf(String a, int b) {
        return valueOf(parse(a, b, "\njava.lang.Byte.valueOf(Byte.java:251)"));
    }
    // The shared ones, made when they are asked for.
    static Byte[] small;
    public static Byte valueOf(byte a) {
        if (small == null) small = new Byte[256];
        Byte x = small[a + 128];
        if (x == null) {
            x = new Byte(a);
            small[a + 128] = x;
        }
        return x;
    }
    public byte byteValue() {
        return value;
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
    public int compareTo(Byte anotherByte) {
        return compare(value, anotherByte.value); //@500
    }
    public boolean equals(Object a) {
        return a instanceof Byte && value == ((Byte) a).value;
    }
    public int hashCode() {
        return hashCode(value);
    }
    public String toString() {
        return Text.of(value);
    }
}
