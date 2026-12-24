package java.lang;

public final class IO {
    private IO() { }
    public static native void print(Object a);
    static native void print(boolean a);
    static native void println(boolean a);
    static native void print(char a);
    static native void println(char a);
    static native void print(int a);
    static native void println(int a);
    static native void print(long a);
    static native void println(long a);
    static native void print(float a);
    static native void println(float a);
    static native void print(double a);
    static native void println(double a);
    public static native void println();
    public static native void println(Object a);
    public static native String readln();
    public static native String readln(String a);
}
