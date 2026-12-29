import java.util.*;
import java.util.stream.*;

/** Flattening nested lists and arrays with flatMap and mapMulti. */
class Flatten {
    public static void main(String[] args) {
        List<List<String>> words = List.of(
                List.of("red", "blue"),
                List.of(),
                List.of("green", "red"),
                List.of("blue"));
        List<String> all = words.stream().flatMap(List::stream).collect(Collectors.toList());
        System.out.println("all " + all);
        System.out.println("distinct sorted " + words.stream().flatMap(List::stream).distinct().sorted().collect(Collectors.toList()));
        System.out.println("count " + words.stream().flatMap(List::stream).count());
        System.out.println("lengths " + words.stream().flatMap(List::stream).mapToInt(String::length).boxed().collect(Collectors.toList()));
        System.out.println("long names " + words.stream().flatMap(List::stream).filter(s -> s.length() > 3).sorted().collect(Collectors.joining(",")));
        System.out.println("empty outer " + Stream.<List<String>>empty().flatMap(List::stream).count());

        List<int[]> rows = List.of(new int[]{1, 2}, new int[]{3}, new int[]{4, 5, 6});
        int[] flatInts = rows.stream().flatMapToInt(Arrays::stream).toArray();
        System.out.println("flat ints " + Arrays.toString(flatInts) + " sum " + rows.stream().flatMapToInt(Arrays::stream).sum());
        List<Integer> flatBoxed = rows.stream().flatMapToInt(Arrays::stream).boxed().collect(Collectors.toList());
        System.out.println("flat boxed " + flatBoxed);

        List<List<List<Integer>>> cube = List.of(
                List.of(List.of(1, 2), List.of(3)),
                List.of(List.of(), List.of(4, 5)));
        List<Integer> twice = cube.stream()
                .flatMap(Collection::stream)
                .flatMap(Collection::stream)
                .collect(Collectors.toList());
        System.out.println("twice " + twice + " sum " + cube.stream().flatMap(Collection::stream).flatMap(Collection::stream).mapToInt(Integer::intValue).sum());

        List<Integer> multi = Stream.of(List.of(1, 2), List.of(3), List.of(4, 5))
                .<Integer>mapMulti((list, out) -> {
                    for (Integer x : list) out.accept(x);
                })
                .collect(Collectors.toList());
        System.out.println("mapMulti " + multi);
        List<String> pairs = Stream.of(1, 2, 3).<String>mapMulti((x, out) -> {
            out.accept("a" + x);
            if (x % 2 == 1) out.accept("b" + x);
        }).collect(Collectors.toList());
        System.out.println("mapMulti pairs " + pairs);
        System.out.println("grouped by first letter " + List.of("ant", "ape", "bee", "bat").stream()
                .collect(Collectors.groupingBy(s -> s.substring(0, 1), TreeMap::new, Collectors.toList())));
        System.out.println("flatten map values " + List.of(Map.of("a", 1), Map.of("b", 2)).stream()
                .flatMap(m -> m.entrySet().stream())
                .map(e -> e.getKey() + "=" + e.getValue())
                .sorted()
                .collect(Collectors.toList()));
    }
}
