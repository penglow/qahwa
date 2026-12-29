import java.util.*;
import java.util.function.*;
import java.util.stream.*;

/** toList, toSet, counting, minBy, maxBy, joining, reducing and toCollection. */
class CollectorsBasics {
    public static void main(String[] args) {
        List<String> emptyList = Stream.<String>empty().collect(Collectors.toList());
        List<String> oneList = Stream.of("a").collect(Collectors.toList());
        List<Integer> manyList = Stream.of(1, 2, 3).collect(Collectors.toList());
        System.out.println("toList " + emptyList + " " + oneList + " " + manyList);
        List<Integer> mutable = Stream.of(1, 2).collect(Collectors.toList());
        mutable.add(3);
        System.out.println("toList mutable " + mutable);

        Set<String> set = Stream.of("a", "b", "a").collect(Collectors.toSet());
        System.out.println("toSet " + new TreeSet<>(set) + " size " + set.size());
        Set<Integer> emptySet = Stream.<Integer>empty().collect(Collectors.toSet());
        System.out.println("toSet empty " + emptySet + " one " + Stream.of(5).collect(Collectors.toSet()));

        System.out.println("counting " + Stream.<String>empty().collect(Collectors.counting())
                + " " + Stream.of("a").collect(Collectors.counting())
                + " " + Stream.of("a", "b", "c").collect(Collectors.counting()));
        long count = Stream.of(1, 2, 3, 4).collect(Collectors.counting());

        Optional<String> shortest = Stream.of("bb", "a", "ccc").collect(Collectors.minBy(Comparator.comparingInt(String::length)));
        Optional<String> longest = Stream.of("bb", "a", "ccc").collect(Collectors.maxBy(Comparator.comparingInt(String::length)));
        System.out.println("minBy maxBy " + shortest + " " + longest + " " + count);
        System.out.println("minBy maxBy empty " + Stream.<Integer>empty().collect(Collectors.minBy(Integer::compare))
                + " " + Stream.<Integer>empty().collect(Collectors.maxBy(Integer::compare)));
        System.out.println("minBy one " + Stream.of(7).collect(Collectors.minBy(Integer::compare)));

        String plain = Stream.of("a", "b", "c").collect(Collectors.joining());
        String separated = Stream.of("a", "b", "c").collect(Collectors.joining(", "));
        String decorated = Stream.of("a", "b", "c").collect(Collectors.joining("-", "<", ">"));
        System.out.println("joining " + plain + " | " + separated + " | " + decorated);
        System.out.println("joining empty " + Stream.<String>empty().collect(Collectors.joining(", ", "[", "]")));
        System.out.println("joining one " + Stream.of("x").collect(Collectors.joining("+")));
        System.out.println("joining mapped " + Stream.of(1, 2, 3).map(String::valueOf).collect(Collectors.joining("/")));

        Optional<Integer> reduced = Stream.of(1, 2, 3, 4).collect(Collectors.reducing((a, b) -> a + b));
        System.out.println("reducing " + reduced + " empty " + Stream.<Integer>empty().collect(Collectors.reducing((a, b) -> a + b)));
        System.out.println("reducing one " + Stream.of(5).collect(Collectors.reducing((a, b) -> a + b)));
        int sum = Stream.of(1, 2, 3).collect(Collectors.reducing(10, (a, b) -> a + b));
        int emptySum = Stream.<Integer>empty().collect(Collectors.reducing(10, (a, b) -> a + b));
        System.out.println("reducing id " + sum + " " + emptySum);
        String joined = Stream.of("a", "bb", "ccc").collect(Collectors.reducing("", s -> String.valueOf(s.length()), (a, b) -> a + ":" + b));
        System.out.println("reducing three " + joined);
        System.out.println("reducing three empty " + Stream.<String>empty().collect(Collectors.reducing(0, String::length, (a, b) -> a + b)));

        TreeSet<String> tree = Stream.of("c", "a", "b").collect(Collectors.toCollection(TreeSet::new));
        ArrayList<String> array = Stream.of("b", "a", "b").collect(Collectors.toCollection(ArrayList::new));
        System.out.println("toCollection tree " + tree + " array " + array);
        System.out.println("toCollection empty " + Stream.<String>empty().collect(Collectors.toCollection(TreeSet::new)));
    }
}
