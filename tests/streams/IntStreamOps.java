import java.util.*;
import java.util.stream.*;

/** IntStream filter, map, flatMap, mapMulti and ordering steps. */
class IntStreamOps {
    public static void main(String[] args) {
        System.out.println("filter " + Arrays.toString(IntStream.of(1, 2, 3, 4).filter(x -> x % 2 == 0).toArray()));
        System.out.println("filter empty " + IntStream.empty().filter(x -> true).count());
        System.out.println("filter none " + IntStream.of(1, 2).filter(x -> x > 9).count());
        System.out.println("map " + Arrays.toString(IntStream.of(1, 2, 3).map(x -> x * x).toArray()));
        System.out.println("map empty " + IntStream.empty().map(x -> x + 1).count());
        System.out.println("mapToObj " + IntStream.of(1, 2, 3).mapToObj(i -> "n" + i).toList());
        System.out.println("mapToObj empty " + IntStream.empty().mapToObj(i -> "x").count());
        System.out.println("mapToLong " + IntStream.of(1, 2, 3).mapToLong(x -> x * 10000000000L).sum());
        System.out.println("mapToLong array " + Arrays.toString(IntStream.of(1, 2).mapToLong(x -> x + 1L).toArray()));
        System.out.println("mapToDouble " + Arrays.toString(IntStream.of(1, 2, 3).mapToDouble(x -> x / 2.0).toArray()));
        System.out.println("flatMap " + Arrays.toString(IntStream.of(1, 2, 3).flatMap(i -> IntStream.of(i, i * 10)).toArray()));
        System.out.println("flatMap empty " + IntStream.of(1, 2).flatMap(i -> IntStream.empty()).count());
        int[] multi = IntStream.of(1, 2, 3).mapMulti((x, c) -> {
            c.accept(x);
            c.accept(-x);
        }).toArray();
        System.out.println("mapMulti " + Arrays.toString(multi));
        System.out.println("mapMulti none " + IntStream.of(1, 2).mapMulti((x, c) -> { }).count());
        System.out.println("mapMulti empty " + IntStream.empty().mapMulti((x, c) -> c.accept(x)).count());

        System.out.println("distinct " + Arrays.toString(IntStream.of(3, 1, 3, 2, 1).distinct().toArray()));
        System.out.println("distinct empty " + IntStream.empty().distinct().count());
        System.out.println("sorted " + Arrays.toString(IntStream.of(3, 1, 2).sorted().toArray()));
        System.out.println("sorted empty " + IntStream.empty().sorted().count());
        System.out.println("sorted distinct " + Arrays.toString(IntStream.of(3, 1, 2, 1).sorted().distinct().toArray()));
        List<Integer> seen = new ArrayList<>();
        int[] peeked = IntStream.of(1, 2, 3).peek(seen::add).map(x -> x + 10).toArray();
        System.out.println("peek " + Arrays.toString(peeked) + " seen " + seen);
        System.out.println("limit " + Arrays.toString(IntStream.of(1, 2, 3, 4).limit(2).toArray()));
        System.out.println("limit zero " + IntStream.of(1, 2).limit(0).count());
        System.out.println("skip " + Arrays.toString(IntStream.of(1, 2, 3, 4).skip(2).toArray()));
        System.out.println("skip more " + IntStream.of(1, 2).skip(5).count());
        System.out.println("takeWhile " + Arrays.toString(IntStream.of(1, 2, 3, 1).takeWhile(x -> x < 3).toArray()));
        System.out.println("dropWhile " + Arrays.toString(IntStream.of(1, 2, 3, 1).dropWhile(x -> x < 3).toArray()));
        System.out.println("takeWhile empty " + IntStream.empty().takeWhile(x -> true).count());
        System.out.println("dropWhile all " + IntStream.of(1, 2).dropWhile(x -> x < 10).count());
    }
}
