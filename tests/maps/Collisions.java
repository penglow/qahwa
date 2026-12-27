import java.util.HashMap;
import java.util.Map;

/** Keys with the same hash code: buckets, tree bins, and the strings "Aa" and "BB". */
class Collisions {
    static class Key {
        final int h;
        final String name;
        Key(int h, String name) { this.h = h; this.name = name; }
        public int hashCode() { return h; }
        public boolean equals(Object o) {
            if (this == o) return true;
            if (!(o instanceof Key)) return false;
            Key k = (Key) o;
            return k.h == h && k.name.equals(name);
        }
        public String toString() { return name; }
    }

    static class CKey implements Comparable<CKey> {
        final int id;
        CKey(int id) { this.id = id; }
        public int hashCode() { return 42; }
        public boolean equals(Object o) { return o instanceof CKey && ((CKey) o).id == id; }
        public int compareTo(CKey o) { return Integer.compare(id, o.id); }
        public String toString() { return "C" + id; }
    }

    public static void main(String[] args) {
        Map<Key, Integer> m = new HashMap<>();
        m.put(new Key(7, "a"), 1);
        m.put(new Key(7, "b"), 2);
        m.put(new Key(7, "c"), 3);
        m.put(new Key(7, "d"), 4);
        System.out.println(m + " " + m.get(new Key(7, "c")) + " " + m.put(new Key(7, "b"), 20) + " " + m);
        System.out.println(m.remove(new Key(7, "b")) + " " + m + " " + m.remove(new Key(7, "zz")));
        m.put(new Key(7, "e"), 5);
        System.out.println(m + " " + m.size());

        Map<CKey, Integer> t = new HashMap<>();
        int[] ids = {5, 3, 9, 1, 7, 2, 8, 4, 6, 0};
        for (int id : ids) {
            t.put(new CKey(id), id * 10);
            if (id == 4 || id == 0) System.out.println("tree size " + t.size() + " " + t);
        }
        System.out.println("tree " + t + " " + t.get(new CKey(7)) + " " + t.containsKey(new CKey(99)));
        for (int id : new int[] {9, 2, 8, 4, 6, 0, 1, 3, 5}) {
            t.remove(new CKey(id));
            System.out.println("removed " + id + " size " + t.size() + " " + t);
        }
        System.out.println("shrunk " + t);
        t.put(new CKey(11), 110);
        t.put(new CKey(10), 100);
        t.put(new CKey(12), 120);
        System.out.println("readded " + t);

        for (int pairs = 2; pairs <= 4; pairs++) {
            Map<String, Integer> s = new HashMap<>();
            int n = 1 << pairs;
            for (int bits = 0; bits < n; bits++) {
                StringBuilder key = new StringBuilder();
                for (int p = 0; p < pairs; p++) key.append(((bits >> p) & 1) == 0 ? "Aa" : "BB");
                s.put(key.toString(), bits);
            }
            String label = "len" + (2 * pairs);
            System.out.println(label + " " + s);
            System.out.println(label + " size " + s.size() + " get " + s.get("AaAa") + " " + s.containsValue(0) + " " + "Aa".hashCode() + " " + "BB".hashCode());
            if (pairs == 3) {
                s.remove("AaAaAa");
                s.remove("BBBBBB");
                System.out.println(label + " removed " + s);
                s.put("AaAaAa", 99);
                System.out.println(label + " again " + s);
            }
        }
    }
}
