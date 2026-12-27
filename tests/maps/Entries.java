import java.util.AbstractMap;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** `Map.Entry` objects: the map's own entries, `Map.entry`, simple entries and comparators. */
class Entries {
    public static void main(String[] args) {
        Map<String, Integer> m = new HashMap<>();
        m.put("b", 2);
        m.put("a", 1);
        m.put("c", 3);
        Map.Entry<String, Integer> e = m.entrySet().iterator().next();
        System.out.println(e.getKey() + " " + e.getValue() + " " + e + " " + e.setValue(20) + " " + e.getValue() + " " + m.get(e.getKey()));
        System.out.println(e.hashCode() + " " + (e.getKey().hashCode() ^ e.getValue().hashCode()));
        System.out.println(e.equals(new AbstractMap.SimpleEntry<>(e.getKey(), e.getValue())) + " " + e.equals(new AbstractMap.SimpleImmutableEntry<>(e.getKey(), e.getValue())) + " " + e.equals(Map.entry(e.getKey(), e.getValue())) + " " + e.equals(null) + " " + e.equals("x") + " " + e.equals(new AbstractMap.SimpleEntry<>(e.getKey(), 999)));

        Map.Entry<String, Integer> me = Map.entry("k", 7);
        System.out.println(me.getKey() + " " + me.getValue() + " " + me + " " + me.hashCode() + " " + me.equals(new AbstractMap.SimpleEntry<>("k", 7)) + " " + new AbstractMap.SimpleEntry<>("k", 7).equals(me));
        try { me.setValue(8); } catch (UnsupportedOperationException ex) { System.out.println("Map.entry setValue " + ex.getClass().getSimpleName()); }
        try { Map.entry(null, 1); } catch (NullPointerException ex) { System.out.println("Map.entry null key " + ex.getMessage()); }
        try { Map.entry("k", null); } catch (NullPointerException ex) { System.out.println("Map.entry null value " + ex.getMessage()); }

        AbstractMap.SimpleEntry<String, Integer> se = new AbstractMap.SimpleEntry<>("s", 1);
        AbstractMap.SimpleEntry<String, Integer> se2 = new AbstractMap.SimpleEntry<>(se);
        System.out.println(se + " " + se.setValue(2) + " " + se + " " + se2 + " " + se.equals(se2) + " " + se2.equals(se) + " " + se.hashCode() + " " + ("s".hashCode() ^ 2));
        se2.setValue(null);
        System.out.println(se2 + " " + se2.getValue() + " " + se2.equals(se) + " " + se2.equals(null) + " " + se2.equals("s=2"));
        AbstractMap.SimpleEntry<String, Integer> nulls = new AbstractMap.SimpleEntry<>(null, null);
        System.out.println(nulls + " " + nulls.getKey() + " " + nulls.getValue() + " " + nulls.hashCode() + " " + new AbstractMap.SimpleEntry<String, Integer>(null, null).equals(nulls));

        AbstractMap.SimpleImmutableEntry<String, Integer> ie = new AbstractMap.SimpleImmutableEntry<>("i", 5);
        AbstractMap.SimpleImmutableEntry<String, Integer> ie2 = new AbstractMap.SimpleImmutableEntry<>(se);
        System.out.println(ie + " " + ie.getKey() + " " + ie.getValue() + " " + ie2 + " " + ie.equals(ie2) + " " + ie2.equals(ie) + " " + ie.hashCode());
        try { ie.setValue(6); } catch (UnsupportedOperationException ex) { System.out.println("SimpleImmutableEntry setValue " + ex.getClass().getSimpleName()); }
        System.out.println(new AbstractMap.SimpleImmutableEntry<>(null, 1) + " " + new AbstractMap.SimpleImmutableEntry<>("x", null));

        Map.Entry<String, Integer> copy1 = Map.Entry.copyOf(se);
        Map.Entry<String, Integer> copy2 = Map.Entry.copyOf(me);
        System.out.println(copy1 + " " + copy2 + " " + copy1.equals(se) + " " + copy2.equals(me) + " " + copy1.hashCode());
        try { copy1.setValue(99); } catch (UnsupportedOperationException ex) { System.out.println("copyOf setValue " + ex.getMessage()); }
        try { Map.Entry.copyOf(null); } catch (NullPointerException ex) { System.out.println("copyOf null " + ex.getMessage()); }
        System.out.println(se + " " + copy1);

        List<Map.Entry<String, Integer>> list = new ArrayList<>(List.of(Map.entry("pear", 3), Map.entry("fig", 1), Map.entry("apple", 2), Map.entry("kiwi", 2)));
        List<Map.Entry<String, Integer>> l1 = new ArrayList<>(list);
        Collections.sort(l1, Map.Entry.comparingByKey());
        System.out.println(l1);
        List<Map.Entry<String, Integer>> l2 = new ArrayList<>(list);
        l2.sort(Map.Entry.comparingByValue());
        System.out.println(l2);
        List<Map.Entry<String, Integer>> l3 = new ArrayList<>(list);
        Collections.sort(l3, Map.Entry.comparingByKey(Comparator.reverseOrder()));
        System.out.println(l3);
        List<Map.Entry<String, Integer>> l4 = new ArrayList<>(list);
        Collections.sort(l4, Map.Entry.comparingByValue(Comparator.reverseOrder()));
        System.out.println(l4);
        Comparator<Map.Entry<String, Integer>> byValueThenKey = Map.Entry.<String, Integer>comparingByValue().thenComparing(Map.Entry.comparingByKey());
        List<Map.Entry<String, Integer>> l5 = new ArrayList<>(list);
        l5.sort(byValueThenKey);
        System.out.println(l5);

        Map<String, Integer> sortedByKey = new HashMap<>();
        sortedByKey.put("z", 1);
        sortedByKey.put("a", 2);
        List<Map.Entry<String, Integer>> fromMap = new ArrayList<>(sortedByKey.entrySet());
        fromMap.sort(Map.Entry.comparingByKey());
        System.out.println(fromMap + " " + fromMap.get(0).getKey());
    }
}
