import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.SequencedMap;
import java.util.SequencedSet;
import java.util.TreeMap;
import java.util.TreeSet;

/** The unmodifiable sequenced map and set views of `Collections`. */
class CollectionsUnmodifiableSeq {
    static void caught(String what, Runnable action) {
        try {
            action.run();
            System.out.println(what + " ok");
        } catch (RuntimeException ex) {
            System.out.println(what + " " + ex.getClass().getSimpleName());
        }
    }

    public static void main(String[] args) {
        LinkedHashMap<String, Integer> orderedMap = new LinkedHashMap<>();
        orderedMap.put("first", 1);
        orderedMap.put("second", 2);
        orderedMap.put("third", 3);
        SequencedMap<String, Integer> locked = Collections.unmodifiableSequencedMap(orderedMap);
        System.out.println("locked " + locked + " " + locked.size() + " " + locked.isEmpty());
        System.out.println(locked.get("second") + " " + locked.getOrDefault("x", 9) + " " + locked.containsKey("first") + " " + locked.containsValue(3));
        System.out.println(locked.firstEntry() + " " + locked.lastEntry() + " " + locked.sequencedKeySet() + " " + locked.sequencedValues() + " " + locked.sequencedEntrySet());
        System.out.println(locked.reversed() + " " + locked.reversed().firstEntry() + " " + locked.reversed().lastEntry());
        orderedMap.put("fourth", 4);
        System.out.println("locked sees put " + locked + " " + locked.reversed());
        caught("locked put", () -> locked.put("x", 0));
        caught("locked putFirst", () -> locked.putFirst("x", 0));
        caught("locked putLast", () -> locked.putLast("x", 0));
        caught("locked remove", () -> locked.remove("first"));
        caught("locked clear", () -> locked.clear());
        caught("locked poll", () -> locked.pollFirstEntry());
        caught("locked key remove", () -> locked.keySet().remove("first"));
        caught("locked entry set", () -> locked.entrySet().iterator().next().setValue(99));
        caught("locked reversed put", () -> locked.reversed().put("x", 0));
        caught("locked putIfAbsent", () -> locked.putIfAbsent("x", 0));
        caught("locked replace", () -> locked.replace("first", 0));
        System.out.println("locked unchanged " + locked + " " + orderedMap);

        LinkedHashMap<String, Integer> treeBacking = new LinkedHashMap<>();
        treeBacking.put("b", 2);
        treeBacking.put("a", 1);
        SequencedMap<String, Integer> lockedTree = Collections.unmodifiableSequencedMap(new TreeMap<>(treeBacking));
        System.out.println("locked sorted " + lockedTree + " " + lockedTree.firstEntry() + " " + lockedTree.reversed());

        LinkedHashSet<String> setBacking = new LinkedHashSet<>(List.of("p", "q", "r"));
        SequencedSet<String> lockedSet = Collections.unmodifiableSequencedSet(setBacking);
        System.out.println("locked set " + lockedSet + " " + lockedSet.size() + " " + lockedSet.isEmpty() + " " + lockedSet.contains("q"));
        System.out.println(lockedSet.getFirst() + " " + lockedSet.getLast() + " " + lockedSet.reversed());
        setBacking.add("s");
        System.out.println("locked set sees add " + lockedSet + " " + lockedSet.reversed());
        caught("locked set add", () -> lockedSet.add("x"));
        caught("locked set addFirst", () -> lockedSet.addFirst("x"));
        caught("locked set addLast", () -> lockedSet.addLast("x"));
        caught("locked set remove", () -> lockedSet.remove("p"));
        caught("locked set removeFirst", () -> lockedSet.removeFirst());
        caught("locked set removeLast", () -> lockedSet.removeLast());
        caught("locked set clear", () -> lockedSet.clear());
        caught("locked set iter remove", () -> lockedSet.iterator().remove());
        caught("locked set reversed add", () -> lockedSet.reversed().add("x"));
        System.out.println("locked set unchanged " + lockedSet + " " + setBacking);
        System.out.println("locked set list " + new ArrayList<>(lockedSet));
        SequencedSet<Integer> lockedSorted = Collections.unmodifiableSequencedSet(new TreeSet<>(List.of(3, 1, 2)));
        System.out.println("locked sorted set " + lockedSorted + " " + lockedSorted.getFirst() + " " + lockedSorted.getLast() + " " + lockedSorted.reversed());
        System.out.println("map keys " + Map.of() + " " + Collections.emptySortedMap());
    }
}
