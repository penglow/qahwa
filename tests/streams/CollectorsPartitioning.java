import java.util.*;
import java.util.stream.*;

/** partitioningBy with one and two arguments, including nested maps. */
class CollectorsPartitioning {
    public static void main(String[] args) {
        Map<Boolean, List<Integer>> parts = Stream.of(1, 2, 3, 4).collect(Collectors.partitioningBy(x -> x % 2 == 0));
        System.out.println("parts true " + parts.get(true) + " false " + parts.get(false)
                + " keys " + new TreeSet<>(parts.keySet()) + " size " + parts.size());
        Map<Boolean, List<Integer>> empty = Stream.<Integer>empty().collect(Collectors.partitioningBy(x -> x > 0));
        System.out.println("empty true " + empty.get(true) + " false " + empty.get(false));
        Map<Boolean, List<Integer>> one = Stream.of(5).collect(Collectors.partitioningBy(x -> x > 3));
        System.out.println("one true " + one.get(true) + " false " + one.get(false));
        Map<Boolean, List<Integer>> allTrue = Stream.of(2, 4).collect(Collectors.partitioningBy(x -> x > 0));
        System.out.println("all true " + allTrue.get(true) + " " + allTrue.get(false));

        Map<Boolean, Long> counts = Stream.of(1, 2, 3, 4, 5).collect(
                Collectors.partitioningBy(x -> x % 2 == 0, Collectors.counting()));
        System.out.println("counts " + new TreeMap<>(counts));
        Map<Boolean, Long> emptyCounts = Stream.<Integer>empty().collect(
                Collectors.partitioningBy(x -> x > 0, Collectors.counting()));
        System.out.println("empty counts " + new TreeMap<>(emptyCounts));
        Map<Boolean, List<String>> names = Stream.of("ann", "bob", "ada").collect(
                Collectors.partitioningBy(s -> s.startsWith("a"), Collectors.mapping(String::toUpperCase, Collectors.toList())));
        System.out.println("names true " + names.get(true) + " false " + names.get(false));
        Map<Boolean, Integer> sums = Stream.of(1, 2, 3, 4).collect(
                Collectors.partitioningBy(x -> x % 2 == 0, Collectors.summingInt(x -> x)));
        System.out.println("sums " + new TreeMap<>(sums));
        Map<Boolean, Double> avgs = Stream.of("a", "bb", "cc").collect(
                Collectors.partitioningBy(s -> s.length() > 1, Collectors.averagingInt(String::length)));
        System.out.println("avgs " + new TreeMap<>(avgs));

        Map<Boolean, Map<Integer, List<String>>> nested = List.of("ant", "ape", "bear", "bee", "cat").stream().collect(
                Collectors.partitioningBy(s -> "aeiou".indexOf(s.charAt(0)) >= 0,
                        Collectors.groupingBy(String::length, TreeMap::new, Collectors.toList())));
        System.out.println("nested true " + nested.get(true));
        System.out.println("nested false " + nested.get(false));
        Map<Boolean, Set<Integer>> sets = Stream.of(1, 2, 3, 4).collect(
                Collectors.partitioningBy(x -> x > 2, Collectors.toSet()));
        System.out.println("sets true " + new TreeSet<>(sets.get(true)) + " false " + new TreeSet<>(sets.get(false)));
        var varParts = Stream.of(1, 2, 3).collect(
                Collectors.partitioningBy(x -> x > 1, Collectors.toCollection(TreeSet::new)));
        System.out.println("var true " + varParts.get(true) + " false " + varParts.get(false));
    }
}
