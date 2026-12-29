import java.util.*;
import java.util.function.*;
import java.util.stream.*;

/** Exceptions thrown out of lambdas in each kind of stream step, caught and printed. */
class StreamLambdaFailures {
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
        run("generate supplier", () -> Stream.generate(() -> { throw new IllegalStateException("generate"); }).limit(1).toList());
        run("iterate next", () -> Stream.iterate(1, x -> { throw new IllegalStateException("iterate"); }).limit(2).toList());
        run("iterate predicate", () -> Stream.iterate(1, x -> { throw new IllegalStateException("hasNext"); }, x -> x + 1).limit(1).toList());
        run("filter", () -> Stream.of(1).filter(x -> { throw new IllegalStateException("filter"); }).toList());
        run("map", () -> Stream.of(1).map(x -> { throw new IllegalStateException("map"); }).toList());
        run("mapToInt", () -> Stream.of(1).mapToInt(x -> { throw new IllegalStateException("mapToInt"); }).sum());
        run("flatMap", () -> Stream.of(1).flatMap(x -> { throw new IllegalStateException("flatMap"); }).toList());
        run("mapMulti", () -> Stream.of(1).<Integer>mapMulti((x, c) -> { throw new IllegalStateException("mapMulti"); }).toList());
        run("peek", () -> Stream.of(1).peek(x -> { throw new IllegalStateException("peek"); }).toList());
        run("sorted", () -> Stream.of(2, 1).sorted((a, b) -> { throw new IllegalStateException("sorted"); }).toList());
        run("takeWhile", () -> Stream.of(1).takeWhile(x -> { throw new IllegalStateException("takeWhile"); }).toList());
        run("dropWhile", () -> Stream.of(1).dropWhile(x -> { throw new IllegalStateException("dropWhile"); }).toList());
        run("forEach", () -> Stream.of(1).forEach(x -> { throw new IllegalStateException("forEach"); }));
        run("forEachOrdered", () -> Stream.of(1).forEachOrdered(x -> { throw new IllegalStateException("forEachOrdered"); }));
        run("anyMatch", () -> System.out.print(Stream.of(1).anyMatch(x -> { throw new IllegalStateException("anyMatch"); })));
        run("allMatch", () -> System.out.print(Stream.of(1).allMatch(x -> { throw new IllegalStateException("allMatch"); })));
        run("noneMatch", () -> System.out.print(Stream.of(1).noneMatch(x -> { throw new IllegalStateException("noneMatch"); })));
        run("reduce binary", () -> Stream.of(1, 2).reduce((a, b) -> { throw new IllegalStateException("reduce"); }));
        run("reduce id", () -> Stream.of(1).reduce(0, (a, b) -> { throw new IllegalStateException("reduceId"); }));
        run("reduce three", () -> Stream.of(1).reduce(0, (a, b) -> { throw new IllegalStateException("reduceThree"); }, Integer::sum));
        run("collect supplier", () -> Stream.<Integer>empty().collect(() -> { throw new IllegalStateException("supplier"); }, (l, x) -> { }, (a, b) -> { }));
        run("collect accumulator", () -> Stream.of(1).collect(() -> new ArrayList<Integer>(), (l, x) -> { throw new IllegalStateException("accumulator"); }, (a, b) -> { }));
        run("collector finisher", () -> Stream.of(1).collect(Collectors.collectingAndThen(Collectors.toList(), l -> { throw new IllegalStateException("finisher"); })));
        run("toMap key", () -> Stream.of(1).collect(Collectors.toMap(x -> { throw new IllegalStateException("key"); }, x -> x)));
        run("toMap value", () -> Stream.of(1).collect(Collectors.toMap(x -> x, x -> { throw new IllegalStateException("value"); })));
        run("toMap merge", () -> Stream.of(1, 3).collect(Collectors.toMap(x -> x % 2, x -> x, (a, b) -> { throw new IllegalStateException("merge"); })));
        run("groupingBy", () -> Stream.of(1).collect(Collectors.groupingBy(x -> { throw new IllegalStateException("grouping"); })));
        run("mapping", () -> Stream.of(1).collect(Collectors.mapping(x -> { throw new IllegalStateException("mapping"); }, Collectors.toList())));
        run("filtering", () -> Stream.of(1).collect(Collectors.filtering(x -> { throw new IllegalStateException("filtering"); }, Collectors.toList())));
        run("flatMapping", () -> Stream.of(1).collect(Collectors.flatMapping(x -> { throw new IllegalStateException("flatMapping"); }, Collectors.toList())));
        run("optional map", () -> Optional.of(1).map(x -> { throw new IllegalStateException("opt map"); }));
        run("optional filter", () -> Optional.of(1).filter(x -> { throw new IllegalStateException("opt filter"); }));
        run("optional flatMap", () -> Optional.of(1).flatMap(x -> { throw new IllegalStateException("opt flatMap"); }));
        run("optional or", () -> Optional.empty().or(() -> { throw new IllegalStateException("opt or"); }));
        run("optional orElseGet", () -> Optional.empty().orElseGet(() -> { throw new IllegalStateException("opt orElseGet"); }));
        run("optional ifPresent", () -> Optional.of(1).ifPresent(x -> { throw new IllegalStateException("opt ifPresent"); }));
        run("optional ifPresentOrElse", () -> Optional.of(1).ifPresentOrElse(x -> { throw new IllegalStateException("opt ifPresentOrElse"); }, () -> { }));
        run("optional orElseThrow", () -> Optional.empty().orElseThrow(() -> new IllegalStateException("opt orElseThrow")));
        run("int generate", () -> IntStream.generate(() -> { throw new IllegalStateException("int generate"); }).limit(1).sum());
        run("int map", () -> IntStream.of(1).map(x -> { throw new IllegalStateException("int map"); }).sum());
        run("int filter", () -> IntStream.of(1).filter(x -> { throw new IllegalStateException("int filter"); }).sum());
        run("int forEach", () -> IntStream.of(1).forEach(x -> { throw new IllegalStateException("int forEach"); }));
        run("int reduce", () -> IntStream.of(1, 2).reduce((a, b) -> { throw new IllegalStateException("int reduce"); }));
    }
}
