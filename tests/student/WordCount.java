// Uses: HashMap, TreeMap, String methods, merge
import java.util.*;
public class WordCount {
    public static void main(String[] args) {
        String text = "the cat sat on the mat. The dog sat on the log!";
        String[] words = text.toLowerCase().split("[^a-z]+");
        Map<String, Integer> hash = new HashMap<>();
        for (String w : words) {
            hash.put(w, hash.getOrDefault(w, 0) + 1);
        }
        System.out.println(hash);
        TreeMap<String, Integer> tree = new TreeMap<>();
        for (String w : words) tree.merge(w, 1, Integer::sum);
        for (Map.Entry<String, Integer> e : tree.entrySet()) {
            System.out.println(e.getKey() + "=" + e.getValue());
        }
        System.out.println(tree.firstKey() + " " + tree.lastKey());
        System.out.println(tree.ceilingKey("e") + " " + tree.floorKey("e"));
        System.out.println(tree.headMap("on"));
    }
}
