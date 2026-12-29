import java.util.AbstractMap;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** The ordinary methods of `LinkedHashMap` and its insertion order. */
class LinkedHashMapBasics {
    public static void main(String[] args) {
        LinkedHashMap<String, Integer> m = new LinkedHashMap<>();
        System.out.println(m.isEmpty() + " " + m.size() + " " + m.toString());
        m.put("b", 2);
        m.put("a", 1);
        m.put("c", 3);
        m.put("d", null);
        m.put("b", 20);
        System.out.println(m + " " + m.size() + " " + m.get("b") + " " + m.get("zz") + " " + m.getOrDefault("zz", 9) + " " + m.getOrDefault("d", 9));
        System.out.println(m.containsKey("a") + " " + m.containsKey("zz") + " " + m.containsValue(1) + " " + m.containsValue(null) + " " + m.containsValue(99));
        System.out.println(m.remove("c") + " " + m.remove("c") + " " + m.remove("a", 1) + " " + m.remove("b", 2) + " " + m.remove("b", 20) + " " + m);

        LinkedHashMap<String, Integer> other = new LinkedHashMap<>();
        other.put("x", 7);
        other.put("y", 8);
        m.putAll(other);
        System.out.println(m + " " + m.keySet() + " " + m.values() + " " + m.entrySet());
        System.out.println(m.putIfAbsent("x", 70) + " " + m.putIfAbsent("z", 9) + " " + m);
        System.out.println(m.replace("x", 11) + " " + m.replace("missing", 11) + " " + m.replace("y", 8, 12) + " " + m.replace("y", 99, 13) + " " + m);
        System.out.println(m.computeIfAbsent("k", k -> k.length()) + " " + m.computeIfAbsent("x", k -> 0) + " " + m);
        System.out.println(m.computeIfPresent("k", (k, v) -> v + 10) + " " + m.computeIfPresent("missing", (k, v) -> 0) + " " + m);
        System.out.println(m.compute("k", (k, v) -> v == null ? 5 : v * 2) + " " + m.compute("z", (k, v) -> null) + " " + m);
        System.out.println(m.merge("k", 3, Integer::sum) + " " + m.merge("new", 4, Integer::sum) + " " + m);

        StringBuilder seen = new StringBuilder();
        m.forEach((k, v) -> seen.append(k).append(':').append(v).append(' '));
        System.out.println(seen);
        m.replaceAll((k, v) -> v == null ? 0 : v + 100);
        System.out.println(m);

        LinkedHashMap<String, Integer> copy = new LinkedHashMap<>(m);
        System.out.println(copy + " " + copy.equals(m) + " " + copy.hashCode() + " " + m.hashCode());
        LinkedHashMap<String, Integer> fromMap = new LinkedHashMap<>(Map.of("one", 1));
        System.out.println(fromMap.get("one") + " " + fromMap.size());
        LinkedHashMap<String, Integer> sized = new LinkedHashMap<>(32);
        LinkedHashMap<String, Integer> sizedLoad = new LinkedHashMap<>(32, 0.5f);
        sized.put("s", 1);
        sizedLoad.put("t", 2);
        System.out.println(sized + " " + sizedLoad);
        LinkedHashMap<String, Integer> made = LinkedHashMap.newLinkedHashMap(16);
        made.put("n", 1);
        made.put("m", 2);
        System.out.println(made + " " + made);

        @SuppressWarnings("unchecked")
        LinkedHashMap<String, Integer> cloned = (LinkedHashMap<String, Integer>) m.clone();
        cloned.put("cloned", 0);
        System.out.println(cloned.containsKey("cloned") + " " + m.containsKey("cloned") + " " + cloned.size() + " " + m.size());
        cloned.clear();
        System.out.println(cloned.isEmpty() + " " + cloned.size() + " " + cloned + " " + m.isEmpty());

        Map.Entry<String, Integer> first = m.entrySet().iterator().next();
        System.out.println(first + " " + first.setValue(-1) + " " + m.get(first.getKey()));
        m.entrySet().removeIf(e -> e.getValue() < 0);
        System.out.println(m);
        LinkedHashMap<String, Integer> eq = new LinkedHashMap<>();
        eq.put("x", 111);
        eq.put("y", 112);
        eq.put("k", 125);
        eq.put("new", 104);
        System.out.println(m.equals(eq) + " " + eq.equals(m) + " " + m.hashCode());
        eq.put("x", 0);
        System.out.println(m.equals(eq) + " " + m.hashCode() + " " + eq.hashCode());
        System.out.println(verifyEntry());
    }

    static boolean verifyEntry() {
        LinkedHashMap<String, Integer> m = new LinkedHashMap<>();
        m.put("a", 1);
        return m.entrySet().contains(new AbstractMap.SimpleEntry<>("a", 1));
    }
}
