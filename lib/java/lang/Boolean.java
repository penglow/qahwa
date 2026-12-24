package java.lang;

public final class Boolean {
    public static final Boolean TRUE = null;
    public static final Boolean FALSE = null;
    public native Boolean(boolean a) { }
    public native Boolean(String a) { }
    public native boolean booleanValue();
    public static int compare(boolean a, boolean b) {
        return a == b ? 0 : a ? 1 : -1;
    }
    public native int compareTo(Boolean a);
    public native boolean equals(Object a);
    public native int hashCode();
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
    public native String toString();
    public static String toString(boolean a) {
        return Text.of(a);
    }
    public static native Boolean valueOf(String a);
    public static native Boolean valueOf(boolean a);
}
