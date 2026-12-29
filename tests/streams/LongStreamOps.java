import java.util.*;
import java.util.stream.*;

/** LongStream steps, ends, reduce, collect and settings. */
class LongStreamOps {
    public static void main(String[] args) {
        System.out.println("filter " + Arrays.toString(LongStream.of(1L, 2L, 3L, 4L).filter(x -> x % 2 == 0).toArray()));
        System.out.println("map " + Arrays.toString(LongStream.of(1L, 2L, 3L).map(x -> x * x).toArray()));
        System.out.println("map empty " + LongStream.empty().map(x -> x + 1).count());
        System.out.println("mapToObj " + LongStream.of(1L, 2L).mapToObj(x -> "L" + x).toList());
        System.out.println("mapToInt " + LongStream.of(1L, 2L, 3L).mapToInt(x -> (int) (x * 2)).sum());
        System.out.println("mapToDouble " + Arrays.toString(LongStream.of(1L, 2L).mapToDouble(x -> x / 2.0).toArray()));
        System.out.println("flatMap " + Arrays.toString(LongStream.of(1L, 2L).flatMap(x -> LongStream.of(x, x * 10)).toArray()));
        System.out.println("flatMap empty " + LongStream.of(1L).flatMap(x -> LongStream.empty()).count());
        long[] multi = LongStream.of(1L, 2L).mapMulti((x, c) -> {
            c.accept(x);
            c.accept(-x);
        }).toArray();
        System.out.println("mapMulti " + Arrays.toString(multi));
        System.out.println("mapMulti none " + LongStream.of(1L).mapMulti((x, c) -> { }).count());
        System.out.println("distinct " + Arrays.toString(LongStream.of(3L, 1L, 3L, 2L).distinct().toArray()));
        System.out.println("sorted " + Arrays.toString(LongStream.of(3L, 1L, 2L).sorted().toArray()));
        System.out.println("sorted empty " + LongStream.empty().sorted().count());
        List<Long> seen = new ArrayList<>();
        long[] peeked = LongStream.of(1L, 2L).peek(seen::add).map(x -> x + 10).toArray();
        System.out.println("peek " + Arrays.toString(peeked) + " seen " + seen);
        System.out.println("limit " + Arrays.toString(LongStream.of(1L, 2L, 3L).limit(2).toArray()));
        System.out.println("limit zero " + LongStream.of(1L, 2L).limit(0).count());
        System.out.println("skip " + Arrays.toString(LongStream.of(1L, 2L, 3L).skip(1).toArray()));
        System.out.println("skip more " + LongStream.of(1L, 2L).skip(5L).count());
        System.out.println("takeWhile " + Arrays.toString(LongStream.of(1L, 2L, 3L, 1L).takeWhile(x -> x < 3).toArray()));
        System.out.println("dropWhile " + Arrays.toString(LongStream.of(1L, 2L, 3L, 1L).dropWhile(x -> x < 3).toArray()));

        System.out.print("forEach ");
        LongStream.of(1L, 2L, 3L).forEach(x -> System.out.print(x + " "));
        System.out.println();
        System.out.print("forEachOrdered ");
        LongStream.of(3L, 1L, 2L).forEachOrdered(x -> System.out.print(x + " "));
        System.out.println();
        System.out.println("matches " + LongStream.of(1L, 2L).anyMatch(x -> x == 2) + " "
                + LongStream.of(2L, 4L).allMatch(x -> x % 2 == 0) + " "
                + LongStream.of(1L, 3L).noneMatch(x -> x % 2 == 0) + " " + LongStream.empty().anyMatch(x -> true));
        System.out.println("find " + LongStream.of(5L, 6L).findFirst() + " " + LongStream.of(5L, 6L).findAny()
                + " " + LongStream.empty().findFirst() + " " + LongStream.empty().findAny());
        System.out.println("reduce " + LongStream.of(1L, 2L, 3L).reduce((a, b) -> a + b)
                + " " + LongStream.empty().reduce((a, b) -> a + b));
        System.out.println("reduce id " + LongStream.of(1L, 2L, 3L).reduce(10L, (a, b) -> a + b)
                + " " + LongStream.empty().reduce(10L, (a, b) -> a + b));
        List<Long> list = LongStream.of(1L, 2L).collect(() -> new ArrayList<Long>(), (l, x) -> l.add(x), (a, b) -> a.addAll(b));
        System.out.println("collect " + list);
        StringBuilder sb = LongStream.of(1L, 2L).collect(StringBuilder::new, (out, x) -> out.append(x), (a, b) -> a.append(b));
        System.out.println("collect builder " + sb);

        PrimitiveIterator.OfLong it = LongStream.of(4L, 5L).iterator();
        System.out.println("iterator " + it.hasNext() + " " + it.nextLong() + " " + it.next());
        System.out.println("parallel " + LongStream.range(0L, 10L).parallel().isParallel()
                + " sum " + LongStream.range(0L, 10L).parallel().sum());
        System.out.println("sequential " + LongStream.of(1L).parallel().sequential().isParallel());
        System.out.println("unordered count " + LongStream.of(1L, 2L).unordered().count());
        System.out.print("onClose ");
        LongStream closeable = LongStream.of(1L).onClose(() -> System.out.print("closed"));
        closeable.close();
        closeable.close();
        System.out.println();
    }
}
