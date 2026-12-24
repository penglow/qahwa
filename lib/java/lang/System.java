package java.lang;

public final class System {
    private System() { }
    public static final PrintStream out = null;
    public static final PrintStream err = null;
    public static native void arraycopy(Object a, int b, Object c, int d, int e);
    public static native long currentTimeMillis();
    public static native void exit(int a);
    public static native int identityHashCode(Object a);
    public static native String lineSeparator();
    public static native long nanoTime();
}
