package java.lang;

public final class Boolean implements java.io.Serializable, Comparable<Boolean>, java.lang.constant.Constable { //@60
    public static final Boolean TRUE = new Boolean(true);
    public static final Boolean FALSE = new Boolean(false);
    public static int compare(boolean a, boolean b) {
        return a == b ? 0 : a ? 1 : -1;
    }
    public static int hashCode(boolean a) {
        return a ? 1231 : 1237;
    }
    public static boolean logicalAnd(boolean a, boolean b) {
        return a & b;
    }
    public static boolean logicalOr(boolean a, boolean b) {
        return a | b;
    }
    public static boolean logicalXor(boolean a, boolean b) {
        return a ^ b;
    }
    public static boolean parseBoolean(String a) {
        return "true".equalsIgnoreCase(a);
    }
    public static String toString(boolean a) {
        return Text.of(a);
    }
    private final boolean value;
    public Boolean(boolean a) {
        value = a;
    }
    public Boolean(String a) {
        value = parseBoolean(a);
    }
    public static Boolean valueOf(String a) {
        return valueOf(parseBoolean(a));
    }
    public static Boolean valueOf(boolean a) {
        return a ? TRUE : FALSE;
    }
    public boolean booleanValue() {
        return value;
    }
    public int compareTo(Boolean b) {
        return compare(value, b.value); //@294
    }
    public boolean equals(Object a) {
        return a instanceof Boolean && value == ((Boolean) a).value;
    }
    public int hashCode() {
        return hashCode(value);
    }
    public String toString() {
        return Text.of(value);
    }
}
