import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/** What makes a key equal to another, and what happens when a key changes. */
class OwnKeys {
    static class Key {
        final String name;
        final Integer code;
        Key(String name, Integer code) { this.name = name; this.code = code; }
        public boolean equals(Object o) {
            if (this == o) return true;
            if (!(o instanceof Key)) return false;
            Key k = (Key) o;
            return Objects.equals(name, k.name) && Objects.equals(code, k.code);
        }
        public int hashCode() { return Objects.hash(name, code); }
        public String toString() { return name + ":" + code; }
    }

    static class NoEquals {
        final int v;
        NoEquals(int v) { this.v = v; }
        public int hashCode() { return v; }
    }

    static class BadKey {
        final int v;
        BadKey(int v) { this.v = v; }
        public int hashCode() { return 5; }
        public boolean equals(Object o) { return false; }
    }

    public static void main(String[] args) {
        Map<Key, Integer> m = new HashMap<>();
        Key a = new Key("a", 1), b = new Key("a", 1), c = new Key("a", 2), d = new Key(null, null), e = new Key(null, null);
        System.out.println(m.put(a, 10) + " " + m.put(b, 20) + " " + m.size() + " " + m.get(new Key("a", 1)) + " " + m.containsKey(c));
        System.out.println(m.containsKey(d) + " " + m.put(d, 30) + " " + m.get(e) + " " + m.containsKey(new Key(null, 1)) + " " + m.size());
        System.out.println(m.remove(new Key("a", 1)) + " " + m.size() + " " + m.get(a) + " " + m + " " + a.equals(null) + " " + a.equals("a") + " " + a.equals(a));

        Map<NoEquals, String> ne = new HashMap<>();
        NoEquals n1 = new NoEquals(7), n2 = new NoEquals(7);
        ne.put(n1, "one");
        System.out.println(ne.containsKey(n1) + " " + ne.containsKey(n2) + " " + (ne.get(n2) == null) + " " + ne.size() + " " + ne.remove(n2) + " " + ne.size());
        ne.put(n2, "two");
        System.out.println(ne.size() + " " + ne.get(n1) + " " + ne.get(n2) + " " + ne.remove(n1) + " " + ne.size() + " " + ne.get(n2));

        Map<BadKey, Integer> bad = new HashMap<>();
        BadKey k1 = new BadKey(1), k2 = new BadKey(2), k3 = new BadKey(3);
        bad.put(k1, 1);
        bad.put(k2, 2);
        bad.put(k3, 3);
        System.out.println(bad.size() + " " + bad.get(k1) + " " + bad.get(k2) + " " + bad.get(k3) + " " + bad.containsKey(new BadKey(1)) + " " + bad.remove(k2) + " " + bad.size());
        System.out.println(bad.put(k1, 10) + " " + bad.get(k1) + " " + bad.size());

        Map<List<Integer>, String> lists = new HashMap<>();
        ArrayList<Integer> key = new ArrayList<>(List.of(1, 2));
        lists.put(key, "first");
        lists.put(new ArrayList<>(List.of(3, 4)), "second");
        System.out.println(lists.size() + " " + lists.get(new ArrayList<>(List.of(1, 2))) + " " + lists.containsKey(new ArrayList<>(List.of(3, 4))));
        key.add(3);
        System.out.println(lists.size() + " " + lists.containsKey(key) + " " + (lists.get(key) == null) + " " + lists.containsValue("first") + " " + lists.remove(key) + " " + lists.size());
        System.out.println(lists.containsKey(new ArrayList<>(List.of(1, 2, 3))) + " " + lists.containsKey(new ArrayList<>(List.of(1, 2))));
        key.remove(Integer.valueOf(3));
        System.out.println(lists.get(key) + " " + lists.containsKey(new ArrayList<>(List.of(1, 2))) + " " + lists.size());

        Map<int[], String> arrays = new HashMap<>();
        int[] x = {1, 2}, y = {1, 2}, z = {1, 2};
        arrays.put(x, "x");
        System.out.println(arrays.containsKey(x) + " " + arrays.containsKey(y) + " " + arrays.containsKey(z) + " " + (arrays.get(y) == null) + " " + arrays.size());
        arrays.put(y, "y");
        System.out.println(arrays.size() + " " + arrays.get(x) + " " + arrays.get(y) + " " + arrays.remove(z) + " " + arrays.remove(y) + " " + arrays.size() + " " + arrays.containsKey(x) + " " + arrays.containsKey(y));
        arrays.put(z, "z");
        System.out.println(arrays.size() + " " + arrays.containsKey(x) + " " + arrays.containsKey(z));
    }
}
