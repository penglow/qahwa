import java.util.ArrayList;
import java.util.ConcurrentModificationException;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

/** Changing a map while iterating over it, and the cases that are allowed. */
class ChangedInLoop {
    public static void main(String[] args) {
        Map<String, Integer> m = new HashMap<>();
        m.put("a", 1);
        m.put("b", 2);
        m.put("c", 3);
        m.put("d", 4);
        List<String> seen = new ArrayList<>();
        try {
            for (String k : m.keySet()) {
                seen.add(k);
                if (k.equals("b")) m.remove("d");
            }
        } catch (ConcurrentModificationException ex) {
            System.out.println("keys " + seen + " " + ex.getClass().getSimpleName() + " " + ex.getMessage());
        }

        seen.clear();
        try {
            for (Integer v : m.values()) {
                seen.add("v" + v);
                if (v == 1) m.put("z", 9);
            }
        } catch (ConcurrentModificationException ex) {
            System.out.println("values " + seen + " " + ex.getMessage());
        }

        seen.clear();
        try {
            for (Map.Entry<String, Integer> e : m.entrySet()) {
                seen.add(e.getKey());
                if (e.getKey().equals("a")) m.remove("b");
            }
        } catch (ConcurrentModificationException ex) {
            System.out.println("entries " + seen + " " + ex.getMessage());
        }

        seen.clear();
        try {
            m.forEach((k, v) -> {
                seen.add(k);
                if (k.equals("a")) m.put("new", 1);
            });
        } catch (ConcurrentModificationException ex) {
            System.out.println("forEach " + seen + " " + ex.getMessage());
        }

        Map<String, Integer> m2 = new HashMap<>();
        m2.put("a", 1);
        m2.put("b", 2);
        m2.put("c", 3);
        for (Map.Entry<String, Integer> e : m2.entrySet()) e.setValue(e.getValue() * 10);
        System.out.println("setValue in loop " + m2);

        Map<String, Integer> single = new HashMap<>();
        single.put("only", 1);
        for (String k : single.keySet()) single.remove(k);
        System.out.println("single " + single + " " + single.size());

        Map<String, Integer> m3 = new HashMap<>();
        m3.put("a", 1);
        m3.put("b", 2);
        m3.put("c", 3);
        m3.put("d", 4);
        List<String> order = new ArrayList<>(m3.keySet());
        String lastKey = order.get(order.size() - 1);
        for (String k : m3.keySet()) if (k.equals(lastKey)) m3.remove(k);
        System.out.println("last " + lastKey + " " + m3 + " " + m3.size());

        Map<String, Integer> it = new HashMap<>();
        it.put("a", 1);
        it.put("b", 2);
        it.put("c", 3);
        it.put("d", 4);
        Iterator<Map.Entry<String, Integer>> iter = it.entrySet().iterator();
        while (iter.hasNext()) {
            Map.Entry<String, Integer> e = iter.next();
            if (e.getValue() % 2 == 0) iter.remove();
        }
        System.out.println("iterator removed " + it + " " + it.size());
        Iterator<String> ik = it.keySet().iterator();
        try { ik.remove(); } catch (IllegalStateException ex) { System.out.println("remove before next " + ex.getMessage()); }
        ik.next();
        ik.remove();
        try { ik.remove(); } catch (IllegalStateException ex) { System.out.println("remove twice " + ex.getMessage()); }
        Iterator<Integer> iv = it.values().iterator();
        it.put("x", 9);
        try { iv.next(); } catch (ConcurrentModificationException ex) { System.out.println("stale iterator " + ex.getClass().getSimpleName()); }

        Map<String, Integer> c = new HashMap<>();
        c.put("a", 1);
        try {
            c.computeIfAbsent("b", k -> { c.put("c", 3); return 2; });
        } catch (ConcurrentModificationException ex) {
            System.out.println("computeIfAbsent " + c + " " + c.size());
        }
        System.out.println("after computeIfAbsent " + c);

        Map<String, Integer> c2 = new HashMap<>();
        c2.put("a", 1);
        try {
            c2.compute("a", (k, v) -> { c2.put("z", 0); return v + 1; });
        } catch (ConcurrentModificationException ex) {
            System.out.println("compute " + c2 + " " + c2.size());
        }

        Map<String, Integer> c3 = new HashMap<>();
        c3.put("a", 1);
        try {
            c3.merge("a", 2, (x, y) -> { c3.put("z", 0); return x + y; });
        } catch (ConcurrentModificationException ex) {
            System.out.println("merge " + c3 + " " + c3.size());
        }
    }
}
