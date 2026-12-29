import java.util.*;
import java.util.stream.*;

/** Basic Stream factories, filter, map and mapTo primitive steps. */
class StreamBasics {
    public static void main(String[] args) {
        System.out.println("empty " + Stream.empty().count() + " " + Stream.empty().toList());
        System.out.println("one " + Stream.of(5).toList() + " " + Stream.of("x").count());
        System.out.println("many " + Stream.of("a", "b", "c").toList());
        System.out.println("varargs zero " + Stream.<String>of().count() + " " + Stream.<Integer>of().toList());

        System.out.println("filter all " + Stream.of(1, 2, 3).filter(x -> true).toList());
        System.out.println("filter some " + Stream.of(1, 2, 3, 4).filter(x -> x % 2 == 0).toList());
        System.out.println("filter none " + Stream.of(1, 2, 3).filter(x -> x > 9).toList());
        System.out.println("filter empty " + Stream.<Integer>empty().filter(x -> true).count());
        System.out.println("filter one " + Stream.of(7).filter(x -> x == 7).toList());

        System.out.println("map " + Stream.of("a", "bb", "ccc").map(String::length).toList());
        System.out.println("map empty " + Stream.<String>empty().map(String::length).toList());
        System.out.println("map one " + Stream.of(4).map(x -> x * x).toList());
        System.out.println("map to null " + Stream.of("a").map(s -> (String) null).toList());

        int[] ints = Stream.of("a", "bb", "ccc").mapToInt(String::length).toArray();
        System.out.println("mapToInt " + Arrays.toString(ints) + " sum " + Stream.of("a", "bb").mapToInt(String::length).sum());
        System.out.println("mapToInt empty " + Arrays.toString(Stream.<String>empty().mapToInt(String::length).toArray()));
        long[] longs = Stream.of(1, 2, 3).mapToLong(x -> x * 10L).toArray();
        System.out.println("mapToLong " + Arrays.toString(longs) + " sum " + Stream.of(1, 2).mapToLong(x -> x).sum());
        double[] doubles = Stream.of(1, 2, 3).mapToDouble(x -> x / 2.0).toArray();
        System.out.println("mapToDouble " + Arrays.toString(doubles) + " sum " + Stream.of(1, 2, 3).mapToDouble(x -> x / 2.0).sum());

        System.out.println("count mapped " + Stream.of("a", "b").map(s -> s + s).count());
        System.out.println("toList type " + Stream.of(1, 2).map(x -> x + 1).toList().size());
    }
}
