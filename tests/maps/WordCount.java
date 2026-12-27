import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Counting words with a map, then printing them in sorted orders. */
class WordCount {
    static Map<String, Integer> count(String text) {
        Map<String, Integer> counts = new HashMap<>();
        if (text.trim().isEmpty()) return counts;
        for (String w : text.trim().split("\\s+")) {
            counts.merge(w.toLowerCase(), 1, Integer::sum);
        }
        return counts;
    }

    static void show(Map<String, Integer> counts) {
        List<String> keys = new ArrayList<>(counts.keySet());
        Collections.sort(keys);
        StringBuilder sb = new StringBuilder();
        for (String k : keys) sb.append(k).append('=').append(counts.get(k)).append(' ');
        System.out.println(sb.toString().trim());
    }

    public static void main(String[] args) {
        String text = "the cat and the hat and the bat";
        Map<String, Integer> c = count(text);
        System.out.println(c.size() + " " + c.get("the") + " " + c.get("cat") + " " + c.getOrDefault("dog", 0) + " " + c.containsKey("and"));
        show(c);
        List<Map.Entry<String, Integer>> entries = new ArrayList<>(c.entrySet());
        entries.sort((a, b) -> {
            int byCount = b.getValue() - a.getValue();
            return byCount != 0 ? byCount : a.getKey().compareTo(b.getKey());
        });
        System.out.println(entries);

        Map<String, Integer> c2 = count("  One two   TWO three one ONE four  ");
        show(c2);
        System.out.println(c2 + " " + c2.size());

        Map<String, Integer> empty = count("   ");
        System.out.println(empty.size() + " " + empty.isEmpty() + " " + empty);
        Map<String, Integer> single = count("solo");
        System.out.println(single + " " + single.get("solo"));
        Map<String, Integer> c3 = new HashMap<>();
        for (String w : "a b c a b a".split(" ")) c3.put(w, c3.getOrDefault(w, 0) + 1);
        show(c3);
        c3.compute("b", (k, v) -> null);
        show(c3);
        System.out.println(c3.getOrDefault("b", -1) + " " + c3.size());
        Map<String, Integer> c4 = new HashMap<>();
        c4.put("x", 1);
        System.out.println(c4.merge("x", 10, (a, b) -> a + b) + " " + c4.merge("y", 5, (a, b) -> a + b) + " " + c4);
    }
}
