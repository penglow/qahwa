// Default methods: a class wins over an interface, a more special interface over a wider one, and
// `A.super.m()` chooses one (JLS 8.4.8, 15.12.3).
class InterfaceDefaults {
    interface A { default String m() { return "A"; } }
    interface B extends A { default String m() { return "B" + A.super.m(); } }
    interface C { default String m() { return "C"; } }
    interface D extends A { }
    static class Plain implements A { }
    static class Special implements D, B, A { }
    static class Both implements B, C { public String m() { return B.super.m() + C.super.m(); } }
    static class Base { public String m() { return "Base"; } }
    static class ClassWins extends Base implements A, C { }
    interface Helpers {
        private int twice(int n) { return 2 * n; }
        private static int three() { return 3; }
        static int six() { return 2 * three(); }
        default int four() { return twice(2); }
        int NUMBER = six();
    }
    static class Uses implements Helpers { int all() { return four() + NUMBER; } }

    public static void main(String[] args) {
        A a = new Plain();
        System.out.println(a.m());
        a = new Special();
        System.out.println(a.m());
        System.out.println(new Both().m());
        System.out.println(new ClassWins().m());
        System.out.println(new Uses().all() + Helpers.six());
    }
}
