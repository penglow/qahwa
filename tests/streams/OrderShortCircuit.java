import java.util.*;
import java.util.stream.*;

/** Order of calls with limit, skip, sorted, flatMap, takeWhile and short-circuit ends. */
class OrderShortCircuit {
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
        run("sorted limit", () -> end(s(3, 1, 2).sorted().peek(i -> say("a", i)).limit(1).toList()));
        run("sorted findFirst", () -> end(s(3, 1, 2).sorted((a, b) -> { say("c", a + "/" + b); return a - b; }).peek(i -> say("a", i)).findFirst()));
        run("limit order", () -> end(s(3, 1, 2, 4).limit(2).peek(i -> say("a", i)).toList()));
        run("limit filter", () -> end(s(3, 1, 2, 4).filter(i -> i < 3).limit(2).peek(i -> say("a", i)).toList()));
        run("skip limit", () -> end(s(3, 1, 2, 4, 5).skip(1).limit(2).peek(i -> say("a", i)).toList()));
        run("skip", () -> end(s(3, 1, 2).skip(1).toList()));
        run("skip unsized", () -> end(s(3, 1, 2).filter(i -> true).skip(1).toList()));
        run("limit zero", () -> end(s(3, 1, 2).limit(0).toList()));
        run("limit zero filter", () -> end(s(3, 1, 2).filter(i -> true).limit(0).toList()));
        run("flatMap find", () -> end(s(1, 2, 3).flatMap(i -> s(i * 10, i * 10 + 1, i * 10 + 2)).filter(i -> i > 10).findFirst()));
        run("flatMap limit", () -> end(s(1, 2, 3).flatMap(i -> s(i * 10, i * 10 + 1, i * 10 + 2)).limit(4).toList()));
        run("flatMap sorted in", () -> end(s(1, 2).flatMap(i -> s(i * 10 + 2, i * 10 + 1).sorted()).findFirst()));
        run("flatMap infinite", () -> end(s(1, 2).flatMap(i -> Stream.iterate(i, x -> say("n", x + 1))).limit(3).toList()));
        run("flatMap null", () -> end(s(1, 2).flatMap(i -> (Stream<Integer>) null).toList()));
        run("mapMulti limit", () -> end(s(1, 2, 3).<Integer>mapMulti((i, c) -> { c.accept(i); say("b", i); c.accept(-i); }).limit(3).toList()));
        run("takeWhile", () -> end(s(1, 2, 3, 1).takeWhile(i -> say("t", i) < 3).toList()));
        run("dropWhile", () -> end(s(1, 2, 3, 1).dropWhile(i -> say("t", i) < 3).toList()));
        run("takeWhile sorted", () -> end(s(2, 1, 3, 1).sorted().takeWhile(i -> say("t", i) < 2).toList()));
        run("distinct", () -> end(s(1, 2, 1, 3).distinct().peek(i -> say("d", i)).toList()));
        run("sorted distinct", () -> end(s(2, 1, 2, 3).sorted().distinct().peek(i -> say("d", i)).toList()));
        run("distinct sorted sorted", () -> end(s(2, 1, 2, 3).sorted().sorted().distinct().sorted(Comparator.reverseOrder()).peek(i -> say("d", i)).toList()));
        run("iterate limit", () -> end(Stream.iterate(1, i -> say("n", i + 1)).peek(i -> say("p", i)).limit(3).toList()));
        run("iterate3 limit", () -> end(Stream.iterate(1, i -> say("h", i) < 9, i -> say("n", i + 1)).peek(i -> say("p", i)).limit(3).toList()));
        run("generate limit", () -> { int[] n = {0}; end(Stream.generate(() -> say("g", n[0]++)).limit(3).toList()); });
        run("generate limit filter", () -> { int[] n = {0}; end(Stream.generate(() -> say("g", n[0]++)).filter(i -> i % 2 == 1).limit(2).toList()); });
        run("generate skip limit", () -> { int[] n = {0}; end(Stream.generate(() -> say("g", n[0]++)).skip(2).limit(2).toList()); });
        run("concat", () -> end(Stream.concat(s(1, 2), s(3, 4)).limit(3).toList()));
        run("concat find", () -> end(Stream.concat(s(1, 2), s(3, 4)).filter(i -> i > 1).findFirst()));
        run("concat sorted", () -> end(Stream.concat(s(2, 1).sorted(), s(4, 3).sorted()).toList()));
        run("concat sorted find", () -> end(Stream.concat(s(2, 1).sorted(), s(4, 3).sorted()).findFirst()));
        run("anyMatch", () -> end(s(1, 2, 3).anyMatch(i -> say("a", i) > 1)));
        run("allMatch", () -> end(s(1, 2, 3).allMatch(i -> say("a", i) < 2)));
        run("noneMatch", () -> end(s(1, 2, 3).noneMatch(i -> say("a", i) == 2)));
        run("max calls", () -> end(Stream.of(1, 3, 2, 3).max((a, b) -> { say("c", a + "/" + b); return a - b; })));
        run("min calls", () -> end(Stream.of(1, 3, 2, 3).min((a, b) -> { say("c", a + "/" + b); return a - b; })));
    }
}
