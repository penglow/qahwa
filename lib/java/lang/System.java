package java.lang;

public final class System {
    private System() { }
    public static final PrintStream out = new PrintStream(1);
    public static final PrintStream err = new PrintStream(2);
    public static final InputStream in = new Input();
    public static void arraycopy(Object a, int b, Object c, int d, int e) {
        Copy.copy(a, b, c, d, e);
    }
    public static long currentTimeMillis() {
        return (long) Mem.clock(0);
    }
    public static void exit(int a) {
        Out.flush();
        Mem.exit(a);
    }
    public static void gc() {
    }
    public static int identityHashCode(Object a) {
        return a == null ? 0 : identity(a);
    }
    // Apart from the method above, because a program without that can have smaller objects: see `Linker::pack`.
    static int identity(Object a) {
        int h = Mem.hash(a);
        if (h == 0) {
            // Marsaglia's xorshift; it never gives 0. Java's numbers are not known in advance either.
            seed ^= seed << 13;
            seed ^= seed >>> 17;
            seed ^= seed << 5;
            h = seed & 0x7FFFFFFF;
            Mem.hash(a, h);
        }
        return h;
    }
    static int seed = 0x2F6E2B1;
    public static String lineSeparator() {
        return "\n";
    }
    public static long nanoTime() {
        return (long) Mem.clock(1);
    }
}
