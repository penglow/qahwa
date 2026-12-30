// JLS 11.2.3, 14.20, 14.21: multi-catch and precise rethrow.
class CatchMulti {
    static class A extends Exception { String onlyA() { return "A"; } }
    static class B extends Exception { String onlyB() { return "B"; } }
    static class SubA extends A { }
    static void f(int k) throws A, B {
        try {
            if (k == 0) throw new A();
            if (k == 1) throw new B();
            if (k == 2) throw new SubA();
            System.out.println("none");
        } catch (A | B e) {
            System.out.println("caught " + e.getClass().getSimpleName());
            throw e;
        }
    }
    static String g() throws java.io.IOException {
        try {
            if (System.nanoTime() < 0) throw new java.io.IOException("x");
            return "ok";
        } catch (java.io.IOException | IllegalArgumentException e) {
            System.out.println(e.getClass().getSimpleName());
            throw e;
        }
    }
    static void h() {
        try {
            if (System.nanoTime() < 0) throw new A();
        } catch (A | RuntimeException e) {
            System.out.println("u " + e.getClass().getSimpleName());
        }
    }
    public static void main(String[] args) throws Exception {
        for (int k = 0; k < 4; k++) {
            try { f(k); }
            catch (A e) { System.out.println("outer A"); }
            catch (B e) { System.out.println("outer B"); }
        }
        System.out.println(g());
        h();
    }
}
