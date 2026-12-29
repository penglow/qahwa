import java.util.*;
import java.util.function.*;
import java.util.stream.*;

/** Collector.of with supplier, accumulator and combiner, without characteristics. */
class CollectorOf {
    public static void main(String[] args) {
        Collector<Integer, int[], int[]> sumCollector = Collector.of(
                () -> new int[]{0},
                (a, x) -> a[0] += x,
                (a, b) -> {
                    a[0] += b[0];
                    return a;
                });
        int[] sum = Stream.of(1, 2, 3, 4).collect(sumCollector);
        System.out.println("sum " + Arrays.toString(sum));
        int[] empty = Stream.<Integer>empty().collect(sumCollector);
        System.out.println("empty " + Arrays.toString(empty));

        int[] fromSupplier = sumCollector.supplier().get();
        sumCollector.accumulator().accept(fromSupplier, 5);
        sumCollector.accumulator().accept(fromSupplier, 7);
        System.out.println("supplier accumulator " + Arrays.toString(fromSupplier));
        int[] combined = sumCollector.combiner().apply(new int[]{1, 2}, new int[]{3, 4});
        System.out.println("combiner " + Arrays.toString(combined));
        int[] finished = sumCollector.finisher().apply(new int[]{9});
        System.out.println("finisher " + Arrays.toString(finished));

        int[] parallel = IntStream.rangeClosed(1, 100).boxed().parallel().collect(sumCollector);
        System.out.println("parallel " + Arrays.toString(parallel));

        Collector<String, ?, StringBuilder> builderCollector = Collector.of(
                StringBuilder::new,
                (sb, s) -> sb.append(s).append(' '),
                (a, b) -> a.append(b));
        StringBuilder built = Stream.of("a", "b", "c").collect(builderCollector);
        System.out.println("builder [" + built.toString().trim() + "] empty [" + Stream.<String>empty().collect(builderCollector) + "]");

        Collector<String, List<String>, List<String>> listCollector = Collector.of(
                () -> new ArrayList<String>(),
                (list, s) -> list.add(s),
                (a, b) -> {
                    a.addAll(b);
                    return a;
                });
        List<String> list = Stream.of("x", "y").collect(listCollector);
        System.out.println("list " + list + " empty " + Stream.<String>empty().collect(listCollector) + " one " + Stream.of("z").collect(listCollector));

        int[] supplierCalls = {0};
        Collector<Integer, int[], int[]> counted = Collector.of(
                () -> {
                    supplierCalls[0]++;
                    return new int[]{0};
                },
                (a, x) -> a[0] += x,
                (a, b) -> {
                    a[0] += b[0];
                    return a;
                });
        System.out.println("before " + supplierCalls[0]);
        System.out.println("first " + Arrays.toString(Stream.of(1, 2).collect(counted)) + " calls " + supplierCalls[0]);
        System.out.println("second " + Arrays.toString(Stream.<Integer>empty().collect(counted)) + " calls " + supplierCalls[0]);
        System.out.println("finisher same content " + Arrays.toString(counted.finisher().apply(new int[]{4, 5})));
    }
}
