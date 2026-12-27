/** JLS 11.2.2, 14.20: precise rethrow of an effectively final catch parameter. */
class Rethrow {
    static class A extends Exception { A(String m) { super(m); } }
    static class B extends Exception { B(String m) { super(m); } }

    static void onlyAB(int k) throws A, B {
        try {
            if (k == 0) throw new A("a" + k);
            throw new B("b" + k);
        } catch (Exception e) {
            System.out.println("rethrow " + e.getMessage());
            throw e;
        }
    }

    static void three(int k) throws A, B, java.io.IOException {
        try {
            if (k == 0) throw new A("a" + k);
            if (k == 1) throw new B("b" + k);
            if (k == 2) throw new java.io.IOException("io" + k);
            throw new IllegalStateException("rt" + k);
        } catch (Exception e) {
            System.out.println("three " + e.getClass().getSimpleName());
            throw e;
        }
    }

    static RuntimeException wrap(int k) {
        try {
            three(k);
            return null;
        } catch (Exception e) {
            RuntimeException w = new IllegalStateException("wrapped-" + k, e);
            return w;
        }
    }

    static void catchWrapThrow(int k) {
        try {
            onlyAB(k);
        } catch (A | B e) {
            throw new RuntimeException("outer", e);
        }
    }

    static void multiRethrow(int k) throws A, B {
        try {
            if (k == 0) throw new A("ma");
            throw new B("mb");
        } catch (A | B e) {
            System.out.println("multi " + e.getMessage());
            throw e;
        }
    }

    public static void main(String[] args) {
        for (int k = 0; k < 2; k++) {
            try {
                onlyAB(k);
            } catch (A e) {
                System.out.println("main A " + e.getMessage());
            } catch (B e) {
                System.out.println("main B " + e.getMessage());
            }
        }
        for (int k = 0; k < 4; k++) {
            try {
                three(k);
            } catch (A e) {
                System.out.println("main3 A " + e.getMessage());
            } catch (B e) {
                System.out.println("main3 B " + e.getMessage());
            } catch (java.io.IOException e) {
                System.out.println("main3 IO " + e.getMessage());
            } catch (RuntimeException e) {
                System.out.println("main3 RT " + e.getMessage());
            }
        }
        for (int k = 0; k < 4; k++) {
            RuntimeException w = wrap(k);
            System.out.println("wrap " + k + " " + w.getMessage() + " cause=" + w.getCause().getClass().getSimpleName());
        }
        for (int k = 0; k < 2; k++) {
            try {
                catchWrapThrow(k);
            } catch (RuntimeException e) {
                System.out.println("caughtWrap " + e.getMessage() + " cause=" + e.getCause().getMessage());
            }
        }
        for (int k = 0; k < 2; k++) {
            try {
                multiRethrow(k);
            } catch (A e) {
                System.out.println("multiMain A " + e.getMessage());
            } catch (B e) {
                System.out.println("multiMain B " + e.getMessage());
            }
        }
    }
}
