import java.util.*;
import java.util.function.*;
import java.util.stream.*;

/** Null elements, null results and null arguments in Stream operations. */
class StreamNulls {
    static void run(String name, Runnable r) {
        System.out.print(name + ": ");
        try {
            r.run();
            System.out.println();
        } catch (Throwable e) {
            System.out.println(e);
        }
    }

    public static void main(String[] args) {
        List<String> withNull = Stream.of("a", null, "b").toList();
        System.out.println("list " + withNull + " size " + withNull.size() + " contains null " + withNull.contains(null));
        System.out.println("list nonull contains null " + Stream.of("a", "b").toList().contains(null));
        System.out.println("filter nonNull " + Stream.of("a", null, "b").filter(Objects::nonNull).toList());
        System.out.println("map to null " + Stream.of("a", "b").map(s -> (String) null).toList());
        System.out.println("single null " + Stream.of((String) null).count() + " " + Stream.of((String) null).toList());
        run("null vararg", () -> System.out.println(Stream.of((String[]) null).count()));
        System.out.println("distinct nulls " + Stream.of(null, null, "a", "a").distinct().toList());
        System.out.println("toArray null " + Arrays.toString(Stream.of("a", null, "b").toArray()));
        System.out.println("ofNullable null find " + Stream.ofNullable(null).findFirst());
        System.out.println("findFirst with null second " + Stream.of("a", null).findFirst());

        run("findFirst null", () -> System.out.println(Stream.of(null, 1).findFirst()));
        run("findAny null", () -> System.out.println(Stream.of(null, 1).findAny()));
        run("max single null", () -> System.out.println(Stream.of((Integer) null).max(Comparator.naturalOrder())));
        run("reduce null", () -> System.out.println(Stream.of(1, 2).reduce((a, b) -> null)));
        run("sorted null element", () -> System.out.println(Stream.of("a", null, "b").sorted().toList()));
        run("map element null", () -> System.out.println(Stream.of("a", null).map(String::length).toList()));

        run("map null function", () -> System.out.println(Stream.of(1).map(null).toList()));
        run("filter null predicate", () -> System.out.println(Stream.of(1).filter(null).toList()));
        run("forEach null", () -> Stream.of(1).forEach(null));
        run("peek null", () -> Stream.of(1).peek(null).toList());
        run("flatMap null element", () -> System.out.println(Stream.of(1, 2).flatMap(i -> (Stream<Integer>) null).toList()));
    }
}
