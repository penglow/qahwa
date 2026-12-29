import java.util.*;
import java.util.stream.*;

/** groupingBy with one, two and three arguments and map suppliers. */
class CollectorsGrouping {
    public static void main(String[] args) {
        List<String> words = List.of("bb", "a", "ccc", "dd", "eeeee");
        Map<Integer, List<String>> byLength = words.stream().collect(Collectors.groupingBy(String::length));
        System.out.println("groupingBy " + new TreeMap<>(byLength));
        System.out.println("groupingBy empty " + Stream.<String>empty().collect(Collectors.groupingBy(String::length)));
        System.out.println("groupingBy one " + Stream.of("solo").collect(Collectors.groupingBy(String::length)));

        Map<Integer, Long> counts = words.stream().collect(Collectors.groupingBy(String::length, Collectors.counting()));
        System.out.println("groupingBy counting " + new TreeMap<>(counts));
        Map<Integer, List<String>> upper = words.stream().collect(
                Collectors.groupingBy(String::length, Collectors.mapping(String::toUpperCase, Collectors.toList())));
        System.out.println("groupingBy mapping " + new TreeMap<>(upper));
        Map<Integer, Integer> sumLengths = words.stream().collect(
                Collectors.groupingBy(String::length, Collectors.summingInt(s -> s.length() * 2)));
        System.out.println("groupingBy summing " + new TreeMap<>(sumLengths));
        Map<Integer, Double> averages = words.stream().collect(
                Collectors.groupingBy(String::length, Collectors.averagingInt(s -> s.charAt(0))));
        System.out.println("groupingBy averaging " + new TreeMap<>(averages));

        Map<Integer, Long> treeGrouped = words.stream().collect(
                Collectors.groupingBy(String::length, TreeMap::new, Collectors.counting()));
        System.out.println("groupingBy tree " + treeGrouped + " isTree " + (treeGrouped instanceof TreeMap));
        Map<Integer, List<String>> linkedGrouped = List.of("bb", "a", "ccc", "dd").stream().collect(
                Collectors.groupingBy(String::length, LinkedHashMap::new, Collectors.toList()));
        System.out.println("groupingBy linked " + linkedGrouped + " isLinked " + (linkedGrouped instanceof LinkedHashMap));
        System.out.println("groupingBy tree empty " + Stream.<String>empty().collect(
                Collectors.groupingBy(String::length, TreeMap::new, Collectors.counting())));

        Map<Integer, Map<Character, List<String>>> nested = words.stream().collect(
                Collectors.groupingBy(String::length, TreeMap::new,
                        Collectors.groupingBy(s -> s.charAt(0), TreeMap::new, Collectors.toList())));
        System.out.println("groupingBy nested " + nested);
        var byLetter = List.of("apple", "avocado", "banana", "blueberry", "cherry").stream().collect(
                Collectors.groupingBy(s -> s.substring(0, 1), TreeMap::new,
                        Collectors.mapping(String::length, Collectors.toList())));
        System.out.println("groupingBy first letter " + byLetter);
        Map<Integer, List<String>> explicit = new ArrayList<>(List.of("x", "yy", "zz")).stream().collect(
                Collectors.groupingBy(String::length, Collectors.mapping(s -> s + "!", Collectors.toList())));
        System.out.println("groupingBy explicit type " + new TreeMap<>(explicit));
        Map<Integer, Long> filterGrouped = List.of(1, 2, 3, 4, 5).stream().collect(
                Collectors.groupingBy(x -> x % 2, TreeMap::new, Collectors.filtering(x -> x > 2, Collectors.counting())));
        System.out.println("groupingBy filtering " + filterGrouped);
    }
}
