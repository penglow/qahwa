/** JLS 11.1.3, 14.20: StackOverflowError from several shapes of recursion, caught and repeated. */
class StackOverflow {
    static int finallyRuns = 0;

    static int simple(int n) {
        return simple(n + 1) + 1;
    }
    static int ping(int n) {
        return pong(n + 1);
    }
    static int pong(int n) {
        return ping(n + 1);
    }
    static long many(long a, long b, long c, long d, long e, long f, long g, long h, long i) {
        return many(a + 1, b + 2, c + 3, d + 4, e + 5, f + 6, g + 7, h + 8, i + 9) + a + i;
    }
    static int withFinally(int n) {
        try {
            return withFinally(n + 1) + 1;
        } finally {
            finallyRuns++;
        }
    }
    static int withFinallyThrow(int n) {
        try {
            if (n < 0) throw new IllegalStateException("never");
            return withFinallyThrow(n + 1);
        } finally {
            finallyRuns += 2;
        }
    }
    static void check(String name, Runnable r) {
        try {
            r.run();
            System.out.println(name + ": no error");
        } catch (StackOverflowError e) {
            System.out.println(name + ": caught StackOverflowError");
        }
    }
    public static void main(String[] args) {
        check("simple", () -> simple(0));
        check("two-methods", () -> ping(0));
        System.out.println("finallyRuns=" + (finallyRuns > 0));
        finallyRuns = 0;
        check("finally", () -> withFinally(0));
        System.out.println("finallyRuns positive=" + (finallyRuns > 0));
        finallyRuns = 0;
        check("finally-throw", () -> withFinallyThrow(0));
        System.out.println("finallyRuns even positive=" + (finallyRuns > 0 && finallyRuns % 2 == 0));
        check("many-longs", () -> many(1L, 2L, 3L, 4L, 5L, 6L, 7L, 8L, 9L));
        check("again1", () -> simple(5));
        check("again2", () -> ping(5));
        check("again3", () -> withFinally(5));
        System.out.println("done");
    }
}
