import java.util.*;
import java.util.stream.*;

/** summing, averaging and summarizing collectors for int, long and double. */
class CollectorsNumbers {
    public static void main(String[] args) {
        int intSum = Stream.of("a", "bb", "ccc").collect(Collectors.summingInt(String::length));
        int intEmpty = Stream.<String>empty().collect(Collectors.summingInt(String::length));
        System.out.println("summingInt " + intSum + " empty " + intEmpty + " one " + Stream.of(4).collect(Collectors.summingInt(x -> x)));
        long longSum = Stream.of(1L, 2_000_000_000L).collect(Collectors.summingLong(x -> x));
        System.out.println("summingLong " + longSum + " empty " + Stream.<Long>empty().collect(Collectors.summingLong(x -> x))
                + " one " + Stream.of(7).collect(Collectors.summingLong(x -> x * 2L)));
        double doubleSum = Stream.of(1.5, 2.5, 3.0).collect(Collectors.summingDouble(x -> x));
        System.out.println("summingDouble " + doubleSum + " empty " + Stream.<Double>empty().collect(Collectors.summingDouble(x -> x))
                + " one " + Stream.of(2).collect(Collectors.summingDouble(x -> x)));

        double avgInt = Stream.of(1, 2, 3, 4).collect(Collectors.averagingInt(x -> x));
        System.out.println("averagingInt " + avgInt + " empty " + Stream.<Integer>empty().collect(Collectors.averagingInt(x -> x))
                + " one " + Stream.of(9).collect(Collectors.averagingInt(x -> x)));
        double avgLong = Stream.of(1L, 2L, 6L).collect(Collectors.averagingLong(x -> x));
        System.out.println("averagingLong " + avgLong + " empty " + Stream.<Long>empty().collect(Collectors.averagingLong(x -> x)));
        double avgDouble = Stream.of(0.1, 0.2, 0.3).collect(Collectors.averagingDouble(x -> x));
        System.out.println("averagingDouble " + avgDouble + " empty " + Stream.<Double>empty().collect(Collectors.averagingDouble(x -> x))
                + " one " + Stream.of(2.5).collect(Collectors.averagingDouble(x -> x)));

        IntSummaryStatistics si = Stream.of("a", "bb", "ccc").collect(Collectors.summarizingInt(String::length));
        IntSummaryStatistics sie = Stream.<String>empty().collect(Collectors.summarizingInt(String::length));
        IntSummaryStatistics sio = Stream.of("dd").collect(Collectors.summarizingInt(String::length));
        System.out.println("summarizingInt " + si);
        System.out.println("summarizingInt empty " + sie);
        System.out.println("summarizingInt one " + sio);

        LongSummaryStatistics sl = Stream.of(1L, 2L, 6L).collect(Collectors.summarizingLong(x -> x));
        LongSummaryStatistics sle = Stream.<Long>empty().collect(Collectors.summarizingLong(x -> x));
        System.out.println("summarizingLong " + sl);
        System.out.println("summarizingLong empty " + sle);
        System.out.println("summarizingLong one " + Stream.of(5L).collect(Collectors.summarizingLong(x -> x)));

        DoubleSummaryStatistics sd = Stream.of(1.5, 2.5, 6.0).collect(Collectors.summarizingDouble(x -> x));
        DoubleSummaryStatistics sde = Stream.<Double>empty().collect(Collectors.summarizingDouble(x -> x));
        System.out.println("summarizingDouble " + sd);
        System.out.println("summarizingDouble empty " + sde);
        System.out.println("summarizingDouble one " + Stream.of(4.5).collect(Collectors.summarizingDouble(x -> x)));
        System.out.println("getters " + sd.getCount() + " " + sd.getSum() + " " + sd.getMin() + " " + sd.getMax() + " " + sd.getAverage());
    }
}
