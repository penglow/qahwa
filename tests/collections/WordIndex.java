import java.util.Map;
import java.util.TreeMap;
import java.util.TreeSet;

/** A word index from line numbers to words with `TreeMap` and `TreeSet`. */
class WordIndex {
    static TreeMap<String, TreeSet<Integer>> index = new TreeMap<>();

    static void addLine(int line, String text) {
        String cleaned = text.toLowerCase();
        StringBuilder word = new StringBuilder();
        for (int i = 0; i <= cleaned.length(); i++) {
            char c = i < cleaned.length() ? cleaned.charAt(i) : ' ';
            if (c >= 'a' && c <= 'z') {
                word.append(c);
            } else if (word.length() > 0) {
                String key = word.toString();
                index.computeIfAbsent(key, k -> new TreeSet<>()).add(line);
                word.setLength(0);
            }
        }
    }

    public static void main(String[] args) {
        String[] lines = {
            "The quick brown fox",
            "jumps over the lazy dog",
            "The dog barks and the fox runs",
            "Quick quick brown dog"
        };
        for (int i = 0; i < lines.length; i++) {
            addLine(i + 1, lines[i]);
        }
        System.out.println("word count " + index.size());
        for (Map.Entry<String, TreeSet<Integer>> entry : index.entrySet()) {
            System.out.println(entry.getKey() + " -> " + entry.getValue());
        }
        System.out.println("fox " + index.get("fox") + " the " + index.get("the"));
        System.out.println("lookup cat " + index.getOrDefault("cat", new TreeSet<>()));
        System.out.println("first word " + index.firstKey() + " last word " + index.lastKey());
        System.out.println("words before dog " + index.headMap("dog") + " from dog " + index.tailMap("dog"));
        System.out.println("floor k " + index.floorKey("k") + " ceiling k " + index.ceilingKey("k"));
        System.out.println("higher quick " + index.higherKey("quick") + " lower quick " + index.lowerKey("quick"));

        TreeMap<Integer, TreeSet<String>> byLine = new TreeMap<>();
        for (Map.Entry<String, TreeSet<Integer>> entry : index.entrySet()) {
            for (int line : entry.getValue()) {
                byLine.computeIfAbsent(line, k -> new TreeSet<>()).add(entry.getKey());
            }
        }
        System.out.println("by line:");
        for (Map.Entry<Integer, TreeSet<String>> entry : byLine.entrySet()) {
            System.out.println("line " + entry.getKey() + ": " + entry.getValue());
        }
        index.remove("brown");
        index.get("the").remove(3);
        System.out.println("after edits " + index);
        System.out.println("empty line? " + index.containsKey("") + " size " + index.size());
    }
}
