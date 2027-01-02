// The identity hash of a map's entries must not disturb the map, also where the hash of a key is 0.
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import java.util.HashSet;
import java.util.Collections;

public class EntryIdentity {
    record Same(int n) implements Comparable<Same> {
        public int hashCode() {
            return 0;
        }
        public int compareTo(Same x) {
            return Integer.compare(n, x.n);
        }
    }

    static void check(Map<Object, Integer> m, Object... keys) {
        for (Object k : keys) m.put(k, m.size());
        int[] first = new int[m.size()];
        int i = 0;
        boolean steady = true;
        for (Map.Entry<Object, Integer> e : m.entrySet()) first[i++] = System.identityHashCode(e);
        i = 0;
        for (Map.Entry<Object, Integer> e : m.entrySet()) steady &= first[i++] == System.identityHashCode(e);
        System.out.println(m.getClass().getSimpleName() + " " + steady + " " + m);
        // The keys are still found, the map can grow, and they can go.
        for (Object k : keys) System.out.print(m.get(k) + " ");
        for (i = 100; i < 140; i++) m.put(i, i);
        for (Object k : keys) System.out.print(m.containsKey(k) + " ");
        for (Object k : keys) System.out.print(m.remove(k) + " ");
        System.out.println(m.size() + " " + m.hashCode());
    }

    public static void main(String[] args) {
        check(new HashMap<>(), 0, "", 0L, false, 'a', "text", -1, 65536);
        check(new LinkedHashMap<>(), 0, "", 0L, 'a', "text", -1, 65536);
        check(new LinkedHashMap<>(16, 0.75f, true), 0, "", 0L, 'a', "text", -1);
        HashMap<Object, Integer> none = new HashMap<>();
        none.put(null, 1);
        for (Map.Entry<Object, Integer> e : none.entrySet()) System.out.println(System.identityHashCode(e) == System.identityHashCode(e));
        none.merge(null, 5, Integer::sum);
        System.out.println(none + " " + none.get(null) + " " + none.remove(null) + " " + none);

        // Keys that all share the hash 0 make a tree.
        Object[] many = new Object[70];
        for (int i = 0; i < many.length; i++) many[i] = new Same((i * 37) % 70);
        check(new HashMap<>(), many);
        check(new LinkedHashMap<>(), many);
        // The place of null among them is known, too.
        many[40] = null;
        check(new HashMap<>(), many);

        Set<Object> set = new HashSet<>(), linked = new LinkedHashSet<>();
        Collections.addAll(set, 0, 16, 32, -16, "Aa", "BB", "AaBB", "BBAa");
        Collections.addAll(linked, 0, 16, 32, -16, "Aa", "BB", "AaBB", "BBAa");
        set.removeIf(x -> x.equals(16));
        linked.removeIf(x -> x.equals("Aa"));
        System.out.println(set + " " + linked + " " + set.contains("BB") + " " + linked.contains("BBAa"));
        Object copy = new HashMap<>(Map.of("a", 1)).clone();
        System.out.println(copy + " " + copy.equals(Map.of("a", 1)));
    }
}
