import java.util.*;
import java.util.stream.*;

/** Which intermediate steps run for count, and the order of lazy evaluation. */
class OrderLazy {
    static <T> T say(String s, T t) {
        System.out.print(s + t + " ");
        return t;
    }

    static void run(String name, Runnable r) {
        System.out.print(name + ": ");
        r.run();
        System.out.println();
    }

    static Stream<Integer> s(Integer... x) {
        return Stream.of(x).peek(i -> say("s", i));
    }

    static void end(Object o) {
        System.out.print("=> " + o);
    }

    public static void main(String[] args) {
        run("peek count", () -> end(Stream.of(1, 2, 3).peek(i -> say("p", i)).count()));
        run("map count", () -> end(Stream.of(1, 2, 3).map(i -> say("m", i)).count()));
        run("filter count", () -> end(Stream.of(1, 2, 3).peek(i -> say("p", i)).filter(i -> i > 1).count()));
        run("sorted count", () -> end(Stream.of(3, 1, 2).peek(i -> say("p", i)).sorted().count()));
        run("limit count", () -> end(Stream.of(3, 1, 2).peek(i -> say("p", i)).limit(2).count()));
        run("skip count", () -> end(Stream.of(3, 1, 2).peek(i -> say("p", i)).skip(1).count()));
        run("distinct count", () -> end(Stream.of(3, 1, 3).peek(i -> say("p", i)).distinct().count()));
        run("flatMap count", () -> end(Stream.of(3, 1, 3).peek(i -> say("p", i)).flatMap(i -> Stream.of(i, i)).count()));
        run("boxed range count", () -> end(IntStream.range(0, 4).peek(i -> say("p", i)).boxed().count()));
        run("iterate count", () -> end(Stream.iterate(1, i -> i < 5, i -> say("n", i + 1)).peek(i -> say("p", i)).count()));
        run("concat count", () -> end(Stream.concat(Stream.of(1, 2), Stream.of(3)).peek(i -> say("p", i)).count()));
        run("hashset count", () -> end(new HashSet<>(List.of(1, 2, 3)).stream().peek(i -> say("p", i)).count()));
        run("chars count", () -> end("abc".chars().peek(i -> say("p", i)).count()));
        run("treemap count", () -> end(new TreeMap<>(Map.of(1, 2)).entrySet().stream().peek(i -> say("p", i)).count()));
        run("unsized sorted count", () -> end(s(3, 1, 2).filter(i -> true).sorted().count()));
        run("forEach peek", () -> s(1, 2).forEach(i -> say("e", i)));
        run("limit then peek", () -> end(s(3, 1, 2, 4).limit(2).peek(i -> say("a", i)).toList()));
        run("peek then filter toList", () -> end(s(1, 2, 3).filter(i -> i % 2 == 1).peek(i -> say("a", i)).toList()));
        run("empty peek count", () -> end(Stream.<Integer>empty().peek(i -> say("p", i)).count()));
        run("peek then map sorted", () -> end(Stream.of("bb", "a").peek(x -> say("s", x)).map(x -> say("m", x)).sorted().toList()));
    }
}
