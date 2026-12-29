import java.util.*;
import java.util.function.*;
import java.util.stream.*;

/** Stream.flatMapToInt/Long/Double and mapMultiToInt/Long/Double. */
class StreamPrimitiveFlatMap {
    public static void main(String[] args) {
        int[] ints = Stream.of("a", "bb", "ccc").flatMapToInt(s -> IntStream.rangeClosed(0, s.length() - 1)).toArray();
        System.out.println("flatMapToInt " + Arrays.toString(ints));
        System.out.println("flatMapToInt sum " + Stream.of(1, 2, 3).flatMapToInt(i -> IntStream.of(i, i * 10)).sum());
        System.out.println("flatMapToInt empty " + Stream.of("a").flatMapToInt(s -> IntStream.empty()).count());

        long[] longs = Stream.of(1, 2).flatMapToLong(i -> LongStream.of(i, i * 100L)).toArray();
        System.out.println("flatMapToLong " + Arrays.toString(longs) + " sum " + Stream.of(1, 2).flatMapToLong(i -> LongStream.of(i, i)).sum());
        System.out.println("flatMapToLong empty " + Stream.of(1).flatMapToLong(i -> LongStream.empty()).count());

        double[] doubles = Stream.of(1, 2).flatMapToDouble(i -> DoubleStream.of(i / 2.0, i * 1.5)).toArray();
        System.out.println("flatMapToDouble " + Arrays.toString(doubles) + " sum " + Stream.of(1, 2).flatMapToDouble(i -> DoubleStream.of(i)).sum());
        System.out.println("flatMapToDouble empty " + Stream.of(1).flatMapToDouble(i -> DoubleStream.empty()).count());

        int[] mi = Stream.of("a", "bb").mapMultiToInt((s, c) -> {
            c.accept(s.length());
            c.accept(-s.length());
        }).toArray();
        System.out.println("mapMultiToInt " + Arrays.toString(mi) + " sum " + Stream.of("a", "bb").mapMultiToInt((s, c) -> c.accept(s.length())).sum());
        int[] miNone = Stream.of("a").mapMultiToInt((s, c) -> { }).toArray();
        System.out.println("mapMultiToInt none " + Arrays.toString(miNone) + " empty " + Stream.<String>empty().mapMultiToInt((s, c) -> c.accept(1)).count());

        long[] ml = Stream.of(1, 2).mapMultiToLong((x, c) -> {
            c.accept(x * 2L);
            c.accept(x * 3L);
        }).toArray();
        System.out.println("mapMultiToLong " + Arrays.toString(ml) + " empty " + Stream.<Integer>empty().mapMultiToLong((x, c) -> c.accept(1L)).sum());

        double[] md = Stream.of(1, 2).mapMultiToDouble((x, c) -> {
            c.accept(x / 2.0);
            c.accept(x * 0.5);
        }).toArray();
        System.out.println("mapMultiToDouble " + Arrays.toString(md) + " empty " + Stream.<Integer>empty().mapMultiToDouble((x, c) -> c.accept(1.0)).sum());

        List<Integer> boxed = Stream.of("a", "bb").mapMultiToInt((s, c) -> c.accept(s.length())).boxed().toList();
        System.out.println("mapMultiToInt boxed " + boxed + " limit " + Stream.of(1, 2, 3).mapMultiToInt((x, c) -> c.accept(x)).limit(2).sum());
    }
}
