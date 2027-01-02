import java.util.*;
import java.util.stream.*;

/** Streams of boxes whose lambdas only count: whether there are objects must not show. */
public class Unboxed {
    static int calls;
    static int next() { return ++calls; }
    static int zero = 0;
    static Integer kept;
    static boolean same(Integer a, Integer b) { return a == b; }
    static String kind(int x) { return "int"; }
    static String kind(long x) { return "long"; }
    static String kind(Object x) { return "object"; }

    static void fail(String name, Runnable r) {
        try {
            r.run();
            System.out.println(name + " ends");
        } catch (RuntimeException e) {
            System.out.println(name + " " + e);
            for (StackTraceElement s : e.getStackTrace())
                if (s.getClassName().startsWith("Unboxed") && !s.getMethodName().equals("fail")) System.out.println("  " + s);
        }
    }
    public static void main(String[] args) {
        // Chains that need no box.
        System.out.println(IntStream.range(0, 1000).boxed().filter(x -> x % 3 == 0).map(x -> x * 2).mapToLong(x -> x).sum());
        System.out.println(IntStream.rangeClosed(-5, 300).boxed().map(x -> x * 1_000_000_007L).filter(x -> (x & 1) == 1).mapToInt(x -> (int) (x >>> 7)).max());
        System.out.println(LongStream.range(0, 40).boxed().map(x -> x / 4.0).filter(x -> x > 2 && x != 3.5).mapToDouble(x -> -x).sum());
        System.out.println(DoubleStream.of(1.5, -0.0, 0.0, Double.NaN, 1e300).boxed().map(x -> x * x).mapToLong(x -> x > 1 ? 1 : x == 0 ? 2 : 3).sum());
        System.out.println(DoubleStream.of(-0.0, 0.0, Double.NaN).boxed().filter(x -> x == x).mapToDouble(x -> 1 / x).boxed().toList());
        System.out.println(IntStream.of(200, 300).boxed().map((Integer x) -> x + 1).map(x -> "<" + (x - 1) + ">").collect(Collectors.joining()));
        System.out.println(IntStream.range(0, 9).boxed().takeWhile(x -> x < 7).dropWhile(x -> x < 2).filter(x -> -x < ~2).anyMatch(x -> x == 6));
        System.out.println(IntStream.range(0, 9).boxed().allMatch(x -> x < 8) + " " + IntStream.empty().boxed().noneMatch(x -> x < 8));
        int add = args.length + 7;
        long times = 3;
        StringBuilder out = new StringBuilder();
        IntStream.range(0, 4).boxed().map(x -> x * times + add).forEach(x -> out.append(x + 1).append(next()).append(' '));
        System.out.println(out);
        System.out.println(IntStream.range(0, 3).boxed().flatMap(a -> IntStream.range(0, 3).boxed().map(b -> a * 10 + b)).map(x -> x + 1).toList());

        // The order of the calls.
        StringBuilder order = new StringBuilder();
        System.out.println(IntStream.range(0, 50).peek(x -> order.append(x).append(',')).boxed().filter(x -> x % 2 == 1).map(x -> x + next() * 0).anyMatch(x -> x > 4) + " " + order + calls);

        // Objects that show.
        System.out.println(IntStream.of(1000, 1000).boxed().filter(x -> same(x, x)).mapToInt(x -> x).sum());
        System.out.println(IntStream.of(1000, 7).boxed().filter(x -> { Integer y = x; return y == x; }).mapToInt(x -> x).sum());
        System.out.println(IntStream.of(5000, 5000).boxed().filter(x -> { boolean is = x == kept; kept = x; return !is; }).mapToInt(x -> x).sum());
        System.out.println(IntStream.of(1, 2).boxed().map(x -> kind(x)).toList() + " " + IntStream.of(1).boxed().map(x -> kind((int) x)).toList());
        System.out.println(IntStream.of(1, 2).boxed().map(x -> (Object) (x + 1)).map(x -> x.getClass().getSimpleName()).toList());
        System.out.println(IntStream.of(1, 2).boxed().<Number>map(x -> x + 1).map(x -> x.doubleValue()).toList());
        System.out.println(IntStream.of(65, 66).boxed().map(x -> (char) (x + 1)).map(x -> x + "!").toList());
        System.out.println(IntStream.of(3, 4).boxed().map(x -> x > 3).map(x -> !x).toList());
        System.out.println(IntStream.of(3, 4).boxed().map(x -> x > 3 ? null : x).map(x -> x == null).toList());
        System.out.println(IntStream.of(3, 4).boxed().mapToInt(x -> x.hashCode() + x.compareTo(3)).sum());
        System.out.println(IntStream.of(3, 4).boxed().mapToInt(x -> x++ + x).sum());
        IntStream.of(128, 129).boxed().filter(x -> x > 1).forEach(x -> System.out.print(x + " " + (x == 128) + " "));
        System.out.println();

        // What goes wrong.
        fail("divide", () -> System.out.println(IntStream.range(0, 3)
            .boxed()
            .filter(x -> x >= 0)
            .map(x -> 5 / x)
            .mapToInt(x -> x)
            .sum()));
        fail("in filter", () -> System.out.println(IntStream.range(0, 3).boxed()
            .filter(x ->
                x % zero == 1)
            .mapToInt(x -> x).sum()));
        fail("null", () -> System.out.println(Stream.of(1, 2, null).filter(x -> x > 1).mapToInt(x -> x).sum()));
        fail("null source", () -> {
            IntStream none = null;
            System.out.println(none.boxed().mapToInt(x -> x + 1).sum());
        });
        fail("used", () -> {
            IntStream s = IntStream.range(0, 3);
            s.sum();
            System.out.println(s
                .boxed()
                .mapToInt(x -> x + 1).sum());
        });
        fail("used twice", () -> {
            IntStream s = IntStream.range(0, 3).filter(x -> x > 1);
            System.out.println(s.map(x -> x).boxed().mapToInt(x -> x + 1).sum());
            System.out.println(s.map(x -> x)
                .boxed().mapToInt(x -> x + 1).sum());
        });
        boolean[] closed = new boolean[1];
        try (IntStream s = IntStream.range(0, 3).onClose(() -> closed[0] = true)) {
            System.out.println(s.sequential().boxed().filter(x -> x > 0).mapToInt(x -> x).sum());
        }
        System.out.println(closed[0]);
    }
}
