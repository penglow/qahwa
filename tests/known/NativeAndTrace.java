public class NativeAndTrace {
    static native int staticNative(int a, String b);
    native double instNative(long[] arr, Object o);
    static native void voidNative();
    static native String noArgNative();

    static void run(String label, Runnable r) {
        try {
            r.run();
            System.out.println(label + ": ok");
        } catch (UnsatisfiedLinkError e) {
            System.out.println(label + ": " + e.getClass().getName() + " | " + e.getMessage());
            StackTraceElement top = e.getStackTrace()[0];
            System.out.println("  top=" + top.getClassName() + "." + top.getMethodName());
        }
    }

    public static void main(String[] args) {
        run("staticNative", () -> staticNative(1, "x"));
        run("instNative", () -> new NativeAndTrace().instNative(new long[0], null));
        run("voidNative", NativeAndTrace::voidNative);
        run("noArgNative", NativeAndTrace::noArgNative);
        UnsatisfiedLinkError u1 = new UnsatisfiedLinkError();
        UnsatisfiedLinkError u2 = new UnsatisfiedLinkError("custom");
        System.out.println("u1=" + u1.getMessage() + " u2=" + u2.getMessage() + " isLink=" + (u1 instanceof LinkageError));
    }
}
