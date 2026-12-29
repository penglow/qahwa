import java.util.*;
import java.util.function.*;
import java.util.stream.*;

/** The three reduce forms, the three-argument collect and forEach. */
class StreamReduce {
    public static void main(String[] args) {
        System.out.println("reduce empty " + Stream.<Integer>empty().reduce((a, b) -> a + b));
        System.out.println("reduce one " + Stream.of(7).reduce((a, b) -> a + b));
        System.out.println("reduce many " + Stream.of(1, 2, 3, 4).reduce((a, b) -> a + b));
        System.out.println("reduce max " + Stream.of(3, 9, 2).reduce((a, b) -> Math.max(a, b)));
        System.out.println("reduce strings " + Stream.of("a", "b", "c").reduce((a, b) -> a + "-" + b));

        System.out.println("reduce id empty " + Stream.<Integer>empty().reduce(10, (a, b) -> a + b));
        System.out.println("reduce id one " + Stream.of(5).reduce(10, (a, b) -> a + b));
        System.out.println("reduce id many " + Stream.of(1, 2, 3).reduce(0, (a, b) -> a + b));
        String word = Stream.of("x", "y", "z").reduce("start", (a, b) -> a + b);
        System.out.println("reduce id string " + word);

        String joined = Stream.of("a", "bb", "ccc").reduce("", (acc, s) -> acc + s.length(), (a, b) -> a + b);
        System.out.println("reduce three " + joined);
        System.out.println("reduce three empty " + Stream.<String>empty().reduce("", (acc, s) -> acc + s, (a, b) -> a + b));
        int total = Stream.of("a", "bb", "ccc").reduce(0, (n, s) -> n + s.length(), Integer::sum);
        System.out.println("reduce three int " + total);

        List<Integer> list = Stream.of(1, 2, 3).collect(
                () -> new ArrayList<Integer>(),
                (l, x) -> l.add(x),
                (a, b) -> a.addAll(b));
        System.out.println("collect list " + list);
        List<Integer> emptyList = Stream.<Integer>empty().collect(
                () -> new ArrayList<Integer>(),
                (l, x) -> l.add(x),
                (a, b) -> a.addAll(b));
        System.out.println("collect empty " + emptyList);
        StringBuilder sb = Stream.of("a", "b", "c").collect(
                StringBuilder::new,
                (out, s) -> out.append(s),
                (a, b) -> a.append(b));
        System.out.println("collect builder " + sb);
        int boxedSum = Stream.of(1, 2, 3, 4).collect(() -> new int[]{0}, (a, x) -> a[0] += x, (a, b) -> a[0] += b[0])[0];
        System.out.println("collect array " + boxedSum);

        List<Integer> viaCollector = Stream.of(1, 2, 3).collect(Collectors.toList());
        System.out.println("collect collector " + viaCollector);

        System.out.print("forEach: ");
        Stream.of("a", "b", "c").forEach(s -> System.out.print(s + " "));
        System.out.println();
        System.out.print("forEachOrdered: ");
        Stream.of(1, 2, 3).forEachOrdered(x -> System.out.print(x + " "));
        System.out.println();
        System.out.print("forEach empty: ");
        Stream.<String>empty().forEach(s -> System.out.print("never"));
        System.out.println("done");
        System.out.println("count " + Stream.of(1, 2, 3, 4).count());
    }
}
