import java.util.*;

/** Black-box probes of java.util.HashMap, checked against a small model. */
public class HashProbe {
    record Key(int id, int h) implements Comparable<Key> {
        @Override public int hashCode() { return h; }
        public int compareTo(Key o) { return Integer.compare(id, o.id); }
    }
    static final class Plain {
        final int id, h;
        Plain(int id, int h) { this.id = id; this.h = h; }
        @Override public int hashCode() { return h; }
        @Override public String toString() { return "" + id; }
    }

    // Table size: markers with hash 2^m land in bucket 0 (before hash 1) once the table is <= 2^m.
    static int tableSize(Map<Integer, Integer> m, int max) {
        List<Integer> order = new ArrayList<>(m.keySet());
        int one = order.indexOf(1);
        for (int p = 16; p <= max; p *= 2) if (order.indexOf(p) < one) return p;
        return -1;
    }
    // At most 8 markers may share a bucket, so the small tables are probed with three markers only.
    static void sizes(String name, Map<Integer, Integer> m, int max) {
        for (int p = 16; p <= max; p *= 2) m.put(p, 0);
        m.put(1, 0);
        int last = -1;
        StringBuilder out = new StringBuilder(name + ":");
        for (int i = 0; m.size() <= (max == 64 ? 47 : 3100); i++) {
            m.put(20000 + i, 0);
            int t = tableSize(m, max);
            if (t != last) { out.append(" size").append(m.size()).append("->").append(t); last = t; }
        }
        for (Integer k : new ArrayList<>(m.keySet())) if (k >= 20000) m.remove(k);
        out.append(" | afterRemoveTo").append(m.size()).append("->").append(tableSize(m, max));
        System.out.println(out);
    }

    // Model: chains in a power-of-two table, bucket = (h ^ h>>>16) & (n-1), append at tail, double when size > 3n/4.
    static final class Model {
        List<List<Integer>> t = table(16); int size;
        static List<List<Integer>> table(int n) { var t = new ArrayList<List<Integer>>(); for (int i = 0; i < n; i++) t.add(new ArrayList<>()); return t; }
        List<Integer> chain(int k) { int h = Integer.hashCode(k); return t.get((h ^ (h >>> 16)) & (t.size() - 1)); }
        void put(int k) {
            var c = chain(k); if (c.contains(k)) return;
            c.add(k);
            if (++size > t.size() / 4 * 3) { var old = order(); t = table(t.size() * 2); for (int x : old) chain(x).add(x); }
        }
        void remove(int k) { if (chain(k).remove((Integer) k)) size--; }
        List<Integer> order() { var r = new ArrayList<Integer>(); for (var c : t) r.addAll(c); return r; }
    }

    public static void main(String[] args) {
        sizes("new HashMap() small", new HashMap<>(), 64);
        sizes("new HashMap()", new HashMap<>(), 8192);
        sizes("new HashMap(100)", new HashMap<>(100), 8192);
        sizes("HashMap.newHashMap(100)", HashMap.newHashMap(100), 8192);
        sizes("new HashMap(1000,1f)", new HashMap<>(1000, 1f), 8192);

        Random r = new Random(1);
        int checks = 0, bad = 0;
        for (int round = 0; round < 3000; round++) {
            var m = new HashMap<Integer, Integer>(); var model = new Model();
            int range = 1 << (4 + r.nextInt(27)), ops = r.nextInt(200);
            for (int i = 0; i < ops; i++) {
                int k = r.nextInt(range) - r.nextInt(range / 4 + 1);
                if (r.nextInt(5) == 0) { m.remove(k); model.remove(k); } else { m.put(k, i); model.put(k); }
            }
            checks++;
            if (!new ArrayList<>(m.keySet()).equals(model.order())) bad++;
        }
        System.out.println("model vs HashMap<Integer>: " + checks + " random maps, " + bad + " order mismatches");

        // Colliding keys: when does iteration stop being insertion order?
        for (boolean comparable : new boolean[] {true, false}) {
            StringBuilder out = new StringBuilder((comparable ? "comparable" : "plain") + " same-hash keys:");
            for (int filler : new int[] {0, 40, 100}) {
                var m = new HashMap<Object, Integer>();
                for (int i = 0; i < filler; i++) m.put(1000 + i, 0);
                List<String> ins = new ArrayList<>();
                int first = -1;
                for (int i = 0; i < 40 && first < 0; i++) {
                    int id = (i * 17) % 41;
                    Object k = comparable ? new Key(id, 7) : new Plain(id, 7);
                    m.put(k, id); ins.add("" + id);
                    List<String> got = new ArrayList<>();
                    for (var e : m.entrySet()) if (!(e.getKey() instanceof Integer)) got.add("" + e.getValue());
                    if (!got.equals(ins)) first = i + 1;
                }
                out.append(" filler=").append(filler).append(" firstNonInsertionOrderAt=").append(first);
            }
            System.out.println(out);
        }
        var strs = new HashSet<String>();
        List<String> ins = new ArrayList<>();
        int changed = -1;
        for (int i = 0; i < 64 && changed < 0; i++) {
            StringBuilder s = new StringBuilder();
            for (int b = 0; b < 6; b++) s.append(((i * 37 % 64) >> b & 1) == 0 ? "Aa" : "BB");
            strs.add(s.toString()); ins.add(s.toString());
            if (!new ArrayList<>(strs).equals(ins)) changed = i + 1;
        }
        System.out.println("colliding Strings: order leaves insertion order at entry " + changed);

        System.out.println("hashCodes: \"hello\"=" + "hello".hashCode() + " Long(-1)=" + Long.hashCode(-1) + " 1.5=" + Double.hashCode(1.5)
            + " true=" + Boolean.hashCode(true) + " List[1,2]=" + List.of(1, 2).hashCode() + " record(1,2)=" + new Pair(1, 2).hashCode());
        System.out.println("identity: Object=" + new Object().hashCode() + " enum=" + E.A.hashCode() + "," + E.B.hashCode());
        System.out.println("Set.of=" + Set.of("a", "b", "c", "d", "e", "f") + " Map.of keys=" + Map.of(1, 1, 2, 2, 3, 3, 4, 4).keySet());
    }
    record Pair(int a, int b) {}
    enum E { A, B }
}
