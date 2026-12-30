/** JLS 4.2.2, 4.2.4, 5.1.8, 15.15.4, 15.17, 15.18.2: integer and floating-point operators and exceptions. */
class Arithmetic {
    static void caught(String label, Throwable t) {
        System.out.println(label + ": " + t.getClass().getSimpleName());
    }

    // jls: 4.2.2-400-A
    static void integerUnboxingNull() {
        Integer a = null;
        try { int x = a + 1; System.out.println(x); } catch (Exception e) { caught("add", e); }
        try { int x = a & 1; System.out.println(x); } catch (Exception e) { caught("and", e); }
        try { int x = a >> 1; System.out.println(x); } catch (Exception e) { caught("shift", e); }
        try { int x = -a; System.out.println(x); } catch (Exception e) { caught("negate", e); }
    }

    // jls: 4.2.2-400-B
    static void integerZeroDivisor() {
        int zero = 0;
        try { int x = 5 / zero; System.out.println(x); } catch (Exception e) { caught("divide", e); }
        try { int x = 5 % zero; System.out.println(x); } catch (Exception e) { caught("remainder", e); }
        long lzero = 0L;
        try { long x = 5L / lzero; System.out.println(x); } catch (Exception e) { caught("long divide", e); }
        try { long x = 5L % lzero; System.out.println(x); } catch (Exception e) { caught("long remainder", e); }
    }

    // jls: 4.2.4-400-A
    static void floatingUnboxingNull() {
        Double d = null;
        Float f = null;
        try { double x = d + 1.0; System.out.println(x); } catch (Exception e) { caught("double add", e); }
        try { float x = f * 2.0f; System.out.println(x); } catch (Exception e) { caught("float multiply", e); }
    }

    // jls: 5.1.8-200-I
    static void unboxingNull() {
        Integer i = null;
        Double d = null;
        Boolean b = null;
        try { int x = i; System.out.println(x); } catch (Exception e) { caught("int", e); }
        try { double x = d; System.out.println(x); } catch (Exception e) { caught("double", e); }
        try { boolean x = b; System.out.println(x); } catch (Exception e) { caught("boolean", e); }
    }

    // jls: 15.6-200-H
    static void operatorZeroDivisor() {
        int zero = 0;
        try { int x = 7 / zero; System.out.println(x); } catch (Exception e) { caught("div", e); }
        try { int x = 7 % zero; System.out.println(x); } catch (Exception e) { caught("rem", e); }
    }

    // jls: 15.15.4-210#3
    static void unaryMinusOverflow() {
        int min = Integer.MIN_VALUE;
        long lmin = Long.MIN_VALUE;
        try {
            System.out.println("int: " + (-min == min) + ", long: " + (-lmin == lmin));
        } catch (Exception e) { caught("unexpected", e); }
    }

    // jls: 15.17.1-400
    static void multiplicationNeverThrows() {
        int big = Integer.MAX_VALUE;
        double d = Double.MAX_VALUE;
        try {
            int a = big * big;
            double b = d * 10;
            System.out.println("int: " + a + ", double infinite: " + Double.isInfinite(b));
        } catch (Exception e) { caught("unexpected", e); }
    }

    // jls: 15.17.2-210#2
    static void integerDivisionOverflow() {
        int min = Integer.MIN_VALUE;
        long lmin = Long.MIN_VALUE;
        try {
            System.out.println("int: " + (min / -1 == min) + ", long: " + (lmin / -1L == lmin));
        } catch (Exception e) { caught("unexpected", e); }
    }

    // jls: 15.17.2-210#3
    static void integerDivisionZero() {
        int zero = 0;
        long lzero = 0L;
        try { int x = 10 / zero; System.out.println(x); } catch (Exception e) { caught("int", e); }
        try { long x = 10L / lzero; System.out.println(x); } catch (Exception e) { caught("long", e); }
    }

    // jls: 15.17.2-400
    static void floatingDivisionNeverThrows() {
        try {
            System.out.println(1.0 / 0.0 + " " + (-1.0 / 0.0) + " " + (0.0 / 0.0) + " " + (1.0f / 0.0f));
        } catch (Exception e) { caught("unexpected", e); }
    }

    // jls: 15.17.3-230
    static void integerRemainderZero() {
        int zero = 0;
        long lzero = 0L;
        try { int x = 10 % zero; System.out.println(x); } catch (Exception e) { caught("int", e); }
        try { long x = 10L % lzero; System.out.println(x); } catch (Exception e) { caught("long", e); }
    }

    // jls: 15.17.3-400#1
    static void floatingRemainderZero() {
        try {
            System.out.println(5.0 % 0.0 + " " + (5.0f % 0.0f) + " " + (5.5 % 2.0));
        } catch (Exception e) { caught("unexpected", e); }
    }

    // jls: 15.18.2-700
    static void additionNeverThrows() {
        int max = Integer.MAX_VALUE;
        double d = Double.MAX_VALUE;
        try {
            int a = max + 1;
            double b = d + d;
            System.out.println("int: " + a + ", double infinite: " + Double.isInfinite(b));
        } catch (Exception e) { caught("unexpected", e); }
    }

    public static void main(String[] args) {
        integerUnboxingNull();
        integerZeroDivisor();
        floatingUnboxingNull();
        unboxingNull();
        operatorZeroDivisor();
        unaryMinusOverflow();
        multiplicationNeverThrows();
        integerDivisionOverflow();
        integerDivisionZero();
        floatingDivisionNeverThrows();
        integerRemainderZero();
        floatingRemainderZero();
        additionNeverThrows();
    }
}
