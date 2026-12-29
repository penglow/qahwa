import java.util.*;
import java.util.stream.*;

/** DoubleStream steps, ends, reduce, collect and settings. */
class DoubleStreamOps {
    public static void main(String[] args) {
        System.out.println("filter " + Arrays.toString(DoubleStream.of(1.0, 2.0, 3.0, 4.0).filter(x -> x > 2).toArray()));
        System.out.println("map " + Arrays.toString(DoubleStream.of(1.0, 2.0, 3.0).map(x -> x * x).toArray()));
        System.out.println("map empty " + DoubleStream.empty().map(x -> x + 1).count());
        System.out.println("mapToObj " + DoubleStream.of(1.5, 2.5).mapToObj(x -> "D" + x).toList());
        System.out.println("mapToInt " + DoubleStream.of(1.9, 2.1, 3.5).mapToInt(x -> (int) x).sum());
        System.out.println("mapToLong " + Arrays.toString(DoubleStream.of(1.9, 2.1).mapToLong(x -> (long) (x * 10)).toArray()));
        System.out.println("flatMap " + Arrays.toString(DoubleStream.of(1.0, 2.0).flatMap(x -> DoubleStream.of(x, x + 0.5)).toArray()));
        System.out.println("flatMap empty " + DoubleStream.of(1.0).flatMap(x -> DoubleStream.empty()).count());
        double[] multi = DoubleStream.of(1.0, 2.0).mapMulti((x, c) -> {
            c.accept(x);
            c.accept(-x);
        }).toArray();
        System.out.println("mapMulti " + Arrays.toString(multi));
        System.out.println("mapMulti none " + DoubleStream.of(1.0).mapMulti((x, c) -> { }).count());
        System.out.println("distinct " + Arrays.toString(DoubleStream.of(3.0, 1.0, 3.0, 2.0).distinct().toArray()));
        System.out.println("sorted " + Arrays.toString(DoubleStream.of(3.0, 1.5, 2.0).sorted().toArray()));
        System.out.println("sorted empty " + DoubleStream.empty().sorted().count());
        List<Double> seen = new ArrayList<>();
        double[] peeked = DoubleStream.of(1.0, 2.0).peek(seen::add).map(x -> x + 10).toArray();
        System.out.println("peek " + Arrays.toString(peeked) + " seen " + seen);
        System.out.println("limit " + Arrays.toString(DoubleStream.of(1.0, 2.0, 3.0).limit(2).toArray()));
        System.out.println("limit zero " + DoubleStream.of(1.0, 2.0).limit(0).count());
        System.out.println("skip " + Arrays.toString(DoubleStream.of(1.0, 2.0, 3.0).skip(1).toArray()));
        System.out.println("skip more " + DoubleStream.of(1.0, 2.0).skip(5).count());
        System.out.println("takeWhile " + Arrays.toString(DoubleStream.of(1.0, 2.0, 3.0, 1.0).takeWhile(x -> x < 3).toArray()));
        System.out.println("dropWhile " + Arrays.toString(DoubleStream.of(1.0, 2.0, 3.0, 1.0).dropWhile(x -> x < 3).toArray()));

        System.out.print("forEach ");
        DoubleStream.of(1.0, 2.0, 3.0).forEach(x -> System.out.print(x + " "));
        System.out.println();
        System.out.print("forEachOrdered ");
        DoubleStream.of(3.0, 1.0, 2.0).forEachOrdered(x -> System.out.print(x + " "));
        System.out.println();
        System.out.println("matches " + DoubleStream.of(1.0, 2.0).anyMatch(x -> x == 2.0) + " "
                + DoubleStream.of(2.0, 4.0).allMatch(x -> x % 2 == 0) + " "
                + DoubleStream.of(1.0, 3.0).noneMatch(x -> x % 2 == 0) + " " + DoubleStream.empty().anyMatch(x -> true));
        System.out.println("find " + DoubleStream.of(5.0, 6.0).findFirst() + " " + DoubleStream.of(5.0, 6.0).findAny()
                + " " + DoubleStream.empty().findFirst() + " " + DoubleStream.empty().findAny());
        System.out.println("reduce " + DoubleStream.of(1.0, 2.0, 3.0).reduce((a, b) -> a + b)
                + " " + DoubleStream.empty().reduce((a, b) -> a + b));
        System.out.println("reduce id " + DoubleStream.of(1.0, 2.0).reduce(10.0, (a, b) -> a + b)
                + " " + DoubleStream.empty().reduce(10.0, (a, b) -> a + b));
        List<Double> list = DoubleStream.of(1.0, 2.0).collect(() -> new ArrayList<Double>(), (l, x) -> l.add(x), (a, b) -> a.addAll(b));
        System.out.println("collect " + list);
        StringBuilder sb = DoubleStream.of(1.5, 2.5).collect(StringBuilder::new, (out, x) -> out.append(x), (a, b) -> a.append(b));
        System.out.println("collect builder " + sb);

        PrimitiveIterator.OfDouble it = DoubleStream.of(4.5, 5.5).iterator();
        System.out.println("iterator " + it.hasNext() + " " + it.nextDouble() + " " + it.next());
        System.out.println("parallel " + DoubleStream.of(1.0, 2.0, 3.0).parallel().isParallel()
                + " sum " + DoubleStream.of(1.0, 2.0, 3.0).parallel().sum());
        System.out.println("sequential " + DoubleStream.of(1.0).parallel().sequential().isParallel());
        System.out.println("unordered count " + DoubleStream.of(1.0, 2.0).unordered().count());
        System.out.print("onClose ");
        DoubleStream closeable = DoubleStream.of(1.0).onClose(() -> System.out.print("closed"));
        closeable.close();
        closeable.close();
        System.out.println();
    }
}
