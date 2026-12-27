import java.util.HashMap;
import java.util.Map;

/** Iteration order of `HashMap` for several key types, sizes, constructors and histories. */
class Order {
    static <K, V> void show(String name, Map<K, V> m) {
        System.out.println(name + " " + m);
    }

    public static void main(String[] args) {
        Map<String, Integer> s = new HashMap<>();
        for (String k : new String[] {"apple", "banana", "cherry", "date", "fig", "grape", "kiwi", "lemon"}) s.put(k, k.length());
        show("strings", s);

        Map<Integer, String> i = new HashMap<>();
        for (int k : new int[] {0, 1, 2, 15, 16, 17, -1, -16, Integer.MIN_VALUE, Integer.MAX_VALUE, 65536, 123456789}) i.put(k, "#" + k);
        show("ints", i);

        Map<Long, String> l = new HashMap<>();
        for (long k : new long[] {1L, 2L, 16L, 17L, -1L, 1L << 40, Long.MIN_VALUE, Long.MAX_VALUE}) l.put(k, "#" + k);
        show("longs", l);

        Map<Character, String> c = new HashMap<>();
        for (char k : new char[] {'a', 'b', 'z', 'A', '0', '9', '~'}) c.put(k, "c" + (int) k);
        show("chars", c);

        Map<Double, String> d = new HashMap<>();
        for (double k : new double[] {0.0, -0.0, 1.0, -1.0, 1.5, 100.25, Double.NaN, Double.POSITIVE_INFINITY, 3.14159}) d.put(k, "d");
        show("doubles", d);

        Map<Boolean, String> b = new HashMap<>();
        b.put(true, "yes");
        b.put(false, "no");
        show("booleans", b);

        Map<String, Integer> g = new HashMap<>();
        for (int n = 1; n <= 40; n++) {
            g.put("k" + n, n);
            if (n == 1 || n == 6 || n == 9 || n == 10 || n == 11 || n == 12 || n == 13 || n == 24 || n == 25 || n == 40)
                System.out.println("grow " + n + " " + g.keySet());
        }
        for (int n = 1; n <= 40; n += 2) g.remove("k" + n);
        show("after removes", g);
        g.remove("k" + 2);
        g.remove("k" + 40);
        g.remove("k" + 4);
        System.out.println("removed " + g.size() + " " + g.keySet());
        g.put("k1", 100);
        g.put("k3", 300);
        System.out.println("readded " + g.keySet());

        Map<Integer, Integer> cap = new HashMap<>(4);
        for (int k = 0; k < 20; k++) cap.put(k * 17, k);
        show("cap4", cap);
        Map<Integer, Integer> cap32 = new HashMap<>(32, 0.5f);
        for (int k = 0; k < 20; k++) cap32.put(k * 17, k);
        show("cap32lf", cap32);
        Map<Integer, Integer> capBig = new HashMap<>(100, 0.75f);
        for (int k = 0; k < 20; k++) capBig.put(k * 17, k);
        show("cap100", capBig);
        Map<Integer, Integer> small = new HashMap<>(2);
        for (int k : new int[] {5, 13, 21, 29, 37, 45, 53, 61}) small.put(k, k);
        show("small", small);

        Map<String, Integer> fromNew = HashMap.newHashMap(10);
        for (int k = 0; k < 10; k++) fromNew.put("n" + k, k);
        show("newHashMap", fromNew);

        Map<String, Integer> copy = new HashMap<>(s);
        copy.remove("fig");
        show("copy", copy);
        show("orig", s);

        Map<String, Integer> withNull = new HashMap<>(4);
        withNull.put(null, 1);
        withNull.put("a", 2);
        withNull.put("b", 3);
        show("nullkey", withNull);
        Map<String, Integer> withNullFast = new HashMap<>(4, 2.0f);
        withNullFast.put(null, 1);
        withNullFast.put("a", 2);
        withNullFast.put("b", 3);
        withNullFast.put("c", 4);
        withNullFast.put("d", 5);
        withNullFast.put("e", 6);
        show("nullkey2", withNullFast);
    }
}
