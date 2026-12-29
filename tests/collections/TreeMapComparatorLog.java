import java.util.Comparator;
import java.util.TreeMap;
import java.util.function.Function;
import java.util.function.Supplier;

/** A comparator that writes every pair of keys it compares. */
class TreeMapComparatorLog {
    static StringBuilder log = new StringBuilder();
    static Comparator<Integer> C = (a, b) -> {
        log.append(a).append('/').append(b).append(' ');
        return Integer.compare(a, b);
    };
    static TreeMap<Integer, Integer> MAP;

    static TreeMap<Integer, Integer> base() {
        TreeMap<Integer, Integer> m = new TreeMap<>(C);
        for (int key : new int[] {50, 30, 70, 20, 40, 60, 80}) m.put(key, key);
        return m;
    }

    static void check(String name, Supplier<Object> op) {
        log.setLength(0);
        Object result;
        try {
            result = op.get();
        } catch (Throwable ex) {
            result = "!" + ex.getClass().getSimpleName();
        }
        System.out.println(name + ": " + log + "=> " + result);
    }

    static void act(String name, Function<TreeMap<Integer, Integer>, Object> op) {
        TreeMap<Integer, Integer> m = base();
        log.setLength(0);
        Object result;
        try {
            result = op.apply(m);
        } catch (Throwable ex) {
            result = "!" + ex.getClass().getSimpleName();
        }
        System.out.println(name + ": " + log + "=> " + result);
    }

    public static void main(String[] args) {
        MAP = base();
        check("get 40", () -> MAP.get(40));
        check("get 45", () -> MAP.get(45));
        check("get 10", () -> MAP.get(10));
        check("containsKey 60", () -> MAP.containsKey(60));
        check("containsValue 60", () -> MAP.containsValue(60));
        check("firstKey", () -> MAP.firstKey());
        check("floorKey 45", () -> MAP.floorKey(45));
        check("floorEntry 45", () -> MAP.floorEntry(45));
        check("ceilingKey 45", () -> MAP.ceilingKey(45));
        check("ceilingEntry 45", () -> MAP.ceilingEntry(45));
        check("lowerKey 40", () -> MAP.lowerKey(40));
        check("lowerEntry 40", () -> MAP.lowerEntry(40));
        check("higherKey 40", () -> MAP.higherKey(40));
        check("higherEntry 40", () -> MAP.higherEntry(40));
        check("headMap 50", () -> MAP.headMap(50));
        check("tailMap 50", () -> MAP.tailMap(50));
        check("subMap 30 70", () -> MAP.subMap(30, 70));
        check("descending head", () -> MAP.descendingMap().headMap(50));

        act("put 35", m -> m.put(35, 35));
        act("put 40", m -> m.put(40, 400));
        act("put new into empty", m -> {
            TreeMap<Integer, Integer> empty = new TreeMap<>(C);
            return empty.put(1, 1);
        });
        act("putIfAbsent 35", m -> m.putIfAbsent(35, 1));
        act("putIfAbsent 40", m -> m.putIfAbsent(40, 1));
        act("remove 40", m -> m.remove(40));
        act("remove 45", m -> m.remove(45));
        act("remove 50", m -> m.remove(50));
        act("replace 40", m -> m.replace(40, 41));
        act("replace 45", m -> m.replace(45, 45));
        act("computeIfAbsent 40", m -> m.computeIfAbsent(40, k -> 1));
        act("computeIfAbsent 35", m -> m.computeIfAbsent(35, k -> 35));
        act("compute 45", m -> m.compute(45, (k, v) -> 1));
        act("merge 40", m -> m.merge(40, 1, Integer::sum));
        act("merge 45", m -> m.merge(45, 1, Integer::sum));
        act("getOrDefault 45", m -> m.getOrDefault(45, 7));
        act("putAll", m -> {
            TreeMap<Integer, Integer> other = new TreeMap<>(C);
            other.putAll(m);
            return other.size();
        });
        act("putAll natural", m -> {
            TreeMap<Integer, Integer> other = new TreeMap<>(C);
            TreeMap<Integer, Integer> source = new TreeMap<>();
            source.put(1, 1);
            source.put(2, 2);
            other.putAll(source);
            return other;
        });
    }
}
