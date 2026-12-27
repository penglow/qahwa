import java.util.AbstractMap;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** The collection views of a `HashMap`: changes in both directions and refused adds. */
class Views {
    static void show(String what, Collection<?> c) {
        System.out.println(what + " " + c + " " + c.size());
    }

    static void show(String what, Map<?, ?> m) {
        System.out.println(what + " " + m + " " + m.size());
    }

    public static void main(String[] args) {
        Map<String, Integer> m = new HashMap<>();
        m.put("a", 1);
        m.put("b", 2);
        m.put("c", 3);
        m.put("d", 2);
        m.put("e", 5);
        Set<String> keys = m.keySet();
        Collection<Integer> vals = m.values();
        Set<Map.Entry<String, Integer>> entries = m.entrySet();
        show("map", m);
        show("keys", keys);
        show("values", vals);
        show("entries", entries);

        System.out.println(keys.remove("b") + " " + keys.remove("zz") + " " + m + " " + keys.size());
        System.out.println(vals.remove(2) + " " + vals.remove(2) + " " + m + " " + m.containsKey("d"));
        Map.Entry<String, Integer> e = entries.iterator().next();
        System.out.println(e + " " + entries.contains(new AbstractMap.SimpleEntry<>(e.getKey(), e.getValue())) + " " + entries.contains(new AbstractMap.SimpleEntry<>(e.getKey(), -99)) + " " + entries.contains("x"));
        System.out.println(entries.remove(new AbstractMap.SimpleEntry<>("c", 99)) + " " + entries.remove(new AbstractMap.SimpleEntry<>("c", 3)) + " " + m.containsKey("c"));
        System.out.println(keys.contains("a") + " " + keys.contains(1) + " " + vals.contains("1") + " " + vals.contains(2));

        m.put("f", 6);
        show("keys after put", keys);
        show("vals after put", vals);
        m.remove("a");
        System.out.println(keys.contains("a") + " " + keys.size() + " " + vals.size() + " " + entries.size());
        m.clear();
        show("after clear map", m);
        show("after clear keys", keys);
        show("after clear vals", vals);
        show("after clear entries", entries);
        m.put("x", 1);
        m.put("y", 2);
        m.put("z", 3);
        show("refilled keys", keys);

        try { keys.add("new"); } catch (UnsupportedOperationException ex) { System.out.println("keys.add " + ex.getMessage()); }
        try { keys.addAll(List.of("p", "q")); } catch (UnsupportedOperationException ex) { System.out.println("keys.addAll caught"); }
        try { vals.add(4); } catch (UnsupportedOperationException ex) { System.out.println("vals.add caught"); }
        try { vals.addAll(List.of(4, 5)); } catch (UnsupportedOperationException ex) { System.out.println("vals.addAll caught"); }
        try { entries.add(new AbstractMap.SimpleEntry<>("w", 4)); } catch (UnsupportedOperationException ex) { System.out.println("entries.add caught"); }
        try { entries.addAll(List.of(new AbstractMap.SimpleEntry<>("w", 4))); } catch (UnsupportedOperationException ex) { System.out.println("entries.addAll caught"); }
        show("unchanged map", m);

        Iterator<Map.Entry<String, Integer>> it = entries.iterator();
        Map.Entry<String, Integer> first = it.next();
        System.out.println(first.setValue(100) + " " + m.get(first.getKey()) + " " + entries.contains(new AbstractMap.SimpleEntry<>(first.getKey(), 100)));
        it.remove();
        System.out.println("after iterator remove " + m + " " + entries.size());

        m.put("u", 1);
        m.put("v", 2);
        m.put("w", 3);
        System.out.println(keys.removeIf(k -> k.compareTo("v") > 0) + " " + m + " " + keys.size());
        System.out.println(vals.removeIf(v -> v > 50) + " " + m);
        System.out.println(entries.removeIf(en -> en.getValue() == 2) + " " + m);

        for (int i = 10; i < 20; i++) m.put("k" + i, i);
        System.out.println(keys.retainAll(List.of("k10", "k11", "k12", "k13", "k14", "k15", "missing")) + " " + keys + " " + m.size());
        m.put("q1", 1);
        m.put("q2", 2);
        m.put("q3", 3);
        List<String> bigger = new ArrayList<>();
        for (int i = 0; i < 30; i++) bigger.add("q" + i);
        bigger.add("k10");
        System.out.println(keys.removeAll(bigger) + " " + keys + " " + entries.size());
        System.out.println(keys.retainAll(List.of("k12", "k13", "k14", "k15")) + " " + keys);
        System.out.println(keys.equals(new HashSet<>(List.of("k12", "k13", "k14", "k15"))) + " " + keys.hashCode() + " " + keys.isEmpty());

        m.put("n1", 1);
        m.put("n2", 2);
        Object[] oa = keys.toArray();
        String[] sa = keys.toArray(new String[0]);
        String[] big = keys.toArray(new String[10]);
        Integer[] va = vals.toArray(n -> new Integer[n]);
        Map.Entry<?, ?>[] ea = entries.toArray(new Map.Entry<?, ?>[0]);
        System.out.println(oa.length + " " + Arrays.toString(oa) + " " + sa.length + " " + sa[0] + " " + big.length + " " + big[sa.length] + " " + va.length + " " + va[0] + " " + ea.length + " " + ea[0]);
        System.out.println("entries array " + Arrays.toString(entries.toArray(new Map.Entry<?, ?>[0])));
    }
}
