class FieldLines {
    static class A { int
        a = 1 / 0; }
    static class B { private
        final
        int b = 1 / 0; }
    static class C { int c = 1,
        d = 1 / 0; }
    static class D { int
        c
        =
        1 / 0; }
    static class E { @Deprecated
        int c = 1 / 0; }
    static class F { int
        c[] = { 1,
        1 / 0 }; }
    static class G { static int
        c = 1 / 0; }
    static class H { java.util
        .List<String> c = null; java.lang
        .Integer d = 1 / 0; }
    static class I { int
        c = 1 + (new int[1])
        [2]; }
    static class J { FieldLines.A
        c = new
        A(); }
    static void show(Throwable e) {
        System.out.println(e);
        for (StackTraceElement x : e.getStackTrace()) if (!x.getClassName().startsWith("java.")) System.out.println("  " + x);
        if (e.getCause() != null) show(e.getCause());
    }
    public static void main(String[] args) {
        for (int i = 0; i < 10; i++) {
            try {
                switch (i) {
                    case 0 -> new A();
                    case 1 -> new B();
                    case 2 -> new C();
                    case 3 -> new D();
                    case 4 -> new E();
                    case 5 -> new F();
                    case 6 -> new G();
                    case 7 -> new H();
                    case 8 -> new I();
                    case 9 -> new J();
                }
            } catch (Throwable e) { show(e); }
        }
        class L { int
            z = 1 / 0; }
        try { new L(); } catch (RuntimeException e) { show(e); }
        int
            loc = 1 / Integer.parseInt("1"),
            loc2 = 1 / Integer.parseInt("0");
    }
}
