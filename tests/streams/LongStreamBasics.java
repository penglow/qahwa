import java.util.*;
import java.util.stream.*;

/** LongStream factories, ranges and basic statistics. */
class LongStreamBasics {
    public static void main(String[] args) {
        System.out.println("empty " + Arrays.toString(LongStream.empty().toArray()) + " count " + LongStream.empty().count());
        System.out.println("of one " + Arrays.toString(LongStream.of(7L).toArray()));
        System.out.println("of many " + Arrays.toString(LongStream.of(1L, 2L, 3L).toArray()));
        System.out.println("of none " + LongStream.of().count());

        System.out.println("range " + Arrays.toString(LongStream.range(1L, 5L).toArray()));
        System.out.println("rangeClosed " + Arrays.toString(LongStream.rangeClosed(1L, 5L).toArray()));
        System.out.println("range empty " + LongStream.range(5L, 1L).count() + " " + LongStream.rangeClosed(5L, 1L).count());
        System.out.println("range equal " + LongStream.range(3L, 3L).count() + " " + LongStream.rangeClosed(3L, 3L).count());
        System.out.println("range max " + LongStream.rangeClosed(Long.MAX_VALUE - 1, Long.MAX_VALUE).count());
        System.out.println("range big skip " + LongStream.range(0L, 1000000000L).skip(999999999L).sum());

        System.out.println("iterate " + Arrays.toString(LongStream.iterate(1L, x -> x * 3).limit(5).toArray()));
        System.out.println("iterate pred " + Arrays.toString(LongStream.iterate(1L, x -> x < 100, x -> x * 4).toArray()));
        System.out.println("iterate pred none " + LongStream.iterate(5L, x -> x < 3, x -> x + 1).count());
        long[] n = {0};
        System.out.println("generate " + Arrays.toString(LongStream.generate(() -> n[0]++).limit(4).toArray()));
        System.out.println("generate empty " + LongStream.generate(() -> 1L).limit(0).count());
        System.out.println("concat " + Arrays.toString(LongStream.concat(LongStream.of(1L, 2L), LongStream.of(3L)).toArray()));
        System.out.println("concat empty " + LongStream.concat(LongStream.empty(), LongStream.of(9L)).sum()
                + " " + LongStream.concat(LongStream.empty(), LongStream.empty()).count());
        LongStream.Builder lb = LongStream.builder();
        lb.accept(3L);
        lb.add(4L);
        System.out.println("builder " + Arrays.toString(lb.build().toArray()));

        System.out.println("sum " + LongStream.of(1L, 2L, 3L).sum() + " empty " + LongStream.empty().sum());
        System.out.println("count " + LongStream.of(1L, 2L, 3L).count() + " one " + LongStream.of(9L).count());
        System.out.println("min max " + LongStream.of(3L, 1L, 2L).min() + " " + LongStream.of(3L, 1L, 2L).max());
        System.out.println("min max empty " + LongStream.empty().min() + " " + LongStream.empty().max());
        System.out.println("average empty " + LongStream.empty().average());
        System.out.println("average one " + LongStream.of(4L).average() + " many " + LongStream.of(1L, 2L).average());
        System.out.println("stats empty " + LongStream.empty().summaryStatistics());
        System.out.println("stats one " + LongStream.of(5L).summaryStatistics());
        System.out.println("stats many " + LongStream.of(1L, 2L, 3L, 4L).summaryStatistics());
        System.out.println("boxed " + LongStream.of(1L, 2L).boxed().toList());
        System.out.println("asDouble " + Arrays.toString(LongStream.of(1L, 2L, 3L).asDoubleStream().toArray()));
        System.out.println("overflow sum " + LongStream.of(Long.MAX_VALUE, 1L).sum());
    }
}
