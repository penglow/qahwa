/** JLS 14.20.1, 15.12.2: multi-catch alternatives, lub type, overloads with the catch parameter. */
class MultiCatch {
    static class A extends Exception { A(String m) { super(m); } int code() { return 1; } }
    static class B extends Exception { B(String m) { super(m); } int code() { return 2; } }
    static class C extends A { C() { super("c"); } }
    static class D extends RuntimeException { D(String m) { super(m); } }
    static class E extends RuntimeException { E(String m) { super(m); } }

    static String pick(Throwable t) { return "Throwable"; }
    static String pick(Exception e) { return "Exception"; }
    static String pick(RuntimeException e) { return "RuntimeException"; }
    static String pick(A e) { return "A"; }

    static void throwAB(int k) throws A, B {
        if (k == 0) throw new A("a");
        if (k == 1) throw new B("b");
        if (k == 2) throw new C();
        throw new B("fallback");
    }

    public static void main(String[] args) {
        for (int i = 0; i < 6; i++) {
            try {
                if (i == 0) throw new A("a");
                if (i == 1) throw new B("b");
                if (i == 2) throw new C();
                if (i == 3) throw new D("d");
                if (i == 4) throw new E("e");
                throw new RuntimeException("r");
            } catch (A | B e) {
                System.out.println("AB " + e.getClass().getSimpleName() + " " + e.getMessage() + " " + e.getLocalizedMessage());
            } catch (D | E e) {
                System.out.println("DE " + e.getClass().getSimpleName() + " " + e.getMessage() + " " + pick(e));
            } catch (RuntimeException e) {
                System.out.println("R " + e.getMessage());
            }
        }
        try {
            throwAB(1);
        } catch (A | B e) {
            Exception asSuper = e;
            Throwable asThrowable = e;
            System.out.println("pick " + pick(e) + " " + pick((A) new A("aa")) + " " + (asSuper == asThrowable));
            System.out.println("msg " + e.getMessage() + " " + e.getCause());
        }
        try {
            throwAB(2);
        } catch (final A | B e) {
            System.out.println("final " + e.getClass().getSimpleName() + " " + e.getMessage());
        }
        try {
            try {
                throwAB(0);
            } catch (A | B e) {
                System.out.println("rethrow " + e.getMessage());
                throw e;
            }
        } catch (Exception e) {
            System.out.println("outer " + e.getClass().getSimpleName());
        }
        for (int i = 3; i < 5; i++) {
            try {
                if (i == 3) throw new D("dd");
                throw new E("ee");
            } catch (D | E e) {
                RuntimeException r = e;
                System.out.println("lub " + r.getMessage());
            }
        }
    }
}
