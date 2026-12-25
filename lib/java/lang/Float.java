package java.lang;

public final class Float extends Number implements Comparable<Float>, java.lang.constant.Constable, java.lang.constant.ConstantDesc { //@78
    public static final float POSITIVE_INFINITY = 1.0f / 0.0f;
    public static final float NEGATIVE_INFINITY = -1.0f / 0.0f;
    public static final float NaN = 0.0f / 0.0f;
    public static final float MAX_VALUE = 3.4028235E38f;
    public static final float MIN_NORMAL = 1.17549435E-38f;
    public static final float MIN_VALUE = 1.4E-45f;
    public static final int SIZE = 32;
    public static final int PRECISION = 24;
    public static final int MAX_EXPONENT = 127;
    public static final int MIN_EXPONENT = -126;
    public static final int BYTES = 4;
    private final float value;
    public Float(float a) {
        value = a;
    }
    public Float(double a) {
        value = (float) a;
    }
    public Float(String a) {
        value = parse(a, "\njava.lang.Float.<init>(Float.java:710)");
    }
    public static int compare(float a, float b) {
        if (a < b) return -1;
        if (a > b) return 1;
        return Integer.compare(floatToIntBits(a), floatToIntBits(b));
    }
    public static native float float16ToFloat(short a);
    public static int floatToIntBits(float a) {
        return a != a ? 0x7FC00000 : Mem.bits(a);
    }
    public static native short floatToFloat16(float a);
    public static int floatToRawIntBits(float a) {
        return Mem.bits(a);
    }
    public static int hashCode(float a) {
        return floatToIntBits(a);
    }
    public static float intBitsToFloat(int a) {
        return Mem.real(a);
    }
    public static boolean isFinite(float a) {
        return Mem.abs(a) <= MAX_VALUE;
    }
    public boolean isInfinite() {
        return isInfinite(value);
    }
    public static boolean isInfinite(float a) {
        return Mem.abs(a) > MAX_VALUE;
    }
    public boolean isNaN() {
        return value != value;
    }
    public static boolean isNaN(float a) {
        return a != a;
    }
    public static float max(float a, float b) {
        return Mem.max(a, b);
    }
    public static float min(float a, float b) {
        return Mem.min(a, b);
    }
    static float parse(String a, String last) {
        return Mem.real((int) Parse.real(a, 23, 150, 0xFF, 31, "parseFloat(FloatingDecimal.java:122)\njava.lang.Float.parseFloat(Float.java:597)" + last));
    }
    public static float parseFloat(String a) {
        return parse(a, "");
    }
    public static float sum(float a, float b) {
        return a + b;
    }
    public static native String toHexString(float a);
    public static String toString(float a) {
        return Text.of(a);
    }
    public static Float valueOf(String a) {
        return new Float(parse(a, "\njava.lang.Float.valueOf(Float.java:560)"));
    }
    public static Float valueOf(float a) {
        return new Float(a);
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
        return (long) value;
    }
    public short shortValue() {
        return (short) value;
    }
    public int compareTo(Float anotherFloat) {
        return compare(value, anotherFloat.value); //@1268
    }
    public boolean equals(Object a) {
        return a instanceof Float && floatToIntBits(value) == floatToIntBits(((Float) a).value);
    }
    public int hashCode() {
        return hashCode(value);
    }
    public String toString() {
        return Text.of(value);
    }
}
