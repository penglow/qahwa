import java.util.*;
import java.util.function.*;
import java.util.stream.*;

/** Streams whose close fails inside flatMap, and functions that give null. */
public class CloseAndNulls {
    static void show(String name, Supplier<Object> s) {
        try {
            System.out.println(name + " " + s.get());
        } catch (Throwable t) {
            System.out.println(name + " ! " + t + " " + Arrays.toString(t.getSuppressed()));
        }
    }

    static Runnable fail(String m) {
        return () -> { throw new IllegalStateException(m); };
    }

    static int bad(int x) {
        if (x == 2) throw new IllegalArgumentException("in " + x);
        return x;
    }

    public static void main(String[] args) {
        RuntimeException same = new RuntimeException("same");
        show("both", () -> Stream.of(1, 2).flatMap(x -> Stream.of(x).onClose(x == 2 ? fail("close") : () -> { })).map(x -> bad(x)).toList());
        show("ints", () -> IntStream.of(1, 2).flatMap(x -> IntStream.of(x).onClose(x == 2 ? fail("close") : () -> { })).map(x -> bad(x)).sum());
        show("longs", () -> LongStream.of(2).flatMap(x -> LongStream.of(x).onClose(fail("close"))).map(x -> bad((int) x)).sum());
        show("doubles", () -> DoubleStream.of(2).flatMap(x -> DoubleStream.of(x).onClose(fail("close"))).map(x -> bad((int) x)).sum());
        show("only close", () -> Stream.of(1, 2).flatMap(x -> Stream.of(x).onClose(fail("close " + x))).toList());
        show("only body", () -> Stream.of(1, 2).flatMap(x -> Stream.of(x).onClose(() -> System.out.println("closed " + x))).map(x -> bad(x)).toList());
        show("two closes", () -> Stream.of(2).flatMap(x -> Stream.of(x).onClose(fail("a")).onClose(fail("b"))).map(x -> bad(x)).toList());
        show("same", () -> Stream.of(2).flatMap(x -> Stream.of(x).onClose(() -> { throw same; })).peek(x -> { throw same; }).toList());
        show("multi", () -> Stream.of(2).<Integer>mapMulti((x, to) -> to.accept(bad(x))).toList());
        show("array", () -> Stream.of(1, 2, 3).toArray(n -> null));
        show("array filter", () -> Stream.of(1, 2, 3).filter(x -> x > 1).toArray(n -> null));
        show("array empty", () -> Stream.of().toArray(n -> null));
        show("advance empty", () -> Spliterators.spliterator(Collections.<String>emptyList(), 0).tryAdvance(null));
        show("advance one", () -> Spliterators.spliterator(Arrays.asList("a"), 0).tryAdvance(null));
        show("advance steps", () -> Spliterators.spliteratorUnknownSize(List.of().iterator(), 0).tryAdvance(null));
        show("each", () -> { Spliterators.spliteratorUnknownSize(List.of().iterator(), 0).forEachRemaining(null); return 1; });
        show("each one", () -> { Spliterators.spliterator(Arrays.asList("a"), 0).forEachRemaining(null); return 1; });
        show("each list", () -> { new ArrayList<>(List.of(1)).spliterator().forEachRemaining(null); return 1; });
        show("advance list", () -> new ArrayList<>(List.of(1)).spliterator().tryAdvance(null));
        show("clear", () -> { Collectors.toList().characteristics().clear(); return 1; });
        show("clear set", () -> { Collectors.toSet().characteristics().clear(); return 1; });
        show("clear none", () -> { Collectors.counting().characteristics().clear(); return 1; });
        show("remove", () -> Collectors.toSet().characteristics().remove(Collector.Characteristics.UNORDERED));
        show("add", () -> Collectors.toSet().characteristics().add(Collector.Characteristics.UNORDERED));
        show("null bits", () -> Collector.of(ArrayList<Object>::new, List::add, (a, b) -> a, (Collector.Characteristics[]) null));
        show("null bit", () -> Collector.of(ArrayList<Object>::new, List::add, (a, b) -> a, Collector.Characteristics.UNORDERED, null));
        show("no bits", () -> Collector.of(ArrayList<Object>::new, List::add, (a, b) -> a).characteristics());
        show("null bits finish", () -> Collector.of(ArrayList<Object>::new, List::add, (a, b) -> a, a -> a, (Collector.Characteristics[]) null));
        show("null bit finish", () -> Collector.of(ArrayList<Object>::new, List::add, (a, b) -> a, a -> a, (Collector.Characteristics) null));
        show("null box", () -> Stream.of(1).collect(Collectors.toCollection(() -> null)));
        show("null map", () -> Stream.of("a").collect(Collectors.toMap(x -> x, x -> 1, (a, b) -> a, () -> null)));
        show("null group", () -> Stream.of("a").collect(Collectors.groupingBy(x -> x, () -> null, Collectors.toList())));
        show("null box, empty", () -> Stream.of().collect(Collectors.toCollection(() -> null)));
    }
}
