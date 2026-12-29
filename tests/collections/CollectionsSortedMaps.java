import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.NavigableMap;
import java.util.PriorityQueue;
import java.util.SortedMap;
import java.util.TreeMap;
import java.util.TreeSet;

/** `Collections.reverseOrder` and the unmodifiable and empty sorted maps. */
class CollectionsSortedMaps {
    static void caught(String what, Runnable action) {
        try {
            action.run();
            System.out.println(what + " ok");
        } catch (RuntimeException ex) {
            System.out.println(what + " " + ex.getClass().getSimpleName());
        }
    }

    public static void main(String[] args) {
        Comparator<Integer> reverse = Collections.reverseOrder();
        TreeMap<Integer, String> reversedMap = new TreeMap<>(reverse);
        reversedMap.put(1, "one");
        reversedMap.put(3, "three");
        reversedMap.put(2, "two");
        System.out.println("reverse map " + reversedMap + " " + (reversedMap.comparator() == null ? "natural" : "custom"));
        TreeSet<Integer> reversedSet = new TreeSet<>(reverse);
        reversedSet.addAll(List.of(1, 3, 2));
        System.out.println("reverse set " + reversedSet + " " + (reversedSet.comparator() == null ? "natural" : "custom"));
        PriorityQueue<Integer> reversedQueue = new PriorityQueue<>(reverse);
        reversedQueue.addAll(List.of(1, 3, 2, 5, 4));
        System.out.println("reverse queue " + reversedQueue + " " + reversedQueue.peek());
        StringBuilder drained = new StringBuilder();
        while (!reversedQueue.isEmpty()) drained.append(reversedQueue.poll()).append(' ');
        System.out.println("reverse drained " + drained);
        Comparator<String> byLengthThenNatural = Collections.reverseOrder(Collections.reverseOrder(Comparator.comparingInt(String::length)));
        TreeSet<String> custom = new TreeSet<>(byLengthThenNatural);
        custom.addAll(List.of("bbb", "a", "cc", "dd"));
        System.out.println("reverse of reverse " + custom + " " + (custom.comparator() == null ? "natural" : "custom"));

        TreeMap<String, Integer> base = new TreeMap<>();
        base.put("a", 1);
        base.put("b", 2);
        base.put("c", 3);
        base.put("d", 4);
        SortedMap<String, Integer> sorted = Collections.unmodifiableSortedMap(base);
        System.out.println("unmodifiable sorted map " + sorted + " " + sorted.size() + " " + sorted.isEmpty());
        System.out.println(sorted.get("b") + " " + sorted.get("x") + " " + sorted.getOrDefault("x", 9) + " " + sorted.containsKey("c") + " " + sorted.containsValue(4));
        System.out.println(sorted.firstKey() + " " + sorted.lastKey() + " " + (sorted.comparator() == null ? "natural" : "custom"));
        System.out.println(sorted.headMap("c") + " " + sorted.tailMap("c") + " " + sorted.subMap("b", "d"));
        System.out.println(sorted.keySet() + " " + sorted.values() + " " + sorted.entrySet());
        base.put("e", 5);
        System.out.println("backed " + sorted + " " + sorted.tailMap("d"));
        caught("sorted put", () -> sorted.put("z", 9));
        caught("sorted remove", () -> sorted.remove("a"));
        caught("sorted clear", () -> sorted.clear());
        caught("sorted entry set", () -> sorted.entrySet().iterator().next().setValue(99));
        caught("sorted head put", () -> sorted.headMap("c").put("x", 1));
        caught("sorted head clear", () -> sorted.headMap("c").clear());
        System.out.println("sorted unchanged " + sorted);

        NavigableMap<String, Integer> nav = Collections.unmodifiableNavigableMap(base);
        System.out.println("unmodifiable navigable map " + nav + " " + (nav.comparator() == null ? "natural" : "custom"));
        System.out.println(nav.firstEntry() + " " + nav.lastEntry() + " " + nav.floorEntry("bb") + " " + nav.ceilingEntry("bb"));
        System.out.println(nav.lowerKey("c") + " " + nav.floorKey("c") + " " + nav.ceilingKey("c") + " " + nav.higherKey("c"));
        System.out.println(nav.descendingMap() + " " + nav.descendingKeySet() + " " + nav.navigableKeySet());
        System.out.println(nav.subMap("b", true, "d", false) + " " + nav.headMap("c", true) + " " + nav.tailMap("b", false));
        System.out.println(nav.reversed() + " " + nav.sequencedKeySet() + " " + nav.sequencedValues() + " " + nav.sequencedEntrySet());
        caught("nav put", () -> nav.put("z", 9));
        caught("nav putFirst", () -> nav.putFirst("z", 9));
        caught("nav remove", () -> nav.remove("a"));
        caught("nav clear", () -> nav.clear());
        caught("nav poll", () -> nav.pollFirstEntry());
        caught("nav reversed put", () -> nav.reversed().put("z", 9));
        caught("nav sub put", () -> nav.subMap("a", "c").put("b", 99));
        caught("nav entry set", () -> nav.entrySet().iterator().next().setValue(99));

        SortedMap<String, Integer> emptySorted = Collections.emptySortedMap();
        System.out.println("empty sorted " + emptySorted + " " + emptySorted.size() + " " + emptySorted.isEmpty() + " " + (emptySorted.comparator() == null ? "natural" : "custom"));
        System.out.println(emptySorted.get("x") + " " + emptySorted.containsKey("x") + " " + emptySorted.headMap("x") + " " + emptySorted.tailMap("x") + " " + emptySorted.subMap("a", "z"));
        System.out.println(emptySorted.keySet() + " " + emptySorted.values() + " " + emptySorted.entrySet());
        caught("empty sorted put", () -> emptySorted.put("a", 1));
        caught("empty sorted first", () -> emptySorted.firstKey());
        caught("empty sorted last", () -> emptySorted.lastKey());
        System.out.println("empty equals " + emptySorted.equals(Collections.emptySortedMap()) + " " + emptySorted.hashCode());

        NavigableMap<String, Integer> emptyNav = Collections.emptyNavigableMap();
        System.out.println("empty nav " + emptyNav + " " + emptyNav.size() + " " + emptyNav.isEmpty() + " " + (emptyNav.comparator() == null ? "natural" : "custom"));
        System.out.println("empty nav entries " + emptyNav.firstEntry() + " " + emptyNav.lastEntry());
        caught("empty nav poll", () -> emptyNav.pollFirstEntry());
        caught("empty nav poll last", () -> emptyNav.pollLastEntry());
        System.out.println(emptyNav.lowerKey("x") + " " + emptyNav.floorKey("x") + " " + emptyNav.ceilingKey("x") + " " + emptyNav.higherKey("x"));
        System.out.println(emptyNav.descendingMap() + " " + emptyNav.descendingKeySet() + " " + emptyNav.navigableKeySet() + " " + emptyNav.reversed());
        System.out.println(emptyNav.headMap("x", true) + " " + emptyNav.tailMap("x", false) + " " + emptyNav.subMap("a", true, "z", false));
        caught("empty nav put", () -> emptyNav.put("a", 1));
        caught("empty nav putFirst", () -> emptyNav.putFirst("a", 1));
        caught("empty nav first", () -> emptyNav.firstKey());
        System.out.println("empty nav equals " + emptyNav.equals(Collections.emptyNavigableMap()) + " " + emptyNav.hashCode());
        System.out.println("empty views equal " + emptySorted.equals(emptyNav) + " " + emptySorted.hashCode() + " " + emptyNav.hashCode());
        System.out.println("lists " + new TreeMap<>(base).size() + " " + Map.of());
    }
}
