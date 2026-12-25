package java.lang;

public final class Double extends Number implements Comparable<Double>, java.lang.constant.Constable, java.lang.constant.ConstantDesc { //@360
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
    public static int compare(double a, double b) {
        if (a < b) return -1;
        if (a > b) return 1;
        return Long.compare(doubleToLongBits(a), doubleToLongBits(b));
    }
    public static long doubleToLongBits(double a) {
        return a != a ? 0x7FF8000000000000L : Mem.bits(a);
    }
    public static long doubleToRawLongBits(double a) {
        return Mem.bits(a);
    }
    public static int hashCode(double a) {
        return Long.hashCode(doubleToLongBits(a));
    }
    public static boolean isFinite(double a) {
        return Mem.abs(a) <= MAX_VALUE;
    }
    public static boolean isInfinite(double a) {
        return Mem.abs(a) > MAX_VALUE;
    }
    public static boolean isNaN(double a) {
        return a != a;
    }
    public static double longBitsToDouble(long a) {
        return Mem.real(a);
    }
    public static double max(double a, double b) {
        return Mem.max(a, b);
    }
    public static double min(double a, double b) {
        return Mem.min(a, b);
    }
    public static double parseDouble(String a) {
        return parse(a, "");
    }
    public static double sum(double a, double b) {
        return a + b;
    }
    public static String toString(double a) {
        return Text.of(a);
    }
    private final double value;
    public Double(double a) {
        value = a;
    }
    static double parse(String a, String last) {
        return Mem.real(Parse.real(a, 52, 1075, 0x7FF, 63, "parseDouble(FloatingDecimal.java:110)\njava.lang.Double.parseDouble(Double.java:971)" + last));
    }
    public Double(String a) {
        value = parse(a, "\njava.lang.Double.<init>(Double.java:1067)");
    }
    public static Double valueOf(String a) {
        return new Double(parse(a, "\njava.lang.Double.valueOf(Double.java:933)"));
    }
    public static Double valueOf(double a) {
        return new Double(a);
    }
    public boolean isInfinite() {
        return isInfinite(value);
    }
    public boolean isNaN() {
        return value != value;
    }
    public byte byteValue() {
        return (byte) value;
    }
    public double doubleValue() {
        return value;
    }
    public float floatValue() {
        return (float) value;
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
    public int compareTo(Double anotherDouble) {
        return compare(value, anotherDouble.value); //@1447
    }
    public boolean equals(Object a) {
        return a instanceof Double && doubleToLongBits(value) == doubleToLongBits(((Double) a).value);
    }
    public int hashCode() {
        return hashCode(value);
    }
    public String toString() {
        return Text.of(value);
    }
}
