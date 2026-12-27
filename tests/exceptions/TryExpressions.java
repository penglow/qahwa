/** JLS 15.6, 15.7: an exception in the middle of an expression; side effects before it stay, the rest does not run. */
class TryExpressions {
    static int[] arr = {10, 20, 30};
    static int indexCalls = 0;

    static int idx(int v) {
        System.out.println("idx(" + v + ")");
        indexCalls++;
        return v;
    }
    static int val(int v) {
        System.out.println("val(" + v + ")");
        return v;
    }
    static int fail(String tag) {
        System.out.println("fail(" + tag + ")");
        throw new IllegalStateException(tag);
    }
    static int ok(String tag, int v) {
        System.out.println("ok(" + tag + ")");
        return v;
    }
    static int use(String tag, int a, int b, int c) {
        System.out.println("use(" + tag + "," + a + "," + b + "," + c + ")");
        return a + b + c;
    }

    public static void main(String[] args) {
        int[] a = {1, 2, 3};
        try {
            a[idx(1)] = fail("arr-rhs");
        } catch (IllegalStateException e) {
            System.out.println("caught " + e.getMessage() + " a=" + a[0] + "," + a[1] + "," + a[2] + " calls=" + indexCalls);
        }
        try {
            a[idx(1)] = ok("arr-ok", 7);
        } catch (IllegalStateException e) {
            System.out.println("no");
        }
        System.out.println("a=" + a[0] + "," + a[1] + "," + a[2]);
        try {
            a[fail("idx")] = ok("never", 9);
        } catch (IllegalStateException e) {
            System.out.println("idx fail " + e.getMessage() + " a[1]=" + a[1]);
        }
        System.out.println("indexCalls=" + indexCalls);

        int x = 5;
        try {
            x += fail("plus");
        } catch (IllegalStateException e) {
            System.out.println("x after throw=" + x);
        }
        x += ok("plus2", 3);
        System.out.println("x=" + x);
        try {
            a[idx(0)] += fail("arr-plus");
        } catch (IllegalStateException e) {
            System.out.println("a[0] after throw=" + a[0]);
        }
        a[idx(2)] += ok("arr-plus2", 5);
        System.out.println("a=" + a[0] + "," + a[1] + "," + a[2]);

        String s = "s";
        try {
            s = s + ok("strL", 1) + fail("strR");
        } catch (IllegalStateException e) {
            System.out.println("s unchanged=" + s);
        }
        try {
            System.out.println("concat " + ok("concatL", 2) + val(3) + fail("concatR") + val(4));
        } catch (IllegalStateException e) {
            System.out.println("concat threw " + e.getMessage());
        }

        try {
            use("args", ok("arg1", 1), fail("arg2"), ok("never", 2));
        } catch (IllegalStateException e) {
            System.out.println("call not made " + e.getMessage());
        }
        System.out.println("use ok=" + use("ok", val(1), val(2), val(3)));

        int y = 1;
        try {
            y = (y = 5) + fail("rhs");
        } catch (IllegalStateException e) {
            System.out.println("y=" + y);
        }
        y = (y = 6) + ok("rhs2", 2);
        System.out.println("y=" + y);

        try {
            use("nested", ok("n1", 1), ok("n2", fail("inner")), ok("n3", 3));
        } catch (IllegalStateException e) {
            System.out.println("nested caught " + e.getMessage());
        }

        arr = new int[]{100, 200, 300};
        try {
            arr[idx(0)] = ok("f1", 5) / 0;
        } catch (ArithmeticException e) {
            System.out.println("div " + e.getMessage() + " arr0=" + arr[0]);
        }
        int p = 4;
        try {
            p = p + fail("p");
        } catch (IllegalStateException e) {
            System.out.println("p=" + p);
        }
        int q = 0;
        try {
            int r = (++q > 0) ? fail("ternary") : 0;
            System.out.println("never " + r);
        } catch (IllegalStateException e) {
            System.out.println("q=" + q + " msg=" + e.getMessage());
        }
        int[] empty = new int[0];
        int c = 0;
        try {
            int v = empty[idx(0) + c++];
            System.out.println("never " + v);
        } catch (ArrayIndexOutOfBoundsException e) {
            System.out.println("oob c=" + c + " msg=" + e.getMessage());
        }
    }
}
