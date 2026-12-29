import java.util.*;
import java.util.stream.*;

/** Iterator pull order, sorted sources and peek around skip and sorted. */
class OrderSortedTrace {
    static <T> T say(String s, T t) {
        System.out.print(s + t + " ");
        return t;
    }

    static void run(String name, Runnable r) {
        System.out.print(name + ": ");
        try {
            r.run();
            System.out.println();
        } catch (Throwable e) {
            System.out.println(" " + e);
        }
    }

    static Stream<Integer> s(Integer... x) {
        return Stream.of(x).peek(i -> say("s", i));
    }

    public static void main(String[] args) {
        run("iterator", () -> {
            Iterator<Integer> it = s(1, 2, 3).map(i -> say("m", i)).iterator();
            System.out.print("| ");
            it.next();
            System.out.print("| ");
            it.hasNext();
            System.out.print("| ");
            it.hasNext();
            it.next();
        });
        run("iterator flatMap", () -> {
            Iterator<Integer> it = s(1, 2, 3).flatMap(i -> s(i, i)).iterator();
            System.out.print("| ");
            it.next();
            System.out.print("| ");
            it.next();
            System.out.print("| ");
            it.next();
        });
        run("iterator sorted", () -> {
            Iterator<Integer> it = s(2, 1).sorted().iterator();
            System.out.print("| ");
            it.next();
            System.out.print("| ");
            it.next();
            System.out.print(it.hasNext());
            it.next();
        });
        run("list skip peek", () -> System.out.print(List.of(1, 2, 3, 4).stream().skip(2).peek(i -> say("p", i)).toList()));
        run("list peek skip", () -> System.out.print(List.of(1, 2, 3, 4).stream().peek(i -> say("p", i)).skip(2).toList()));
        run("hash distinct", () -> System.out.print(new HashSet<>(List.of(1, 2)).stream().distinct().count()));
        run("treeset sorted", () -> System.out.print(new TreeSet<>(List.of(1, 2)).stream().peek(i -> say("p", i)).sorted().findFirst()));
        run("sorted cmp sorted", () -> System.out.print(new TreeSet<>(List.of(1, 2)).stream().peek(i -> say("p", i)).sorted(Comparator.naturalOrder()).findFirst()));
        run("sorted lazy", () -> {
            Stream<Object> lazy = Stream.of(new Object(), 1).sorted();
            System.out.print("made " + (lazy != null));
        });
        run("sorted one", () -> System.out.print(Stream.of(new int[1]).sorted().count()));
        run("sorted reversed comparator", () -> System.out.print(s(3, 1, 2).sorted((a, b) -> { say("c", a + "/" + b); return b - a; }).toList()));
        run("peek after sorted", () -> System.out.print(s(2, 3, 1).sorted().peek(i -> say("p", i)).toList()));
        run("skip after sorted", () -> System.out.print(s(3, 1, 2).sorted().skip(1).peek(i -> say("p", i)).toList()));
    }
}
