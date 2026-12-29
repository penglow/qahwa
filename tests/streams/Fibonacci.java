import java.util.*;
import java.util.stream.*;

/** Fibonacci numbers with Stream.iterate and takeWhile. */
class Fibonacci {
    static long[] next(long[] pair) {
        return new long[]{pair[1], pair[0] + pair[1]};
    }

    static long fib(int n) {
        if (n < 2) return n;
        long a = 0;
        long b = 1;
        for (int i = 2; i <= n; i++) {
            long c = a + b;
            a = b;
            b = c;
        }
        return b;
    }

    public static void main(String[] args) {
        List<Long> first = Stream.iterate(new long[]{0, 1}, Fibonacci::next)
                .limit(15)
                .map(p -> p[0])
                .collect(Collectors.toList());
        System.out.println("first " + first);
        List<Long> under100 = Stream.iterate(new long[]{0, 1}, Fibonacci::next)
                .map(p -> p[0])
                .takeWhile(x -> x < 100)
                .collect(Collectors.toList());
        System.out.println("under 100 " + under100);
        long evenSum = Stream.iterate(new long[]{0, 1}, Fibonacci::next)
                .limit(20)
                .map(p -> p[0])
                .filter(x -> x % 2 == 0)
                .mapToLong(Long::longValue)
                .sum();
        System.out.println("even sum " + evenSum);
        long count = Stream.iterate(new long[]{0, 1}, Fibonacci::next)
                .map(p -> p[0])
                .takeWhile(x -> x <= 200)
                .count();
        System.out.println("count " + count);
        System.out.println("fib " + IntStream.rangeClosed(0, 10).mapToObj(Fibonacci::fib).collect(Collectors.toList()));
        Stream<Long> lazy = Stream.iterate(new long[]{0, 1}, Fibonacci::next).map(p -> p[0]);
        System.out.println("limit one " + lazy.limit(1).collect(Collectors.toList()));
        System.out.println("skip five " + Stream.iterate(new long[]{0, 1}, Fibonacci::next)
                .map(p -> p[0]).skip(5).limit(5).collect(Collectors.toList()));
        LongSummaryStatistics stats = Stream.iterate(new long[]{0, 1}, Fibonacci::next)
                .map(p -> p[0]).limit(12).collect(Collectors.summarizingLong(Long::longValue));
        System.out.println("stats " + stats);
        OptionalLong largest = Stream.iterate(new long[]{0, 1}, Fibonacci::next)
                .map(p -> p[0]).takeWhile(x -> x < 100).mapToLong(Long::longValue).max();
        System.out.println("largest " + largest);
    }
}
