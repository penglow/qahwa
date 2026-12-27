import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Methods that take wildcard maps, and generic methods that build new maps. */
class MapArguments {
    static int sumNumbers(Map<String, ? extends Number> m) {
        int total = 0;
        for (Number n : m.values()) total += n.intValue();
        return total;
    }

    static void addFive(Map<String, ? super Integer> m) {
        m.put("five", 5);
    }

    static <K, V> Map<V, K> invert(Map<K, V> m) {
        Map<V, K> out = new HashMap<>();
        for (Map.Entry<K, V> e : m.entrySet()) out.put(e.getValue(), e.getKey());
        return out;
    }

    static <K, V> void copyInto(Map<? super K, ? super V> dst, Map<? extends K, ? extends V> src) {
        for (Map.Entry<? extends K, ? extends V> e : src.entrySet()) dst.put(e.getKey(), e.getValue());
    }

    static <K> List<K> sortedKeys(Map<K, ? extends Object> m, Comparator<? super K> cmp) {
        List<K> keys = new ArrayList<>(m.keySet());
        keys.sort(cmp);
        return keys;
    }

    static boolean hasKey(Map<?, ?> m, Object key) { return m.containsKey(key); }
    static int sizeOf(Map<?, ?> m) { return m.size(); }

    public static void main(String[] args) {
        Map<String, Integer> ints = new HashMap<>();
        ints.put("a", 1);
        ints.put("b", 2);
        ints.put("c", 3);
        Map<String, Double> doubles = new HashMap<>();
        doubles.put("x", 1.5);
        doubles.put("y", 2.25);
        Map<String, Long> longs = new HashMap<>();
        longs.put("big", 10L);
        Map<String, Number> numbers = new HashMap<>();
        numbers.put("n", 4);
        numbers.put("m", 2.5);
        System.out.println(sumNumbers(ints) + " " + sumNumbers(doubles) + " " + sumNumbers(longs) + " " + sumNumbers(numbers) + " " + sumNumbers(new HashMap<>()));

        Map<String, Number> sink = new HashMap<>();
        addFive(sink);
        Map<String, Integer> intSink = new HashMap<>();
        addFive(intSink);
        Map<String, Object> objSink = new HashMap<>();
        addFive(objSink);
        System.out.println(sink + " " + intSink + " " + objSink);
        Map<String, ? super Integer> wildSink = new HashMap<String, Number>();
        wildSink.put("w", 7);
        System.out.println(wildSink.get("w") + " " + wildSink.size());

        Map<Integer, String> inv = invert(ints);
        System.out.println(inv + " " + inv.get(2) + " " + inv.size());
        Map<String, String> dup = new HashMap<>();
        dup.put("a", "same");
        dup.put("b", "same");
        dup.put("c", "other");
        Map<String, String> dupInv = invert(dup);
        System.out.println(dupInv.size() + " " + dupInv.get("same") + " " + dupInv.get("other"));
        Map<String, Integer> withNull = new HashMap<>();
        withNull.put("a", 1);
        withNull.put("n", null);
        Map<Integer, String> nullInv = invert(withNull);
        System.out.println(nullInv.size() + " " + nullInv.get(1) + " " + nullInv.get(null) + " " + nullInv.containsKey(null));

        Map<String, Number> dst = new HashMap<>();
        copyInto(dst, ints);
        copyInto(dst, doubles);
        System.out.println(dst.size() + " " + dst.get("a") + " " + dst.get("x") + " " + dst);
        Map<Object, Object> wide = new HashMap<>();
        copyInto(wide, ints);
        System.out.println(wide.size() + " " + wide.get("b"));

        System.out.println(sortedKeys(ints, (a, b) -> b.compareTo(a)) + " " + sortedKeys(ints, Comparator.naturalOrder()));
        System.out.println(hasKey(ints, "a") + " " + hasKey(ints, 1) + " " + hasKey(new HashMap<>(), null) + " " + sizeOf(ints) + " " + sizeOf(doubles));

        Map<?, ?> unknown = ints;
        Map<? extends Number, ?> numberKeys = inv;
        Object nk = numberKeys.get(2);
        Map<String, ? extends Number> numberValues = ints;
        Number nv = numberValues.get("a");
        System.out.println(unknown.get("a") + " " + unknown.size() + " " + nk + " " + numberKeys.keySet().size() + " " + nv.intValue());
        List<? extends Number> vals = new ArrayList<Integer>(List.of(1, 2, 3));
        int sum = 0;
        for (Number n : vals) sum += n.intValue();
        System.out.println(sum + " " + vals.get(0));
    }
}
