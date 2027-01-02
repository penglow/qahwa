/** The lines of failures in loops inside loops, and of the calls that lead there. */
public class NestTrace {
    static int[][] rows = new int[100][];

    static void fail(int kind, int i) {
        if (i < 90) return;
        if (kind == 0) throw new IllegalStateException("made here");
        System.out.println(
            10 / (i - 90));
    }

    static void nest(int kind) {
        int[] few = new int[80];
        String none = null;
        for (int i = 0;
             i < (kind == 5 ? none.length() : 100);
             i++) {
            for (int j = 0; j < 2; j++) {
                fail(kind, i);
                if (kind == 2)
                    few[i]++;
                if (kind == 3 && i == 70)
                    rows[i][j] = 1;
            }
            if (kind == 4)
                new NestTrace(
                    i);
        }
    }

    NestTrace(int n) {
        for (int i = 0; i < 99; i++)
            for (int j = 0; j < 2; j++)
                if (i + n == 130)
                    throw new ArithmeticException("from a constructor");
    }

    static void show(Throwable t) {
        System.out.println(t);
        for (StackTraceElement e : t.getStackTrace())
            System.out.println("    " + e.getMethodName() + " " + e.getLineNumber());
    }

    public static void main(String[] args) {
        for (int kind = 0; kind < 6; kind++) {
            try {
                nest(kind);
            } catch (RuntimeException e) {
                show(e);
            }
        }
        String s = args.length > 5 ? "x" : null;
        for (int i = 0; i < 100; i++)
            for (int j = 0; j < 100; j++)
                if (i * j > 5000)
                    System.out.println(s.length());
    }
}
