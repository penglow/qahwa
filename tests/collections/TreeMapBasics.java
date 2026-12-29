import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.SortedMap;
import java.util.TreeMap;

/** The constructors and the ordinary methods of `TreeMap`. */
class TreeMapBasics {
    public static void main(String[] args) {
        TreeMap<String, Integer> m = new TreeMap<>();
        m.put("banana", 2);
        m.put("apple", 1);
        m.put("cherry", 3);
        m.put("date", 4);
        m.put("apple", 10);
        System.out.println(m + " " + m.size() + " " + m.isEmpty());
        System.out.println(m.get("cherry") + " " + m.get("missing") + " " + m.getOrDefault("missing", 99));
        System.out.println(m.containsKey("date") + " " + m.containsKey("x") + " " + m.containsValue(10) + " " + m.containsValue(99));
        System.out.println(m.firstKey() + " " + m.lastKey() + " " + (m.comparator() == null ? "natural" : "custom"));
        System.out.println(m.keySet() + " " + m.values() + " " + m.entrySet());

        System.out.println(m.remove("banana") + " " + m.remove("banana") + " " + m);
        System.out.println(m.remove("cherry", 3) + " " + m.remove("date", 5) + " " + m);
        m.putIfAbsent("date", 4);
        m.putIfAbsent("date", 40);
        m.replace("apple", 11);
        m.replace("date", 4, 40);
        m.computeIfAbsent("fig", k -> k.length());
        m.computeIfPresent("fig", (k, v) -> v * 10);
        m.compute("grape", (k, v) -> v == null ? 7 : v + 1);
        m.merge("apple", 1, Integer::sum);
        System.out.println("updated " + m);

        StringBuilder sb = new StringBuilder();
        m.forEach((k, v) -> sb.append(k).append(':').append(v).append(' '));
        System.out.println(sb);
        m.replaceAll((k, v) -> v + k.length());
        System.out.println("replaced " + m);

        Map.Entry<String, Integer> entry = m.entrySet().iterator().next();
        System.out.println("entry " + entry + " " + entry.setValue(-1) + " " + m);
        m.entrySet().removeIf(e -> e.getValue() < 0);
        System.out.println("after removeIf " + m);

        TreeMap<String, Integer> copy = new TreeMap<>(m);
        System.out.println("copy " + copy + " " + copy.equals(m) + " " + copy.hashCode() + " " + m.hashCode());
        copy.clear();
        System.out.println("cleared copy " + copy.isEmpty() + " " + copy + " " + m);

        LinkedHashMap<String, Integer> linked = new LinkedHashMap<>();
        linked.put("z", 26);
        linked.put("a", 1);
        linked.put("m", 13);
        TreeMap<String, Integer> fromMap = new TreeMap<>(linked);
        System.out.println("from map " + fromMap);
        SortedMap<String, Integer> sorted = new TreeMap<>(Comparator.reverseOrder());
        sorted.put("b", 2);
        sorted.put("c", 3);
        TreeMap<String, Integer> fromSorted = new TreeMap<>(sorted);
        System.out.println("from sorted " + fromSorted + " map " + (fromSorted.comparator() == null ? "natural" : "custom"));

        TreeMap<Integer, String> byLength = new TreeMap<>((a, b) -> {
            int cmp = Integer.compare(a, b);
            return cmp != 0 ? cmp : -1;
        });
        byLength.put(3, "three");
        byLength.put(1, "one");
        byLength.put(2, "two");
        System.out.println("custom " + byLength + " first " + byLength.firstEntry() + " last " + byLength.lastEntry());

        @SuppressWarnings("unchecked")
        TreeMap<String, Integer> clone = (TreeMap<String, Integer>) m.clone();
        clone.put("clone", 0);
        System.out.println("clone " + clone.containsKey("clone") + " " + m.containsKey("clone") + " " + clone.size() + " " + m.size());

        TreeMap<String, Integer> putAll = new TreeMap<>();
        putAll.putAll(m);
        System.out.println("putAll " + putAll + " " + new ArrayList<>(putAll.keySet()));
        List<Map.Entry<String, Integer>> list = new ArrayList<>(putAll.entrySet());
        System.out.println("list " + list.get(0) + " " + list.get(list.size() - 1));
        TreeMap<String, Integer> empty = new TreeMap<>();
        System.out.println(empty.equals(new TreeMap<>()) + " " + empty.toString() + " " + empty.keySet() + " " + empty.values());
    }
}
