import java.util.Comparator;
import java.util.NavigableMap;
import java.util.NoSuchElementException;
import java.util.TreeMap;

/** Null keys, keys that cannot be compared, bad ranges and empty `TreeMap` calls. */
class TreeMapLimits {
    static void caught(String what, Runnable action) {
        try {
            action.run();
            System.out.println(what + " ok");
        } catch (RuntimeException ex) {
            System.out.println(what + " " + ex.getClass().getSimpleName() + " " + ex.getMessage());
        }
    }

    public static void main(String[] args) {
        TreeMap<Integer, String> m = new TreeMap<>();
        m.put(10, "ten");
        m.put(20, "twenty");
        caught("get null", () -> System.out.println(m.get(null)));
        caught("put null", () -> m.put(null, "null"));
        caught("containsKey null", () -> m.containsKey(null));
        caught("remove null", () -> m.remove(null));
        caught("floorKey null", () -> m.floorKey(null));
        caught("headMap null", () -> m.headMap(null));
        caught("tailMap null", () -> m.tailMap(null));
        caught("subMap null", () -> m.subMap(null, 20));
        caught("getOrDefault null", () -> m.getOrDefault(null, "x"));
        caught("putIfAbsent null", () -> m.putIfAbsent(null, "x"));
        caught("compute null", () -> m.compute(null, (k, v) -> "x"));
        caught("merge null", () -> m.merge(null, null, (a, b) -> a));

        TreeMap<Object, Integer> objects = new TreeMap<>();
        caught("put object", () -> objects.put(new Object(), 1));
        caught("put mixture", () -> { objects.put("text", 1); objects.put(Integer.valueOf(2), 2); });
        caught("get object empty", () -> objects.get(new Object()));
        objects.clear();
        objects.put(1, 1);
        caught("get string", () -> objects.get("one"));
        caught("containsKey string", () -> objects.containsKey("one"));
        caught("remove string", () -> objects.remove("one"));

        caught("subMap reversed", () -> m.subMap(20, 10));
        caught("subMap same exclusive", () -> m.subMap(10, false, 10, false));
        caught("subMap same half", () -> m.subMap(10, true, 10, false));
        caught("subMap same inclusive", () -> System.out.println(m.subMap(10, true, 10, true)));
        NavigableMap<Integer, String> range = m.subMap(10, true, 20, false);
        caught("range sub outside", () -> range.subMap(5, 20));
        caught("range head outside", () -> range.headMap(5));
        caught("range tail outside", () -> range.tailMap(30));
        caught("range put outside", () -> range.put(30, "thirty"));
        caught("range poll", () -> System.out.println(range.pollFirstEntry() + " " + m));

        TreeMap<Integer, String> empty = new TreeMap<>();
        caught("empty firstKey", () -> empty.firstKey());
        caught("empty lastKey", () -> empty.lastKey());
        System.out.println("empty entries " + empty.firstEntry() + " " + empty.lastEntry() + " " + empty.pollFirstEntry() + " " + empty.pollLastEntry());
        System.out.println("empty lookups " + empty.floorKey(1) + " " + empty.ceilingKey(1) + " " + empty.lowerKey(1) + " " + empty.higherKey(1));
        System.out.println("empty entries lookups " + empty.floorEntry(1) + " " + empty.ceilingEntry(1) + " " + empty.lowerEntry(1) + " " + empty.higherEntry(1));
        try {
            empty.firstEntry();
            System.out.println("empty firstEntry null " + empty.firstEntry());
        } catch (NoSuchElementException ex) {
            System.out.println("empty firstEntry threw");
        }

        Comparator<Integer> nullsFirst = Comparator.nullsFirst(Comparator.naturalOrder());
        TreeMap<Integer, String> withNull = new TreeMap<>(nullsFirst);
        withNull.put(1, "one");
        withNull.put(null, "null");
        withNull.put(2, "two");
        System.out.println("nullsFirst " + withNull + " " + withNull.firstKey() + " " + withNull.firstEntry() + " " + withNull.floorKey(1) + " " + withNull.ceilingKey(null));
        System.out.println("null get " + withNull.get(null) + " " + withNull.containsKey(null) + " " + withNull.remove(null) + " " + withNull);

        TreeMap<String, Integer> byLength = new TreeMap<>(Comparator.comparingInt(String::length));
        byLength.put("bbb", 3);
        byLength.put("a", 1);
        byLength.put("cc", 2);
        System.out.println("byLength " + byLength + " " + (byLength.comparator() == null ? "natural" : "custom"));
        caught("byLength equal compare", () -> System.out.println(byLength.put("xx", 22) + " " + byLength.get("cc")));
    }
}
