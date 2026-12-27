import java.util.AbstractMap;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** The methods of `Collections` for maps and sets, and views sorted as lists. */
class CollectionsForMaps {
    public static void main(String[] args) {
        HashMap<String, Boolean> backing = new HashMap<>();
        Set<String> set = Collections.newSetFromMap(backing);
        System.out.println(set.add("a") + " " + set.add("b") + " " + set.add("a") + " " + set + " " + backing + " " + backing.get("a") + " " + backing.size());
        System.out.println(set.contains("b") + " " + set.remove("a") + " " + set + " " + backing + " " + set.add(null) + " " + set.contains(null) + " " + set.remove(null));
        System.out.println(set.equals(new HashSet<>(List.of("b"))) + " " + set.hashCode() + " " + "b".hashCode());
        try {
            Map<String, Boolean> notEmpty = new HashMap<>();
            notEmpty.put("x", true);
            Collections.newSetFromMap(notEmpty);
        } catch (IllegalArgumentException ex) {
            System.out.println("newSetFromMap nonempty " + ex.getMessage());
        }
        try {
            Collections.newSetFromMap(null);
        } catch (NullPointerException ex) {
            System.out.println("newSetFromMap null " + ex.getMessage());
        }

        Map<String, Integer> plain = new HashMap<>();
        plain.put("b", 2);
        plain.put("a", 1);
        Map<String, Integer> sync = Collections.synchronizedMap(plain);
        System.out.println(sync.put("c", 3) + " " + sync.get("a") + " " + sync.size() + " " + sync.containsKey("c") + " " + sync.containsValue(2) + " " + sync + " " + plain);
        System.out.println(sync.remove("b") + " " + sync.remove("a", 1) + " " + sync.putIfAbsent("d", 4) + " " + sync.computeIfAbsent("e", k -> 5) + " " + sync.merge("c", 10, Integer::sum) + " " + sync.replace("d", 40) + " " + sync);
        System.out.println(sync.equals(plain) + " " + (sync.hashCode() == plain.hashCode()) + " " + sync.keySet() + " " + sync.values() + " " + sync.entrySet());
        StringBuilder sb = new StringBuilder();
        sync.forEach((k, v) -> sb.append(k).append(v).append(' '));
        System.out.println(sb.toString().trim() + " " + sync.getOrDefault("zz", -1) + " " + sync.remove("zz"));
        System.out.println(sync.entrySet().iterator().next() + " " + sync.entrySet().contains(new AbstractMap.SimpleEntry<>("e", 5)) + " " + sync.keySet().contains("d") + " " + sync.values().contains(40));
        sync.replaceAll((k, v) -> v + 1);
        System.out.println(sync + " " + plain + " " + sync.get("c"));

        Set<String> hs = new HashSet<>(List.of("x", "y"));
        Set<String> ss = Collections.synchronizedSet(hs);
        System.out.println(ss.add("z") + " " + ss.add("x") + " " + ss.contains("y") + " " + ss.size() + " " + ss + " " + hs + " " + ss.remove("x") + " " + ss);
        System.out.println(ss.equals(hs) + " " + (ss.hashCode() == hs.hashCode()) + " " + ss.addAll(List.of("q", "q")) + " " + ss + " " + ss.toArray().length + " " + ss.containsAll(List.of("z", "q")));
        Collection<Integer> sc = Collections.synchronizedCollection(new ArrayList<>(List.of(3, 1, 2)));
        System.out.println(sc.add(4) + " " + sc.contains(2) + " " + sc.size() + " " + sc + " " + sc.remove(1) + " " + sc);
        try {
            Collections.synchronizedMap(null);
        } catch (NullPointerException ex) {
            System.out.println("synchronizedMap null " + ex.getMessage());
        }

        Map<String, Integer> m = new HashMap<>();
        m.put("a", 3);
        m.put("b", 1);
        m.put("c", 3);
        m.put("d", 2);
        System.out.println(Collections.frequency(m.values(), 3) + " " + Collections.frequency(m.values(), 9) + " " + Collections.frequency(List.of("x", "x", "y"), "x") + " " + Collections.frequency(new ArrayList<>(), null));
        List<String> withNulls = new ArrayList<>(List.of("a", "b"));
        withNulls.add(null);
        System.out.println(Collections.frequency(withNulls, null) + " " + Collections.frequency(m.keySet(), "a") + " " + Collections.frequency(Collections.singleton(null), null));
        System.out.println(Collections.disjoint(m.keySet(), List.of("x", "y")) + " " + Collections.disjoint(m.keySet(), List.of("x", "b")) + " " + Collections.disjoint(Collections.emptySet(), m.keySet()) + " " + Collections.disjoint(m.keySet(), m.keySet()));
        Set<String> target = new HashSet<>();
        System.out.println(Collections.addAll(target, "p", "q", "p") + " " + target + " " + Collections.addAll(target) + " " + Collections.addAll(target, new String[] {"r", "s"}) + " " + target);
        List<Integer> nums = new ArrayList<>(List.of(5, 2, 9, 1));
        System.out.println(Collections.max(nums) + " " + Collections.min(nums) + " " + Collections.max(m.values()) + " " + Collections.min(m.values()));
        System.out.println(Collections.max(m.keySet()) + " " + Collections.min(m.keySet()) + " " + Collections.max(m.values(), Comparator.reverseOrder()) + " " + Collections.min(m.values(), Comparator.reverseOrder()));
        List<String> ordered = new ArrayList<>(m.keySet());
        Collections.sort(ordered);
        System.out.println(ordered + " " + Collections.max(ordered, (x, y) -> x.length() - y.length()) + " " + Collections.min(ordered, Comparator.reverseOrder()));
        try {
            Collections.max(new ArrayList<Integer>());
        } catch (RuntimeException ex) {
            System.out.println("max empty " + ex.getClass().getSimpleName());
        }
        try {
            Collections.min(new ArrayList<Integer>());
        } catch (RuntimeException ex) {
            System.out.println("min empty " + ex.getClass().getSimpleName());
        }

        List<String> keyList = new ArrayList<>(m.keySet());
        Collections.sort(keyList);
        System.out.println("keys " + keyList + " " + keyList.size() + " " + keyList.get(0) + " " + keyList.get(keyList.size() - 1));
        List<Map.Entry<String, Integer>> byValue = new ArrayList<>(m.entrySet());
        Collections.sort(byValue, Map.Entry.comparingByValue());
        System.out.println("byValue " + byValue);
        List<Map.Entry<String, Integer>> byValueThenKey = new ArrayList<>(m.entrySet());
        byValueThenKey.sort(Comparator.comparing((Map.Entry<String, Integer> e) -> e.getValue()).thenComparing(e -> e.getKey()));
        System.out.println("byValueThenKey " + byValueThenKey);
        List<Map.Entry<String, Integer>> byValueDesc = new ArrayList<>(m.entrySet());
        Collections.sort(byValueDesc, Collections.reverseOrder(Map.Entry.comparingByValue()));
        System.out.println("byValueDesc " + byValueDesc);
    }
}
