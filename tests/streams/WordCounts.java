import java.util.*;
import java.util.stream.*;

/** Counting words with streams and maps, printed in a stable order. */
class WordCounts {
    static Map<String, Integer> count(String text) {
        Map<String, Integer> counts = new TreeMap<>();
        if (text.isBlank()) return counts;
        for (String word : text.trim().toLowerCase().split("\\s+")) {
            counts.merge(word, 1, Integer::sum);
        }
        return counts;
    }

    static List<String> byFrequency(Map<String, Integer> counts) {
        return counts.entrySet().stream()
                .sorted((a, b) -> {
                    int byCount = b.getValue() - a.getValue();
                    return byCount != 0 ? byCount : a.getKey().compareTo(b.getKey());
                })
                .map(e -> e.getKey() + "=" + e.getValue())
                .collect(Collectors.toList());
    }

    public static void main(String[] args) {
        String text = "the cat and the hat and the bat and the cat";
        Map<String, Integer> counts = count(text);
        System.out.println("counts " + counts);
        System.out.println("size " + counts.size() + " the " + counts.get("the") + " missing " + counts.getOrDefault("dog", 0));
        System.out.println("by frequency " + byFrequency(counts));
        List<String> top = counts.entrySet().stream()
                .sorted(Map.Entry.<String, Integer>comparingByValue().reversed().thenComparing(Map.Entry.comparingByKey()))
                .map(Map.Entry::getKey)
                .limit(2)
                .collect(Collectors.toList());
        System.out.println("top two " + top);
        Optional<Map.Entry<String, Integer>> best = counts.entrySet().stream()
                .max(Comparator.comparingInt(Map.Entry::getValue));
        System.out.println("best " + best.map(Map.Entry::getKey).orElse("none"));

        Map<String, Integer> fromList = List.of("red", "blue", "red", "green", "blue", "red").stream()
                .collect(Collectors.groupingBy(w -> w, Collectors.summingInt(w -> 1)));
        System.out.println("grouped " + new TreeMap<>(fromList));
        Map<String, Long> counted = List.of("a", "b", "a").stream()
                .collect(Collectors.groupingBy(w -> w, TreeMap::new, Collectors.counting()));
        System.out.println("grouped counting " + counted);
        System.out.println("empty " + count("   "));
        System.out.println("one " + count("solo"));
        String[] words = "a b c a b a".split(" ");
        long distinct = Arrays.stream(words).distinct().count();
        System.out.println("distinct " + distinct + " total " + words.length);
    }
}
