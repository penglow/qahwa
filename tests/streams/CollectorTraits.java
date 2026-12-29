import java.util.*;
import java.util.stream.*;

/** The characteristics of collectors, and what they change. */
public class CollectorTraits {
    static <T, A, R> void show(String name, Collector<T, A, R> c) {
        System.out.println(name + " " + c.characteristics() + " " + c.characteristics().size()
            + " " + c.characteristics().contains(Collector.Characteristics.IDENTITY_FINISH) + " " + c.characteristics().contains(null));
    }
    public static void main(String[] args) {
        show("list", Collectors.toList());
        show("set", Collectors.toSet());
        show("joining", Collectors.joining());
        show("then", Collectors.collectingAndThen(Collectors.toSet(), s -> s.size()));
        show("teeing", Collectors.teeing(Collectors.toSet(), Collectors.toSet(), (a, b) -> 1));
        show("teeing 2", Collectors.teeing(Collectors.toSet(), Collectors.toList(), (a, b) -> 1));
        show("all", Collector.of(StringBuilder::new, StringBuilder::append, (a, b) -> a, Collector.Characteristics.UNORDERED,
            Collector.Characteristics.CONCURRENT, Collector.Characteristics.UNORDERED));
        show("mapping", Collectors.mapping(x -> x, Collectors.toSet()));
        show("grouping", Collectors.groupingBy(x -> x));
        show("counting", Collectors.counting());
        Collector<Integer, List<Integer>, List<Integer>> skips = Collector.of(ArrayList::new, List::add, (a, b) -> a, l -> List.of(-1),
            Collector.Characteristics.IDENTITY_FINISH);
        show("skips", skips);
        System.out.println(Stream.of(1, 2).collect(skips) + " the finisher is not called");
        System.out.println(Stream.of(1, 2).collect(Collectors.mapping(x -> x + 1, skips)));
        System.out.println(Stream.of(1, 2).collect(Collectors.groupingBy(x -> x, skips)));
        for (Collector.Characteristics c : Collectors.toSet().characteristics()) System.out.println("each " + c);
        try {
            Collectors.toList().characteristics().add(Collector.Characteristics.CONCURRENT);
        } catch (UnsupportedOperationException e) {
            System.out.println("fixed " + e.getMessage());
        }
    }
}
