import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Grouping words by their sorted letters. */
class Anagrams {
    static String key(String word) {
        char[] cs = word.toCharArray();
        Arrays.sort(cs);
        return new String(cs);
    }

    static Map<String, List<String>> group(List<String> words) {
        Map<String, List<String>> groups = new HashMap<>();
        for (String w : words) groups.computeIfAbsent(key(w), k -> new ArrayList<>()).add(w);
        return groups;
    }

    static void print(Map<String, List<String>> groups) {
        List<String> keys = new ArrayList<>(groups.keySet());
        Collections.sort(keys);
        for (String k : keys) {
            List<String> g = groups.get(k);
            Collections.sort(g);
            System.out.println(k + " -> " + g);
        }
    }

    public static void main(String[] args) {
        List<String> words = List.of("listen", "silent", "enlist", "google", "gooegl", "cat", "act", "tac", "dog", "god", "a", "a", "abc", "cba", "bac", "xyz");
        Map<String, List<String>> groups = group(words);
        System.out.println(groups.size() + " " + groups.get(key("listen")) + " " + groups.containsKey("abc") + " " + groups.containsKey("ab"));
        print(groups);
        System.out.println("key " + key("listen") + " " + key("silent") + " " + key("") + " " + key("ba") + " " + key("ab"));
        Map<String, List<String>> empty = group(List.of());
        System.out.println(empty.isEmpty() + " " + empty.size());
        Map<String, List<String>> withEmpty = group(List.of("", "a", "", "aa", "aa"));
        System.out.println(withEmpty.size() + " " + withEmpty.get("") + " " + withEmpty.get("a") + " " + withEmpty.get("aa"));
        print(withEmpty);
        Map<String, List<String>> manual = new HashMap<>();
        for (String w : new String[] {"eat", "tea", "ate", "bat"}) {
            String k = key(w);
            List<String> list = manual.get(k);
            if (list == null) {
                list = new ArrayList<>();
                manual.put(k, list);
            }
            list.add(w);
        }
        print(manual);
        System.out.println(manual.get("aet").equals(List.of("eat", "tea", "ate")) + " " + manual.get("abt") + " " + manual.get("zzz"));
        System.out.println(groups.get(key("listen")).size() + " " + groups.get(key("cat")) + " " + groups.get("nope"));
    }
}
