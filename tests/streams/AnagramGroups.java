import java.util.*;
import java.util.stream.*;

/** Grouping words that are anagrams with groupingBy and sorted characters. */
class AnagramGroups {
    static String key(String word) {
        char[] letters = word.toLowerCase().toCharArray();
        Arrays.sort(letters);
        return new String(letters);
    }

    static Map<String, List<String>> groups(List<String> words) {
        return words.stream().collect(
                Collectors.groupingBy(AnagramGroups::key, TreeMap::new, Collectors.toList()));
    }

    public static void main(String[] args) {
        List<String> words = List.of("eat", "tea", "tan", "ate", "nat", "bat", "tab");
        Map<String, List<String>> groups = groups(words);
        System.out.println("groups " + groups);
        System.out.println("group count " + groups.size());
        List<List<String>> repeated = groups.values().stream()
                .filter(g -> g.size() > 1)
                .collect(Collectors.toList());
        System.out.println("repeated " + repeated);
        long groupedWords = repeated.stream().mapToInt(List::size).sum();
        System.out.println("words in repeated groups " + groupedWords);
        List<String> keys = words.stream().map(AnagramGroups::key).sorted().distinct().collect(Collectors.toList());
        System.out.println("keys " + keys);
        Map<String, Long> counts = words.stream().collect(
                Collectors.groupingBy(AnagramGroups::key, TreeMap::new, Collectors.counting()));
        System.out.println("counts " + counts);
        String largestKey = counts.entrySet().stream()
                .max(Comparator.comparingLong(Map.Entry::getValue))
                .map(Map.Entry::getKey)
                .orElse("none");
        System.out.println("largest key " + largestKey);
        List<String> sizes = groups.entrySet().stream()
                .map(e -> e.getKey() + ":" + e.getValue().size())
                .collect(Collectors.toList());
        System.out.println("sizes " + sizes);
        System.out.println("mixed case " + groups(List.of("Listen", "Silent", "enlist", "google")));
        System.out.println("empty " + groups(List.of()));
        System.out.println("one " + groups(List.of("solo")));
        List<String> noAnagrams = List.of("cat", "dog", "bird");
        long shared = noAnagrams.stream().collect(Collectors.groupingBy(AnagramGroups::key, Collectors.counting()))
                .values().stream().filter(n -> n > 1).count();
        System.out.println("shared " + shared);
    }
}
