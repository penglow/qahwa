public class NativeOverrideAndAbstract {
    static class Base {
        native int compute(int x);
        native String label(String... parts);
        native <T> T id(T x);
    }

    static class Sub extends Base {
        int compute(int x) { return x * 10; }
        int callSuper(int x) { return super.compute(x); }
    }

    enum E {
        A {
            int f() { return 1; }
        },
        B;
        native int f();
    }

    public static void main(String[] args) {
        Sub s = new Sub();
        System.out.println("ov=" + s.compute(3));
        try {
            s.callSuper(3);
        } catch (UnsatisfiedLinkError e) {
            System.out.println("super=" + e.getMessage());
        }
        try {
            s.label("a", "b");
        } catch (UnsatisfiedLinkError e) {
            System.out.println("var=" + e.getMessage());
        }
        try {
            s.id("x");
        } catch (UnsatisfiedLinkError e) {
            System.out.println("gen=" + e.getMessage());
        }
        System.out.println("eA=" + E.A.f());
        try {
            E.B.f();
        } catch (UnsatisfiedLinkError e) {
            System.out.println("eB=" + e.getMessage());
        }
    }
}
