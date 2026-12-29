import java.util.*;
import java.util.stream.*;

/** IntStream factories, ranges, conversions and statistics. */
class IntStreamBasics {
    public static void main(String[] args) {
        System.out.println("empty " + Arrays.toString(IntStream.empty().toArray()) + " count " + IntStream.empty().count());
        System.out.println("of one " + Arrays.toString(IntStream.of(7).toArray()));
        System.out.println("of many " + Arrays.toString(IntStream.of(1, 2, 3).toArray()));
        System.out.println("of none " + IntStream.of().count());

        System.out.println("range " + Arrays.toString(IntStream.range(1, 5).toArray()));
        System.out.println("rangeClosed " + Arrays.toString(IntStream.rangeClosed(1, 5).toArray()));
        System.out.println("range empty " + IntStream.range(5, 1).count() + " " + IntStream.rangeClosed(5, 1).count());
        System.out.println("range equal " + IntStream.range(3, 3).count() + " " + IntStream.rangeClosed(3, 3).count());
        System.out.println("range max " + IntStream.rangeClosed(Integer.MAX_VALUE - 1, Integer.MAX_VALUE).count()
                + " " + IntStream.range(Integer.MAX_VALUE, Integer.MAX_VALUE).count());
        System.out.println("range min " + IntStream.rangeClosed(Integer.MIN_VALUE, Integer.MIN_VALUE).sum());
        System.out.println("range big skip " + IntStream.range(0, 1000000000).skip(999999999).sum());

        System.out.println("iterate " + Arrays.toString(IntStream.iterate(1, x -> x * 2).limit(5).toArray()));
        System.out.println("iterate pred " + Arrays.toString(IntStream.iterate(1, x -> x < 20, x -> x * 2).toArray()));
        System.out.println("iterate pred none " + IntStream.iterate(5, x -> x < 3, x -> x + 1).count());
        int[] n = {0};
        System.out.println("generate " + Arrays.toString(IntStream.generate(() -> n[0]++).limit(4).toArray()));
        System.out.println("generate empty " + IntStream.generate(() -> 1).limit(0).count());
        System.out.println("concat " + Arrays.toString(IntStream.concat(IntStream.of(1, 2), IntStream.of(3, 4)).toArray()));
        System.out.println("concat empty " + IntStream.concat(IntStream.empty(), IntStream.of(9)).sum()
                + " " + IntStream.concat(IntStream.empty(), IntStream.empty()).count());
        System.out.println("builder " + Arrays.toString(IntStream.builder().add(3).add(4).build().toArray()));

        System.out.println("sum " + IntStream.of(1, 2, 3).sum() + " empty " + IntStream.empty().sum());
        System.out.println("count " + IntStream.of(1, 2, 3).count() + " one " + IntStream.of(9).count());
        System.out.println("min max " + IntStream.of(3, 1, 2).min() + " " + IntStream.of(3, 1, 2).max());
        System.out.println("min max empty " + IntStream.empty().min() + " " + IntStream.empty().max());
        System.out.println("average empty " + IntStream.empty().average());
        System.out.println("average one " + IntStream.of(4).average() + " many " + IntStream.of(1, 2).average());
        System.out.println("stats empty " + IntStream.empty().summaryStatistics());
        System.out.println("stats one " + IntStream.of(5).summaryStatistics());
        System.out.println("stats many " + IntStream.of(1, 2, 3, 4).summaryStatistics());
        System.out.println("boxed " + IntStream.of(1, 2).boxed().toList());
        System.out.println("asLong " + IntStream.of(1, 2, 3).asLongStream().sum() + " " + Arrays.toString(IntStream.of(1, 2).asLongStream().toArray()));
        System.out.println("asDouble " + Arrays.toString(IntStream.of(1, 2, 3).asDoubleStream().toArray()));
        System.out.println("overflow sum " + IntStream.of(Integer.MAX_VALUE, 1).sum() + " " + IntStream.of(Integer.MIN_VALUE, -1).sum());
    }
}
