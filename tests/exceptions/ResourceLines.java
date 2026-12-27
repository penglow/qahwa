/** The line of the hidden call of `close` for every way out of a `try` with resources. */
class ResourceLines {
    static class C implements AutoCloseable {
        public void close() { throw new IllegalStateException("c"); }
    }
    static C make() { return new C(); }
    static int f(int k) {
        try (
            C a =
                make();
            C b
              = k == 9 ? null : make()
        ) {
            int x = 1;
            if (k == 0) {
                return
                    k;
            }
            if (k == 1) throw
                new RuntimeException("body");
            while (true) {
                x++;
                if (x > 3)
                    break;
            }
            if (k == 2) System.out.println(
                "last");
        }
        return 3;
    }
    static int g(int k) {
        C c = make();
        for (int i = 0; i < 2; i++)
        try
          (c;
             C d = new C()) {
            if (k == 0)
                break;
            if (k == 1)
                continue;
            if (k == 2) throw new RuntimeException("g");
        }
        catch (ArithmeticException e) {
            k = 1;
        }
        finally {
            System.out.println("fin");
        }
        return 3;
    }
    static void h(int k) {
        try (C c = new C()) { }
    }
    static void i(int k) {
        try (C c = k == 0
             ? null
             : new C()) {
        }
    }
    static class N implements AutoCloseable {
        N in;
        public void close() throws Exception { }
    }
    static final C field = new C();
    static void j(int k) throws Exception {

        try (ResourceLines.field) {

            if (k == 2) throw new Exception("j");
            System.out.println("j");
        }
    }
    static void l(int k) throws Exception {
        try (C c = new C()) {
            if (k == 1) return;
            throw new Exception("l");
        }
    }
    static void m(int k) throws Exception {
        try (C c = new C()) {
            for (;;) { if (k++ > 5)
               break; }
            }
    }
    static void n(int k) throws Exception {
        try (C c = new C()) {
            if (k == 1) {
                System.out.println();
            } else {
                System.out.println();
            }
            }
    }
    static void show(Throwable t) {
        for (Throwable x = t; x != null; x = x.getSuppressed().length > 0 ? x.getSuppressed()[0] : null) x.printStackTrace(System.out);
    }
    public static void main(String[] args) {
        for (int k = 0; k < 4; k++) {
            System.out.println("k " + k);
            try { f(k); } catch (Throwable t) { t.printStackTrace(System.out); }
            try { g(k); } catch (Throwable t) { t.printStackTrace(System.out); }
            try { h(k); } catch (Throwable t) { t.printStackTrace(System.out); }
            try { i(k); } catch (Throwable t) { t.printStackTrace(System.out); }
            try { j(k); } catch (Throwable t) { t.printStackTrace(System.out); }
            try { l(k); } catch (Throwable t) { t.printStackTrace(System.out); }
            try { m(k); } catch (Throwable t) { t.printStackTrace(System.out); }
            try { n(k); } catch (Throwable t) { t.printStackTrace(System.out); }
        }
    }
}
