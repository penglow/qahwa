/** JLS 14.18, 15.6, 15.25: throw with conditional expressions, as method end, in switch expressions and arrow cases. */
class ThrowConditional {
    static class A extends RuntimeException { A() { super("A"); } }
    static class B extends RuntimeException { B() { super("B"); } }
    static class Wide extends Exception { Wide(String m) { super(m); } }

    static int endsWithThrow(boolean b) {
        throw b ? new A() : new B();
    }
    static long endsWithThrowChecked(boolean b) throws Wide {
        throw b ? new Wide("wide-true") : new Wide("wide-false");
    }
    static String throwSwitchExpr(int k) {
        throw switch (k) {
            case 0 -> new A();
            case 1 -> new B();
            default -> new IllegalStateException("S" + k);
        };
    }
    static int switchExpr(int k) {
        return switch (k) {
            case 0 -> 100;
            case 1 -> throw new A();
            case 2 -> throw new B();
            default -> {
                if (k == 3) throw new IllegalStateException("D" + k);
                yield k * 2;
            }
        };
    }
    static void arrowStmt(int k) {
        switch (k) {
            case 0 -> System.out.println("zero");
            case 1 -> throw new A();
            case 2 -> throw new B();
            default -> {
                System.out.println("default " + k);
                if (k == 3) throw new IllegalStateException("arrow" + k);
                System.out.println("default end " + k);
            }
        }
    }
    static int throwTernaryInExpr(boolean b) {
        int r = b ? failA() : failB();
        return r;
    }
    static int failA() { throw new A(); }
    static int failB() { throw new B(); }
    static int pick(boolean b) {
        if (b) throw new A();
        return 7;
    }

    public static void main(String[] args) {
        for (int i = 0; i < 2; i++) {
            boolean b = i == 0;
            try {
                endsWithThrow(b);
            } catch (RuntimeException e) {
                System.out.println("end " + b + " " + e.getClass().getSimpleName() + " " + e.getMessage());
            }
            try {
                endsWithThrowChecked(b);
            } catch (Wide e) {
                System.out.println("wide " + b + " " + e.getMessage());
            }
        }
        for (int k = 0; k < 4; k++) {
            try {
                throwSwitchExpr(k);
            } catch (RuntimeException e) {
                System.out.println("tse " + k + " " + e.getClass().getSimpleName() + " " + e.getMessage());
            }
            try {
                System.out.println("se " + k + " = " + switchExpr(k));
            } catch (RuntimeException e) {
                System.out.println("se " + k + " threw " + e.getClass().getSimpleName() + " " + e.getMessage());
            }
            try {
                arrowStmt(k);
                System.out.println("arrow " + k + " done");
            } catch (RuntimeException e) {
                System.out.println("arrow " + k + " threw " + e.getClass().getSimpleName());
            }
        }
        try {
            throwTernaryInExpr(true);
        } catch (A e) {
            System.out.println("ternary A");
        }
        try {
            throwTernaryInExpr(false);
        } catch (B e) {
            System.out.println("ternary B");
        }
        try {
            System.out.println("arg=" + pick(args.length == 0));
        } catch (RuntimeException e) {
            System.out.println("arg threw " + e.getMessage());
        }
        try {
            throw (args.length > 0) ? new A() : new B();
        } catch (RuntimeException e) {
            System.out.println("common " + e.getMessage());
        }
        for (int k = 0; k < 3; k++) {
            try {
                throw k == 0 ? new A() : (k == 1 ? new B() : new IllegalStateException("k2"));
            } catch (RuntimeException e) {
                System.out.println("nested " + k + " " + e.getMessage());
            }
        }
    }
}
