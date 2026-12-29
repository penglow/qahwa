import java.util.ArrayList;
import java.util.Arrays;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.SequencedMap;
import java.util.SequencedSet;
import java.util.Set;

/** Calls through the `SequencedMap` and `SequencedSet` interface types. */
class SequencedInterfaces {
    public static void main(String[] args) {
        SequencedMap<String, Integer> m = new LinkedHashMap<>();
        m.put("b", 2);
        m.put("c", 3);
        m.putFirst("a", 1);
        m.putLast("d", 4);
        System.out.println(m + " " + m.size() + " " + m.isEmpty());
        System.out.println(m.get("a") + " " + m.getOrDefault("z", 9) + " " + m.containsKey("b") + " " + m.containsValue(3));
        System.out.println(m.firstEntry() + " " + m.lastEntry());
        m.putIfAbsent("e", 5);
        m.replace("a", 10);
        m.replace("b", 2, 20);
        m.remove("c", 3);
        m.computeIfAbsent("f", k -> 6);
        m.computeIfPresent("e", (k, v) -> v * 2);
        m.compute("d", (k, v) -> v + 1);
        m.merge("a", 5, Integer::sum);
        System.out.println("updated " + m);
        StringBuilder sb = new StringBuilder();
        m.forEach((k, v) -> sb.append(k).append('=').append(v).append(' '));
        System.out.println(sb);
        System.out.println(m.sequencedKeySet() + " " + m.sequencedValues() + " " + m.sequencedEntrySet());
        SequencedMap<String, Integer> backwards = m.reversed();
        System.out.println("reversed " + backwards + " " + backwards.firstEntry() + " " + backwards.lastEntry());
        System.out.println("poll first " + backwards.pollFirstEntry() + " last " + backwards.pollLastEntry() + " " + m);
        m.replaceAll((k, v) -> v + 1);
        m.putAll(Map.of("g", 7));
        System.out.println("removed g " + m.remove("g") + " " + m);
        System.out.println("before clear " + m + " " + m.keySet() + " " + m.values() + " " + m.entrySet());
        SequencedMap<String, Integer> copy = new LinkedHashMap<>(m);
        System.out.println(copy.equals(m) + " " + copy.hashCode() + " " + m.hashCode());
        m.clear();
        System.out.println(m.isEmpty() + " " + m.size() + " " + m + " " + m.putFirst("x", 1));

        SequencedSet<String> s = new LinkedHashSet<>();
        s.add("b");
        s.addFirst("a");
        s.addLast("c");
        System.out.println(s + " " + s.size() + " " + s.isEmpty() + " " + s.contains("b"));
        System.out.println(s.getFirst() + " " + s.getLast() + " " + s.reversed());
        System.out.println(s.removeFirst() + " " + s.removeLast() + " " + s);
        s.addAll(List.of("d", "e", "a"));
        System.out.println(s.containsAll(List.of("a", "d")) + " " + s.remove("e") + " " + s);
        s.retainAll(List.of("a", "d"));
        System.out.println(s + " " + s.removeAll(List.of("d")) + " " + s);
        Object[] arr = s.toArray();
        String[] typed = s.toArray(new String[0]);
        String[] supplier = s.toArray(String[]::new);
        System.out.println(Arrays.toString(arr) + " " + Arrays.toString(typed) + " " + Arrays.toString(supplier));
        Iterator<String> it = s.iterator();
        System.out.println(it.next() + " " + it.hasNext());
        s.add("f");
        s.add("g");
        System.out.println(s.removeIf(word -> word.equals("f")) + " " + s);
        SequencedSet<String> reversed = s.reversed();
        System.out.println(reversed + " " + reversed.getFirst() + " " + reversed.getLast());
        s.forEach(word -> System.out.print(word + ","));
        System.out.println();
        SequencedSet<String> same = new LinkedHashSet<>(s);
        System.out.println(same.equals(s) + " " + same.hashCode() + " " + s.toString());
        List<String> list = new ArrayList<>(s);
        System.out.println(list);
        Set<String> asSet = s;
        System.out.println(asSet.size() + " " + asSet.contains("g"));
        s.clear();
        try {
            System.out.println(s.getFirst());
        } catch (RuntimeException ex) {
            System.out.println("empty first " + ex.getClass().getSimpleName());
        }
    }
}
