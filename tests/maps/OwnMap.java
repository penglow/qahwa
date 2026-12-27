import java.util.AbstractMap;
import java.util.AbstractSet;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Classes that implement only `entrySet` (for a map) or only `iterator` and `size` (for a set). */
class OwnMap {
    static class BackedMap extends AbstractMap<String, Integer> {
        final HashMap<String, Integer> data = new HashMap<>();
        public Set<Map.Entry<String, Integer>> entrySet() { return data.entrySet(); }
    }

    static class BackedSet extends AbstractSet<String> {
        final ArrayList<String> data;
        BackedSet(List<String> items) { data = new ArrayList<>(items); }
        public Iterator<String> iterator() {
            return new Iterator<String>() {
                int next;
                public boolean hasNext() { return next < data.size(); }
                public String next() { return data.get(next++); }
                public void remove() { data.remove(--next); }
            };
        }
        public int size() { return data.size(); }
    }

    public static void main(String[] args) {
        BackedMap om = new BackedMap();
        om.data.put("a", 1);
        om.data.put("b", 2);
        om.data.put("n", null);
        System.out.println(om.size() + " " + om.isEmpty() + " " + om + " " + om.get("a") + " " + om.get("n") + " " + om.get("zz"));
        System.out.println(om.containsKey("a") + " " + om.containsKey("n") + " " + om.keySet().contains("n") + " " + om.containsValue(2) + " " + om.containsValue(null) + " " + om.containsValue(9));
        System.out.println(om.keySet() + " " + om.values() + " " + om.entrySet() + " " + om.keySet().size() + " " + om.values().size() + " " + om.entrySet().size());
        try { om.put("c", 3); } catch (UnsupportedOperationException ex) { System.out.println("put " + ex.getMessage() + " " + om.size()); }
        om.putAll(new HashMap<>());
        System.out.println("empty putAll ok " + om.size());
        Map<String, Integer> src = new HashMap<>();
        src.put("x", 9);
        try { om.putAll(src); } catch (UnsupportedOperationException ex) { System.out.println("putAll " + ex.getMessage() + " " + om.size() + " " + om.containsKey("x")); }
        System.out.println(om.remove("b") + " " + om + " " + om.remove("zz") + " " + om.remove("n") + " " + om.containsKey("n") + " " + om.size());
        System.out.println(om.keySet().remove("a") + " " + om + " " + om.isEmpty());
        om.data.put("p", 5);
        om.data.put("q", 6);
        Map<String, Integer> other = new HashMap<>();
        other.put("p", 5);
        other.put("q", 6);
        System.out.println(om.equals(other) + " " + (om.hashCode() == other.hashCode()) + " " + om.hashCode() + " " + om.keySet().hashCode() + " " + om.values());
        System.out.println(om.getOrDefault("p", 0) + " " + om.getOrDefault("zz", 0) + " " + om.putIfAbsent("p", 9));
        try { om.putIfAbsent("zz", 9); } catch (UnsupportedOperationException ex) { System.out.println("putIfAbsent absent throws"); }
        try { om.computeIfAbsent("zz", k -> 1); } catch (UnsupportedOperationException ex) { System.out.println("computeIfAbsent throws"); }
        try { om.compute("p", (k, v) -> v + 1); } catch (UnsupportedOperationException ex) { System.out.println("compute throws"); }
        try { om.merge("p", 1, Integer::sum); } catch (UnsupportedOperationException ex) { System.out.println("merge present throws"); }
        om.clear();
        System.out.println(om + " " + om.size() + " " + om.isEmpty());

        BackedSet bs = new BackedSet(List.of("a", "b", "c"));
        System.out.println(bs.size() + " " + bs.isEmpty() + " " + bs + " " + bs.contains("b") + " " + bs.contains("z") + " " + bs.contains(null));
        System.out.println(bs.containsAll(List.of("a", "c")) + " " + bs.containsAll(List.of("a", "z")) + " " + bs.containsAll(List.of()));
        System.out.println(bs.hashCode() + " " + new HashSet<>(List.of("a", "b", "c")).hashCode() + " " + bs.equals(new HashSet<>(List.of("c", "b", "a"))) + " " + bs.equals(new HashSet<>(List.of("a", "b"))) + " " + bs.equals(List.of("a", "b", "c")));
        Object[] oa = bs.toArray();
        String[] sa = bs.toArray(new String[0]);
        String[] big = bs.toArray(new String[5]);
        String[] fn = bs.toArray(n -> new String[n]);
        System.out.println(oa.length + " " + oa[0] + " " + sa.length + " " + sa[1] + " " + big.length + " " + big[bs.size()] + " " + fn.length + " " + fn[2]);
        try { bs.add("d"); } catch (UnsupportedOperationException ex) { System.out.println("set add " + ex.getMessage()); }
        try { bs.addAll(List.of("d")); } catch (UnsupportedOperationException ex) { System.out.println("set addAll throws"); }
        System.out.println(bs.remove("b") + " " + bs + " " + bs.remove("zz") + " " + bs.size());
        System.out.println(bs.removeAll(List.of("a", "zz")) + " " + bs + " " + bs.removeAll(List.of("a")));
        BackedSet bs2 = new BackedSet(List.of("a", "b", "c"));
        System.out.println(bs2.retainAll(List.of("b", "c", "d", "e")) + " " + bs2 + " " + bs2.containsAll(List.of("b", "c")));
        BackedSet bs3 = new BackedSet(List.of("a"));
        System.out.println(bs3.removeAll(List.of("a", "b", "c", "d", "e")) + " " + bs3 + " " + bs3.isEmpty());
        BackedSet bs4 = new BackedSet(List.of("a", "b", "c", "d"));
        System.out.println(bs4.removeAll(List.of("b", "d")) + " " + bs4);
        bs4.clear();
        System.out.println(bs4 + " " + bs4.isEmpty() + " " + bs4.size());
    }
}
