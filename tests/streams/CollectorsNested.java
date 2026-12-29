import java.util.*;
import java.util.stream.*;

/** mapping, filtering, flatMapping, collectingAndThen, teeing and nested collectors. */
class CollectorsNested {
    public static void main(String[] args) {
        List<Integer> lengths = Stream.of("a", "bb", "ccc").collect(Collectors.mapping(String::length, Collectors.toList()));
        System.out.println("mapping " + lengths + " empty "
                + Stream.<String>empty().collect(Collectors.mapping(String::length, Collectors.toList())));
        Map<String, List<Integer>> byLetter = Stream.of("ant", "ape", "bee").collect(
                Collectors.groupingBy(s -> s.substring(0, 1), TreeMap::new,
                        Collectors.mapping(String::length, Collectors.toList())));
        System.out.println("mapping group " + byLetter);

        List<Integer> evens = Stream.of(1, 2, 3, 4).collect(Collectors.filtering(x -> x % 2 == 0, Collectors.toList()));
        System.out.println("filtering " + evens + " none " + Stream.of(1, 3).collect(Collectors.filtering(x -> x > 5, Collectors.toList())));
        System.out.println("filtering empty " + Stream.<Integer>empty().collect(Collectors.filtering(x -> true, Collectors.toList())));
        Map<Integer, List<String>> filtered = Stream.of("a", "bb", "ccc", "dd").collect(
                Collectors.groupingBy(String::length, TreeMap::new,
                        Collectors.filtering(s -> s.length() > 1, Collectors.toList())));
        System.out.println("filtering group " + filtered);

        List<String> flat = Stream.of(List.of("a", "b"), List.<String>of(), List.of("c")).collect(
                Collectors.flatMapping(l -> l.stream(), Collectors.toList()));
        System.out.println("flatMapping " + flat + " empty "
                + Stream.<List<String>>empty().collect(Collectors.flatMapping(List::stream, Collectors.toList())));
        Map<Character, List<String>> flatGroup = Stream.of("ab", "cd").collect(
                Collectors.groupingBy(s -> s.charAt(0), TreeMap::new,
                        Collectors.flatMapping(s -> s.chars().mapToObj(c -> String.valueOf((char) c)), Collectors.toList())));
        System.out.println("flatMapping group " + flatGroup);

        Integer size = Stream.of(1, 2, 3).collect(Collectors.collectingAndThen(Collectors.counting(), Long::intValue));
        String wrapped = Stream.of("a", "b").collect(
                Collectors.collectingAndThen(Collectors.joining(","), s -> "[" + s + "]"));
        System.out.println("collectingAndThen " + size + " " + wrapped + " empty "
                + Stream.<String>empty().collect(Collectors.collectingAndThen(Collectors.joining(","), s -> "[" + s + "]")));
        Map<Integer, Integer> countsByLength = Stream.of("a", "bb", "c", "dd").collect(
                Collectors.groupingBy(String::length, TreeMap::new,
                        Collectors.collectingAndThen(Collectors.counting(), Long::intValue)));
        System.out.println("collectingAndThen group " + countsByLength);

        double avg = Stream.of(1, 2, 3, 4).collect(
                Collectors.teeing(Collectors.summingInt(x -> x), Collectors.counting(), (sum, count) -> sum / (double) count));
        String extremes = Stream.of(3, 1, 4).collect(
                Collectors.teeing(Collectors.minBy(Integer::compare), Collectors.maxBy(Integer::compare),
                        (lo, hi) -> lo.get() + ".." + hi.get()));
        String emptyTee = Stream.<String>empty().collect(
                Collectors.teeing(Collectors.counting(), Collectors.joining(","), (c, s) -> c + ":" + s));
        System.out.println("teeing avg " + avg + " extremes " + extremes + " empty " + emptyTee);
        Map<String, String> teeGroup = Stream.of("ant", "ape", "bear").collect(
                Collectors.groupingBy(s -> s.substring(0, 1), TreeMap::new,
                        Collectors.teeing(Collectors.counting(), Collectors.joining("+"), (c, s) -> c + "=" + s)));
        System.out.println("teeing group " + teeGroup);

        Map<Integer, TreeSet<String>> sets = Stream.of("bb", "aa", "c", "ab").collect(
                Collectors.groupingBy(String::length, Collectors.toCollection(TreeSet::new)));
        System.out.println("toCollection group " + new TreeMap<>(sets));

        Map<Integer, Map<Boolean, List<String>>> deep = List.of("ant", "ape", "bear", "bee", "cat").stream().collect(
                Collectors.groupingBy(String::length, TreeMap::new,
                        Collectors.partitioningBy(s -> "aeiou".indexOf(s.charAt(0)) >= 0,
                                Collectors.mapping(String::toUpperCase, Collectors.toList()))));
        for (Map.Entry<Integer, Map<Boolean, List<String>>> e : deep.entrySet()) {
            System.out.println("deep " + e.getKey() + " true=" + e.getValue().get(true) + " false=" + e.getValue().get(false));
        }
        var deepVar = Stream.of(1, 2, 3, 4).collect(
                Collectors.groupingBy(x -> x % 2, TreeMap::new,
                        Collectors.mapping(x -> x * 10, Collectors.collectingAndThen(Collectors.toList(), l -> l.toString()))));
        System.out.println("deep var " + deepVar);
    }
}
