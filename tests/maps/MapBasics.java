import java.util.HashMap;
import java.util.Map;

/** The basic methods of `Map` on a `HashMap`. */
class MapBasics {
    public static void main(String[] args) {
        Map<String, Integer> m = new HashMap<>();
        System.out.println(m.isEmpty() + " " + m.size() + " " + m + " " + m.put("a", 1) + " " + m.put("b", 2));
        System.out.println(m.put("a", 10) + " " + m.get("a") + " " + m.get("zz") + " " + m.containsKey("b") + " " + m.containsKey("zz"));
        System.out.println(m.containsValue(10) + " " + m.containsValue(1) + " " + m.size());
        m.put(null, 99);
        m.put("n", null);
        System.out.println(m.get(null) + " " + m.containsKey(null) + " " + m.containsValue(null) + " " + m.get("n") + " " + m.containsKey("n") + " " + m.size());
        System.out.println(m.remove("n") + " " + m.remove("n") + " " + m.remove(null) + " " + m.containsKey(null) + " " + m.size());
        System.out.println(m.remove("a", 99) + " " + m.remove("a", 10) + " " + m.get("a") + " " + m.size());
        m.put("k", null);
        System.out.println(m.remove("k", null) + " " + m.containsKey("k") + " " + m.remove("k", "x") + " " + m.size());
        m.put(null, null);
        System.out.println(m.remove(null, null) + " " + m.size() + " " + m.isEmpty());
        Map<String, Integer> p = new HashMap<>();
        p.put("x", 1);
        p.put("y", 2);
        p.put("z", 3);
        m.putAll(p);
        System.out.println(m + " " + m.size());
        Map<String, Integer> q = new HashMap<>();
        q.put("z", 3);
        q.put("x", 1);
        q.put("y", 2);
        System.out.println(m.equals(q) + " " + (m.hashCode() == q.hashCode()) + " " + m.hashCode() + " " + m.equals(null) + " " + m.equals("no"));
        System.out.println(q + " " + q.hashCode());
        q.put(null, 5);
        System.out.println(m.equals(q) + " " + q.equals(m));
        m.clear();
        System.out.println(m + " " + m.isEmpty() + " " + m.size() + " " + m.get("x"));
        Map<Object, Object> self = new HashMap<>();
        self.put("a", 1);
        self.put("self", self);
        System.out.println(self + " " + self.size() + " " + (self.get("self") == self) + " " + self.equals(self));
        Object[] keys = self.keySet().toArray();
        System.out.println(keys.length + " " + keys[0] + " " + (keys[1] == self));
    }
}
