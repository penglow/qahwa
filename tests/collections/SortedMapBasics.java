import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.SortedMap;
import java.util.TreeMap;

/** The methods of the `SortedMap` interface, called on a `TreeMap`. */
class SortedMapBasics {
    public static void main(String[] args) {
        SortedMap<String, Integer> m = new TreeMap<>();
        m.put("pear", 3);
        m.put("apple", 1);
        m.put("fig", 2);
        m.put("kiwi", 4);
        m.put("apple", 10);
        System.out.println(m + " " + m.size() + " " + m.isEmpty());
        System.out.println(m.get("fig") + " " + m.get("missing") + " " + m.getOrDefault("missing", 9) + " " + m.containsKey("kiwi") + " " + m.containsValue(10));

        System.out.println(m.firstKey() + " " + m.lastKey() + " " + (m.comparator() == null ? "natural" : "custom"));
        System.out.println(m.subMap("apple", "kiwi") + " " + m.headMap("fig") + " " + m.tailMap("fig"));
        System.out.println(m.keySet() + " " + m.values() + " " + m.entrySet());

        System.out.println(m.putIfAbsent("fig", 99) + " " + m.putIfAbsent("lime", 5) + " " + m);
        System.out.println(m.replace("fig", 20) + " " + m.replace("missing", 20) + " " + m.replace("apple", 10, 11) + " " + m.replace("apple", 99, 12) + " " + m);
        System.out.println(m.remove("fig", 20) + " " + m.remove("kiwi") + " " + m);
        System.out.println(m.computeIfAbsent("melon", k -> k.length()) + " " + m.computeIfAbsent("apple", k -> 0) + " " + m);
        System.out.println(m.computeIfPresent("melon", (k, v) -> v * 3) + " " + m.computeIfPresent("none", (k, v) -> 1) + " " + m);
        System.out.println(m.compute("melon", (k, v) -> v == null ? 1 : v + 1) + " " + m.compute("apple", (k, v) -> null) + " " + m);
        System.out.println(m.merge("melon", 5, Integer::sum) + " " + m.merge("new", 7, Integer::sum) + " " + m);

        StringBuilder sb = new StringBuilder();
        m.forEach((k, v) -> sb.append(k).append('=').append(v).append(';'));
        System.out.println(sb);
        m.replaceAll((k, v) -> v * 2);
        System.out.println("doubled " + m);

        SortedMap<String, Integer> custom = new TreeMap<>(Comparator.reverseOrder());
        custom.put("a", 1);
        custom.put("c", 3);
        custom.put("b", 2);
        System.out.println("descending " + custom + " " + (custom.comparator() == null ? "natural" : "custom") + " " + custom.firstKey() + " " + custom.lastKey());
        System.out.println(custom.headMap("b") + " " + custom.tailMap("b") + " " + custom.subMap("c", "a"));

        SortedMap<String, Integer> copy = new TreeMap<>(m);
        System.out.println("copy " + copy + " " + copy.equals(m) + " " + copy.hashCode() + " " + m.hashCode());
        TreeMap<String, Integer> backing = new TreeMap<>(m);
        SortedMap<String, Integer> sortedCopy = new TreeMap<>(backing);
        System.out.println("sorted copy " + sortedCopy + " " + sortedCopy.size());

        SortedMap<String, Integer> seq = new TreeMap<>(m);
        System.out.println("seq " + seq.firstEntry() + " " + seq.lastEntry() + " " + seq.reversed() + " " + seq.sequencedKeySet() + " " + seq.sequencedValues() + " " + seq.sequencedEntrySet());
        System.out.println("poll " + seq.pollFirstEntry() + " " + seq.pollLastEntry() + " " + seq);
        try { seq.putFirst("aa", 0); } catch (UnsupportedOperationException ex) { System.out.println("putFirst refused"); }
        try { seq.putLast("zz", 0); } catch (UnsupportedOperationException ex) { System.out.println("putLast refused"); }
        SortedMap<String, Integer> empty = new TreeMap<>();
        System.out.println(empty.isEmpty() + " " + empty.size() + " " + empty + " " + empty.headMap("x") + " " + empty.tailMap("x") + " " + empty.subMap("a", "z"));
        m.putAll(Map.of("one", 1, "two", 2));
        System.out.println("putAll " + m + " " + m.values());
        m.clear();
        System.out.println("cleared " + m + " " + m.isEmpty() + " " + m.keySet() + " " + m.entrySet());
        System.out.println(empty.equals(new TreeMap<>()) + " " + empty.keySet().equals(List.of()));
    }
}
