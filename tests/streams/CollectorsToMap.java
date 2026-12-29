import java.util.*;
import java.util.function.*;
import java.util.stream.*;

/** The four toMap collectors: keys, values, merge functions, suppliers and failures. */
class CollectorsToMap {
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
        Map<String, Integer> lengths = Stream.of("a", "bb", "ccc").collect(Collectors.toMap(s -> s, String::length));
        System.out.println("toMap " + new TreeMap<>(lengths));
        System.out.println("toMap empty " + Stream.<String>empty().collect(Collectors.toMap(s -> s, s -> s.length())));
        System.out.println("toMap one " + Stream.of("x").collect(Collectors.toMap(s -> s, s -> 1)));

        Map<Integer, String> merged = Stream.of(1, 3, 2, 4).collect(Collectors.toMap(x -> x % 2, x -> "v" + x, (a, b) -> a + "+" + b));
        System.out.println("toMap merge " + new TreeMap<>(merged));
        Map<Integer, Integer> sums = Stream.of(1, 2, 3, 4).collect(Collectors.toMap(x -> x % 2, x -> x, Integer::sum));
        System.out.println("toMap merge sum " + new TreeMap<>(sums));
        System.out.println("toMap merge empty " + Stream.<Integer>empty().collect(Collectors.toMap(x -> x, x -> x, Integer::sum)));

        TreeMap<String, Integer> sortedMap = Stream.of("a", "bb", "c").collect(
                Collectors.toMap(s -> s, String::length, Integer::sum, TreeMap::new));
        System.out.println("toMap supplier tree " + sortedMap + " isTree " + (sortedMap instanceof TreeMap));
        Map<String, Integer> ordered = Stream.of("z", "a", "m").collect(
                Collectors.toMap(s -> s, s -> s.charAt(0) - 'a', Integer::sum, LinkedHashMap::new));
        System.out.println("toMap supplier linked " + ordered + " isLinked " + (ordered instanceof LinkedHashMap));
        Map<Integer, String> mergeFour = Stream.of("aa", "b", "ccc").collect(
                Collectors.toMap(String::length, s -> s, (a, b) -> a + "," + b, TreeMap::new));
        System.out.println("toMap four args " + mergeFour);

        Map<Integer, Integer> nullKey = Stream.of(1).collect(Collectors.toMap(x -> null, x -> x));
        System.out.println("toMap null key " + nullKey);
        run("toMap duplicate", () -> System.out.println(Stream.of(1, 3, 2).collect(Collectors.toMap(x -> x % 2, x -> "v" + x))));
        run("toMap null value", () -> System.out.println(Stream.of(1, 2).collect(Collectors.toMap(x -> x, x -> (String) null))));
        run("toMap null value merge", () -> System.out.println(Stream.of(1, 3).collect(Collectors.toMap(x -> x % 2, x -> (String) null, (a, b) -> "ok"))));
        Map<Integer, Integer> mergedFour = Stream.of(1, 3).collect(Collectors.toMap(x -> 1, x -> x, (a, b) -> a, TreeMap::new));
        System.out.println("toMap merge four " + mergedFour);
        System.out.println("toMap parallel " + new TreeMap<>(Stream.of(1, 2, 3, 4, 5).parallel().collect(
                Collectors.toMap(x -> x % 2, x -> x * 10, Integer::sum))));
    }
}
