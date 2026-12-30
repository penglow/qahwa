public class NativeMethods {
    static native void s();
    static native int add(int a, long b, String c);
    native long inst(String s);
    static native <T> T gen(T x);
    static synchronized native int both();
    static class Inner {
        static native Object make(Object[] a, int[][] b);
        native void run();
    }
    static class Base {
        static { System.out.println("Base init"); }
        static native void b();
    }
    static class Sub extends Base {
        static { System.out.println("Sub init"); }
        static native void s2();
    }
    public static void main(String[] args) {
        try { s(); } catch (UnsatisfiedLinkError e) { System.out.println(e.getMessage()); }
        try { add(1, 2L, "x"); } catch (UnsatisfiedLinkError e) { System.out.println(e.getMessage()); }
        try { new NativeMethods().inst("y"); } catch (UnsatisfiedLinkError e) { System.out.println(e.getMessage()); }
        try { gen("z"); } catch (UnsatisfiedLinkError e) { System.out.println(e.getMessage()); }
        try { both(); } catch (UnsatisfiedLinkError e) { System.out.println(e.getMessage()); }
        try { Inner.make(null, null); } catch (UnsatisfiedLinkError e) { System.out.println(e.getMessage()); }
        try { new Inner().run(); } catch (UnsatisfiedLinkError e) { System.out.println(e.getMessage()); }
        try { Base.b(); } catch (UnsatisfiedLinkError e) { System.out.println(e.getMessage()); }
        try { Sub.s2(); } catch (UnsatisfiedLinkError e) { System.out.println(e.getMessage()); }
        NativeMethods n = new NativeMethods();
        try { n.inst("q"); } catch (UnsatisfiedLinkError e) { System.out.println(e instanceof LinkageError); System.out.println(e.getCause() == null); }
        System.out.println("done");
    }
}
