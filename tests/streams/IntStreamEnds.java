import java.util.*;
import java.util.stream.*;

/** IntStream end operations, reduce, collect and stream settings. */
class IntStreamEnds {
    public static void main(String[] args) {
        System.out.print("forEach ");
        IntStream.of(1, 2, 3).forEach(x -> System.out.print(x + " "));
        System.out.println();
        System.out.print("forEachOrdered ");
        IntStream.of(3, 1, 2).forEachOrdered(x -> System.out.print(x + " "));
        System.out.println();
        IntStream.empty().forEach(x -> System.out.print("never"));

        System.out.println("any " + IntStream.of(1, 2).anyMatch(x -> x == 2) + " " + IntStream.empty().anyMatch(x -> true));
        System.out.println("all " + IntStream.of(2, 4).allMatch(x -> x % 2 == 0) + " " + IntStream.empty().allMatch(x -> false));
        System.out.println("none " + IntStream.of(1, 3).noneMatch(x -> x % 2 == 0) + " " + IntStream.of(1, 2).noneMatch(x -> x == 2));
        System.out.println("findFirst " + IntStream.of(5, 6).findFirst() + " empty " + IntStream.empty().findFirst());
        System.out.println("findAny " + IntStream.of(5, 6).findAny() + " empty " + IntStream.empty().findAny());
        System.out.println("findFirst filter " + IntStream.range(1, 10).filter(x -> x % 3 == 0).findFirst());

        System.out.println("reduce empty " + IntStream.empty().reduce((a, b) -> a + b));
        System.out.println("reduce one " + IntStream.of(7).reduce((a, b) -> a + b));
        System.out.println("reduce many " + IntStream.of(1, 2, 3).reduce((a, b) -> a + b));
        System.out.println("reduce id empty " + IntStream.empty().reduce(10, (a, b) -> a + b));
        System.out.println("reduce id many " + IntStream.of(1, 2, 3).reduce(1, (a, b) -> a * b));

        int sum = IntStream.rangeClosed(1, 5).collect(() -> new int[]{0}, (a, x) -> a[0] += x, (a, b) -> a[0] += b[0])[0];
        System.out.println("collect array " + sum);
        List<Integer> list = IntStream.of(1, 2, 3).collect(() -> new ArrayList<Integer>(), (l, x) -> l.add(x), (a, b) -> a.addAll(b));
        System.out.println("collect list " + list);
        StringBuilder sb = IntStream.of(1, 2, 3).collect(StringBuilder::new, (out, x) -> out.append(x), (a, b) -> a.append(b));
        System.out.println("collect builder " + sb);
        System.out.println("collect empty " + IntStream.empty().collect(() -> new ArrayList<Integer>(), (l, x) -> l.add(x), (a, b) -> a.addAll(b)));

        System.out.println("sum min max count " + IntStream.of(4, 1, 3).sum() + " " + IntStream.of(4, 1, 3).min()
                + " " + IntStream.of(4, 1, 3).max() + " " + IntStream.of(4, 1, 3).count());
        System.out.println("average " + IntStream.of(1, 2, 3).average() + " " + IntStream.empty().average());
        System.out.println("stats " + IntStream.of(2, 4, 6).summaryStatistics());

        PrimitiveIterator.OfInt it = IntStream.of(4, 5).iterator();
        System.out.println("iterator " + it.hasNext() + " " + it.nextInt() + " " + it.next());

        System.out.println("parallel " + IntStream.range(0, 10).parallel().isParallel() + " sum " + IntStream.range(0, 10).parallel().sum());
        System.out.println("sequential " + IntStream.of(1).parallel().sequential().isParallel());
        System.out.println("unordered count " + IntStream.of(1, 2, 3).unordered().count());
        System.out.print("onClose ");
        IntStream closeable = IntStream.of(1).onClose(() -> System.out.print("closed "));
        closeable.close();
        closeable.close();
        System.out.println("done");
    }
}
