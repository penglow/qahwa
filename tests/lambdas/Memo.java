import java.util.function.*;

/** Memoization with arrays, for primitive and reference keys. */
class Memo {
    static IntUnaryOperator memoInt(IntUnaryOperator f, int size, int[] calls) {
        int[] values = new int[size];
        boolean[] done = new boolean[size];
        return n -> {
            if (n < 0 || n >= size) return f.applyAsInt(n);
            if (!done[n]) {
                calls[0]++;
                values[n] = f.applyAsInt(n);
                done[n] = true;
            }
            return values[n];
        };
    }
    static <A, B> Function<A, B> memo(A[] keys, B[] vals, boolean[] used, int[] calls, Function<A, B> f) {
        return a -> {
            for (int i = 0; i < used.length; i++) {
                if (used[i] && keys[i].equals(a)) return vals[i];
            }
            calls[0]++;
            B v = f.apply(a);
            for (int i = 0; i < used.length; i++) {
                if (!used[i]) {
                    used[i] = true;
                    keys[i] = a;
                    vals[i] = v;
                    break;
                }
            }
            return v;
        };
    }

    public static void main(String[] args) {
        int[] calls = {0};
        IntUnaryOperator square = memoInt(n -> n * n, 10, calls);
        System.out.println(square.applyAsInt(4) + " " + square.applyAsInt(4) + " " + square.applyAsInt(7)
                + " " + square.applyAsInt(7) + " " + square.applyAsInt(4) + " calls " + calls[0]);
        System.out.println("outside " + square.applyAsInt(12) + " " + square.applyAsInt(12) + " calls " + calls[0]);

        int[] calls2 = {0};
        String[] keys = new String[4];
        String[] vals = new String[4];
        Function<String, String> transform = memo(keys, vals, new boolean[4], calls2, s -> {
            System.out.println("compute " + s);
            return s.length() > 1 ? s.toUpperCase() : null;
        });
        System.out.println(transform.apply("a") + " " + transform.apply("bb") + " " + transform.apply("a")
                + " " + transform.apply("bb") + " " + transform.apply("ccc") + " calls " + calls2[0]);

        int[] calls3 = {0};
        Integer[] fibValues = new Integer[40];
        boolean[] fibDone = new boolean[40];
        @SuppressWarnings("unchecked")
        Function<Integer, Integer>[] fibRef = new Function[1];
        fibRef[0] = n -> {
            if (fibDone[n]) return fibValues[n];
            calls3[0]++;
            int v = n < 2 ? n : fibRef[0].apply(n - 1) + fibRef[0].apply(n - 2);
            fibValues[n] = v;
            fibDone[n] = true;
            return v;
        };
        System.out.println("fib " + fibRef[0].apply(10) + " " + fibRef[0].apply(15)
                + " calls " + calls3[0]);
        int[] calls4 = {0};
        IntUnaryOperator factorial = memoInt(n -> {
            int r = 1;
            for (int i = 2; i <= n; i++) r *= i;
            return r;
        }, 8, calls4);
        System.out.println(factorial.applyAsInt(5) + " " + factorial.applyAsInt(5) + " "
                + factorial.applyAsInt(6) + " calls " + calls4[0]);
    }
}
