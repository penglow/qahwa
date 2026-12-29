import java.util.*;
class TreeCalls {
    static StringBuilder log = new StringBuilder();
    static Comparator<Integer> C = (a, b) -> { log.append(a).append('/').append(b).append(' '); return Integer.compare(a, b); };
    static void run(String n, java.util.function.Supplier<Object> r) {
        log.setLength(0); Object o;
        try { o = r.get(); } catch (Throwable t) { o = "!" + t; }
        System.out.println(n + ": " + log + "=> " + o);
    }
    static TreeMap<Integer, Integer> m() { var m = new TreeMap<Integer, Integer>(C); for (int i = 10; i <= 70; i += 10) m.put(i, i); return m; }
    public static void main(String[] a) {
        run("put empty", () -> new TreeMap<Integer, Integer>(C).put(1, 1));
        for (int k : new int[] {40, 5, 35, 70, 75}) {
            var m = m();
            run("get " + k, () -> m.get(k)); run("containsKey " + k, () -> m.containsKey(k)); run("floor " + k, () -> m.floorKey(k)); run("ceil " + k, () -> m.ceilingKey(k));
            run("lower " + k, () -> m.lowerKey(k)); run("higher " + k, () -> m.higherKey(k)); run("remove " + k, () -> m().remove(k));
            run("head " + k, () -> m.headMap(k)); run("tail " + k, () -> m.tailMap(k)); run("putIfAbsent " + k, () -> m().putIfAbsent(k, 1)); run("merge " + k, () -> m().merge(k, 1, Integer::sum));
            run("computeIfAbsent " + k, () -> m().computeIfAbsent(k, x -> 1)); run("computeIfAbsent null " + k, () -> m().computeIfAbsent(k, x -> null)); run("computeIfPresent " + k, () -> m().computeIfPresent(k, (x, y) -> null)); run("compute " + k, () -> m().compute(k, (x, y) -> null));
            run("getOrDefault " + k, () -> m.getOrDefault(k, 7)); run("replace " + k, () -> m().replace(k, 7)); run("remove2 " + k, () -> m().remove(k, 7));
            run("sub get " + k, () -> m.subMap(10, 60).get(k));  run("sub size " + k, () -> m.subMap(10, 60).size()); run("sub isEmpty " + k, () -> m.subMap(10, 60).isEmpty()); run("sub floor " + k, () -> m.subMap(10, true, 60, false).floorKey(k)); run("sub put " + k, () -> m().subMap(10, 60).put(k, 1)); run("desc sub " + k, () -> m.descendingMap().headMap(k)); run("desc sub sub" + k, () -> m.subMap(10, true, 60, true).headMap(k));
        }
        run("sub bad", () -> m().subMap(5, 3)); run("sub out", () -> m().subMap(10, 60).subMap(5, 20)); run("head null", () -> new TreeMap<Integer, Integer>().headMap(null)); run("get null", () -> new TreeMap<Integer, Integer>().get(null)); run("put null", () -> new TreeMap<Integer, Integer>().put(null, 1));
        run("put notcmp", () -> new TreeMap<Object, Integer>().put(new Object(), 1)); run("get null full", () -> m().get(null)); run("firstKey", () -> new TreeMap<Integer, Integer>().firstKey()); run("lastKey", () -> new TreeMap<Integer, Integer>().lastKey()); run("firstEntry", () -> new TreeMap<Integer, Integer>().firstEntry()); run("poll", () -> m().pollFirstEntry());
        run("entry set", () -> { m().firstEntry().setValue(3); return 0; });
        run("copy", () -> new TreeMap<>(m())); run("copy map", () -> { var h = new LinkedHashMap<Integer, Integer>(); h.put(2, 2); h.put(1, 1); return new TreeMap<>(h); }); run("putAll", () -> { var x = new TreeMap<Integer, Integer>(C); x.putAll(m()); return x; }); run("putAll cmp2", () -> { var x = new TreeMap<Integer, Integer>(C); x.putAll(new TreeMap<>(Map.of(1, 1, 2, 2))); return x; }); run("clone", () -> m().clone());
        run("equals", () -> m().equals(m())); run("containsValue", () -> m().containsValue(30));
        run("set addAll sorted", () -> { var x = new TreeSet<Integer>(C); x.addAll(new TreeSet<>(m().keySet())); return x; }); run("set copy", () -> new TreeSet<>(new TreeSet<>(m().keySet()))); run("set removeAll", () -> { var x = new TreeSet<>(m().keySet()); x.removeAll(List.of(10, 20)); return x; });
        run("compute cme", () -> { var m = m(); return m.computeIfAbsent(5, k -> { m.put(6, 6); return 1; }); }); run("merge cme", () -> { var m = m(); return m.merge(10, 1, (x, y) -> { m.put(6, 6); return 1; }); });
        run("putFirst", () -> { m().putFirst(1, 1); return 0; }); run("reversed", () -> m().reversed()); run("set addFirst", () -> { new TreeSet<Integer>().addFirst(1); return 0; }); run("getFirst", () -> new TreeSet<Integer>().getFirst()); run("cmp", () -> new TreeMap<Integer, Integer>().descendingMap().comparator() + " " + new TreeMap<Integer,Integer>().comparator());
        run("iter remove", () -> { var m = m(); var it = m.keySet().iterator(); it.next(); it.next(); it.remove(); return m; }); run("keySet remove", () -> { var m = m(); return m.keySet().remove(20) + "" + m; }); run("desc it", () -> { var l = new ArrayList<Object>(); m().descendingMap().forEach((k, v) -> l.add(k)); return l; }); run("sub it", () -> { var l = new ArrayList<Object>(); for (var k : m().subMap(20, 50).keySet()) l.add(k); return l; }); run("sub pollFirst", () -> m().subMap(20, true, 50, false).pollFirstEntry()); run("sub first", () -> m().subMap(20, 50).firstKey()); run("sub toString", () -> m().subMap(20, 50).toString()); run("sub clear", () -> { var m = m(); m.subMap(20, 50).clear(); return m; }); run("types", () -> m().subMap(20, 50).getClass() + " " + m().descendingMap().getClass() + m().keySet().getClass() + m().navigableKeySet().getClass() + m().firstEntry().getClass() + m().values().getClass() + m().entrySet().getClass());
    }
}
