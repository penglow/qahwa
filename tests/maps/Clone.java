import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/** `clone` of a `HashMap` and a `HashSet`: independent copies with the same order. */
class Clone {
    public static void main(String[] args) {
        HashMap<String, Integer> m = new HashMap<>();
        for (int i = 0; i < 12; i++) m.put("k" + i, i * i);
        m.remove("k3");
        m.remove("k7");
        @SuppressWarnings("unchecked")
        HashMap<String, Integer> c = (HashMap<String, Integer>) m.clone();
        System.out.println((m == c) + " " + m.equals(c) + " " + (m.hashCode() == c.hashCode()) + " " + m);
        System.out.println(c + " " + m.keySet().equals(c.keySet()) + " " + new ArrayList<>(m.keySet()).equals(new ArrayList<>(c.keySet())));
        c.put("k100", 100);
        c.remove("k1");
        c.put("k0", -1);
        System.out.println("orig " + m.get("k0") + " " + m.containsKey("k1") + " " + m.containsKey("k100") + " " + m.size());
        System.out.println("clone " + c.get("k0") + " " + c.containsKey("k1") + " " + c.containsKey("k100") + " " + c.size());
        m.put("k200", 200);
        m.remove("k2");
        System.out.println(c.containsKey("k200") + " " + c.containsKey("k2") + " " + c.size() + " " + m.size());

        Map.Entry<String, Integer> ce = c.entrySet().iterator().next();
        ce.setValue(-99);
        System.out.println(m.containsValue(-99) + " " + c.containsValue(-99) + " " + c.get(ce.getKey()));

        HashMap<String, Integer> empty = new HashMap<>();
        @SuppressWarnings("unchecked")
        HashMap<String, Integer> emptyClone = (HashMap<String, Integer>) empty.clone();
        emptyClone.put("x", 1);
        System.out.println(empty.isEmpty() + " " + emptyClone.size() + " " + emptyClone.get("x"));

        HashMap<String, Integer> one = new HashMap<>();
        one.put("only", 1);
        @SuppressWarnings("unchecked")
        HashMap<String, Integer> oneClone = (HashMap<String, Integer>) one.clone();
        one.clear();
        System.out.println(one.isEmpty() + " " + oneClone.size() + " " + oneClone + " " + oneClone.hashCode());

        HashSet<String> s = new HashSet<>();
        for (String k : new String[] {"red", "green", "blue", "cyan", "magenta"}) s.add(k);
        s.remove("green");
        @SuppressWarnings("unchecked")
        HashSet<String> sc = (HashSet<String>) s.clone();
        System.out.println((s == sc) + " " + s.equals(sc) + " " + (s.hashCode() == sc.hashCode()) + " " + s + " " + sc);
        sc.add("yellow");
        sc.remove("blue");
        System.out.println(s + " " + s.contains("yellow") + " " + s.contains("blue") + " " + sc.contains("blue"));
        s.add("white");
        System.out.println(sc.contains("white") + " " + sc.size() + " " + s.size());
        HashSet<String> se = new HashSet<>();
        @SuppressWarnings("unchecked")
        HashSet<String> sec = (HashSet<String>) se.clone();
        sec.add("a");
        System.out.println(se.isEmpty() + " " + sec.size());
    }
}
