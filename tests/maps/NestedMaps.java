import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Maps whose values are lists or maps, sets of lists, lists of maps and maps as keys. */
class NestedMaps {
    public static void main(String[] args) {
        Map<String, List<Integer>> groups = new HashMap<>();
        String[] words = {"ant", "bee", "cow", "ape", "bat", "cat"};
        for (int i = 0; i < words.length; i++) {
            String w = words[i];
            groups.computeIfAbsent(w.substring(0, 1), k -> new ArrayList<>()).add(w.length() + i);
        }
        System.out.println(groups + " " + groups.size() + " " + groups.get("a") + " " + groups.getOrDefault("z", new ArrayList<>()));
        groups.computeIfAbsent("b", k -> new ArrayList<>()).add(99);
        System.out.println(groups.get("b") + " " + groups.get("a").size());

        Map<Character, Map<String, Integer>> scores = new HashMap<>();
        String[] names = {"ann", "bob", "amy", "ben", "cat"};
        for (String n : names) {
            char c = n.charAt(0);
            scores.computeIfAbsent(c, x -> new HashMap<>()).merge(n, 1, Integer::sum);
        }
        scores.get('a').merge("ann", 4, Integer::sum);
        scores.get('b').computeIfAbsent("bill", k -> 0);
        scores.get('c').put("cat", null);
        System.out.println(scores);
        System.out.println(scores.get('a') + " " + scores.get('b').get("bill") + " " + scores.containsKey('d') + " " + scores.get('z'));
        for (char c : new char[] {'a', 'b', 'c'}) {
            for (Map.Entry<String, Integer> e : scores.get(c).entrySet()) System.out.println(c + " " + e.getKey() + " " + e.getValue());
        }
        scores.computeIfAbsent('a', x -> new HashMap<>()).put("al", 2);
        Map<String, Map<String, List<Integer>>> deep = new HashMap<>();
        deep.computeIfAbsent("top", k -> new HashMap<>()).computeIfAbsent("inner", k -> new ArrayList<>()).add(7);
        deep.get("top").get("inner").add(8);
        System.out.println(deep);

        Set<List<Integer>> setOfLists = new HashSet<>();
        System.out.println(setOfLists.add(List.of(1, 2)) + " " + setOfLists.add(new ArrayList<>(List.of(1, 2))) + " " + setOfLists.add(List.of(2, 1)) + " " + setOfLists.size());
        List<Integer> changing = new ArrayList<>(List.of(5, 6));
        setOfLists.add(changing);
        changing.add(7);
        System.out.println(setOfLists.size() + " " + setOfLists.contains(List.of(5, 6)) + " " + setOfLists.contains(List.of(5, 6, 7)) + " " + setOfLists.contains(changing) + " " + setOfLists.remove(List.of(1, 2)) + " " + setOfLists.size());
        System.out.println(setOfLists + " " + new HashSet<>(List.of(List.of(1, 2), List.of(1, 2), List.of(2, 1), List.of())));

        Map<String, Integer> m1 = new HashMap<>();
        m1.put("a", 1);
        m1.put("b", 2);
        Map<String, Integer> m2 = new HashMap<>();
        m2.put("b", 2);
        m2.put("a", 1);
        List<Map<String, Integer>> listOfMaps = new ArrayList<>();
        listOfMaps.add(m1);
        listOfMaps.add(m2);
        listOfMaps.add(new HashMap<>());
        System.out.println(listOfMaps + " " + listOfMaps.size() + " " + listOfMaps.contains(m2) + " " + listOfMaps.get(0).equals(listOfMaps.get(1)) + " " + listOfMaps.indexOf(new HashMap<>()));

        Map<Map<String, Integer>, String> mapKeys = new HashMap<>();
        mapKeys.put(m1, "first");
        mapKeys.put(new HashMap<>(), "empty");
        System.out.println(mapKeys.size() + " " + mapKeys.get(m2) + " " + mapKeys.get(new HashMap<>()) + " " + mapKeys.containsKey(new HashMap<>(Map.of("a", 1))) + " " + mapKeys.containsKey(m1));
        m1.put("c", 3);
        System.out.println(mapKeys.get(m1) + " " + mapKeys.size() + " " + mapKeys.containsValue("first"));
    }
}
