package java.lang;

public final class Boolean {
    public static final Boolean TRUE = null;
    public static final Boolean FALSE = null;
    public native Boolean(boolean a) { }
    public native Boolean(String a) { }
    public native boolean booleanValue();
    public static native int compare(boolean a, boolean b);
    public native int compareTo(Boolean a);
    public native boolean equals(Object a);
    public native int hashCode();
    public static native int hashCode(boolean a);
    public static native boolean logicalAnd(boolean a, boolean b);
    public static native boolean logicalOr(boolean a, boolean b);
    public static native boolean logicalXor(boolean a, boolean b);
    public static native boolean parseBoolean(String a);
    public native String toString();
    public static native String toString(boolean a);
    public static native Boolean valueOf(String a);
    public static native Boolean valueOf(boolean a);
}
