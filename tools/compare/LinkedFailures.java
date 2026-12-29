import java.util.*;
import java.util.function.*;

/** What linked maps and sets refuse, and functions, keys and values that fail inside them: the lines of the JDK in the
 * traces count, too. The argument is the number of the case. */
class LinkedFailures {
    static int zero;
    static boolean broken;

    /** Fails when a map asks it something, once `broken` is set. */
    static class Bad implements Comparable<Bad> {
        final int id;
        Bad(int id) { this.id = id; }
        public int hashCode() { return broken && id == 0 ? 1 / zero : 7; }
        public boolean equals(Object o) { return broken && id != 1 ? 1 / zero == 1 : o == this; }
        public String toString() { return "" + 1 / zero; }
        public int compareTo(Bad o) { return Integer.compare(id, o.id); }
    }

    static LinkedHashMap<Object, Object> map() {
        LinkedHashMap<Object, Object> m = new LinkedHashMap<>();
        for (int i = 1; i < 4; i++) m.put("k" + i, i);
        return m;
    }

    static LinkedHashMap<Object, Object> bad(int n) {
        broken = false;
        LinkedHashMap<Object, Object> m = new LinkedHashMap<>();
        for (int i = 1; i <= n; i++) m.put(new Bad(i), new Bad(i));
        broken = true;
        return m;
    }

    static LinkedHashSet<Object> badSet() {
        broken = false;
        LinkedHashSet<Object> s = new LinkedHashSet<>();
        s.add(new Bad(1));
        broken = true;
        return s;
    }

    static Object fail(Object a, Object b) { throw new IllegalStateException(a + " " + b); }
    static void fail(Object a) { throw new IllegalStateException("on " + a); }

    @SuppressWarnings("unchecked")
    static void go(int n) {
        LinkedHashMap<Object, Object> m = map();
        LinkedHashMap<Object, Object> rev = new LinkedHashMap<>();
        rev.put("r1", 1); rev.put("r2", 2);
        SequencedMap<Object, Object> rm = rev.reversed();
        LinkedHashSet<Object> s = new LinkedHashSet<>();
        s.add("s1"); s.add("s2");
        Bad x = new Bad(0), y = new Bad(5);
        switch (n) {
            case 0 -> { for (Object k : m.keySet()) m.remove(k); }
            case 1 -> { for (Object v : m.values()) m.put("z", 1); }
            case 2 -> { for (Map.Entry<Object, Object> e : m.entrySet()) m.clear(); }
            case 3 -> { for (Object k : m.sequencedKeySet()) m.put("z", 1); }
            case 4 -> { for (Object v : m.sequencedValues()) m.remove("k1"); }
            case 5 -> { for (Map.Entry<Object, Object> e : m.sequencedEntrySet()) m.remove(e.getKey()); }
            case 6 -> { for (Object k : rm.keySet()) rev.remove(k); }
            case 7 -> { for (Object v : rm.values()) rev.put("z", 1); }
            case 8 -> { for (Map.Entry<Object, Object> e : rm.entrySet()) rev.clear(); }
            case 9 -> { Iterator<Object> it = m.keySet().iterator(); it.next(); it.next(); it.next(); it.next(); }
            case 10 -> { Iterator<Object> it = m.values().iterator(); it.next(); it.next(); it.next(); it.next(); }
            case 11 -> { Iterator<Map.Entry<Object, Object>> it = m.entrySet().iterator(); it.next(); it.next(); it.next(); it.next(); }
            case 12 -> { Iterator<Object> it = rm.keySet().iterator(); it.next(); it.next(); it.next(); }
            case 13 -> { Iterator<Object> it = rm.values().iterator(); it.next(); it.next(); it.next(); }
            case 14 -> { Iterator<Map.Entry<Object, Object>> it = rm.entrySet().iterator(); it.next(); it.next(); it.next(); }
            case 15 -> { Iterator<Object> it = s.iterator(); it.next(); it.next(); it.next(); }
            case 16 -> { Iterator<Object> it = m.keySet().iterator(); it.next(); it.remove(); it.remove(); }
            case 17 -> { Iterator<Object> it = m.values().iterator(); it.next(); it.remove(); it.remove(); }
            case 18 -> { Iterator<Map.Entry<Object, Object>> it = m.entrySet().iterator(); it.next(); it.remove(); it.remove(); }
            case 19 -> { Iterator<Object> it = s.iterator(); it.next(); it.remove(); it.remove(); }
            case 20 -> { Iterator<Object> it = m.keySet().iterator(); it.remove(); }
            case 21 -> { Iterator<Object> it = m.keySet().iterator(); it.next(); m.put("z", 1); it.remove(); }
            case 22 -> new LinkedHashSet<Object>().removeFirst();
            case 23 -> new LinkedHashSet<Object>().removeLast();
            case 24 -> new LinkedHashSet<Object>().getFirst();
            case 25 -> new LinkedHashSet<Object>().getLast();
            case 26 -> ((SequencedSet<Object>) (Object) m.keySet()).removeFirst();
            case 27 -> ((SequencedCollection<Object>) (Object) m.values()).removeFirst();
            case 28 -> ((SequencedSet<Map.Entry<Object, Object>>) (Object) m.entrySet()).removeFirst();
            case 29 -> ((SequencedSet<Object>) (Object) rm.keySet()).removeFirst();
            case 30 -> ((SequencedSet<Object>) (Object) m.entrySet()).getFirst();
            case 31 -> ((SequencedCollection<Object>) (Object) m.values()).removeLast();
            case 32 -> rm.sequencedKeySet().removeFirst();
            case 33 -> new LinkedHashMap<Object, Object>(-1);
            case 34 -> new LinkedHashMap<Object, Object>(-1, 0.75f);
            case 35 -> new LinkedHashMap<Object, Object>(1, 0);
            case 36 -> new LinkedHashMap<Object, Object>(1, Float.NaN, true);
            case 37 -> new LinkedHashMap<Object, Object>(-1, 0.75f, true);
            case 38 -> LinkedHashMap.newLinkedHashMap(-1);
            case 39 -> new LinkedHashSet<Object>(-1);
            case 40 -> new LinkedHashSet<Object>(-1, 0.75f);
            case 41 -> new LinkedHashSet<Object>(1, 0);
            case 42 -> LinkedHashSet.newLinkedHashSet(-1);
            case 43 -> new LinkedHashMap<Object, Object>((Map<Object, Object>) null);
            case 44 -> new LinkedHashSet<Object>((Collection<Object>) null);
            case 45 -> m.keySet().add("z");
            case 46 -> m.values().add(9);
            case 47 -> m.entrySet().add(new AbstractMap.SimpleEntry<Object, Object>("z", 9));
            case 48 -> m.sequencedKeySet().addFirst("z");
            case 49 -> m.sequencedValues().addLast(9);
            case 50 -> m.sequencedEntrySet().addFirst(new AbstractMap.SimpleEntry<Object, Object>("z", 9));
            case 51 -> rm.sequencedKeySet().add("z");
            case 52 -> rm.sequencedValues().addFirst(9);
            case 53 -> rm.sequencedEntrySet().addLast(new AbstractMap.SimpleEntry<Object, Object>("z", 9));
            case 54 -> ((SequencedSet<Object>) (Object) rm.keySet()).addFirst("z");
            case 55 -> ((SequencedCollection<Object>) (Object) rm.values()).addFirst(9);
            case 56 -> m.computeIfAbsent("z", null);
            case 57 -> m.computeIfPresent("k1", null);
            case 58 -> m.compute("z", null);
            case 59 -> m.merge("z", 1, null);
            case 60 -> m.merge("z", null, (a, b) -> a);
            case 61 -> m.forEach(null);
            case 62 -> m.replaceAll(null);
            case 63 -> m.putAll(null);
            case 64 -> m.keySet().forEach(null);
            case 65 -> m.values().forEach(null);
            case 66 -> m.entrySet().forEach(null);
            case 67 -> rm.forEach(null);
            case 68 -> rm.replaceAll(null);
            case 69 -> s.forEach(null);
            case 70 -> s.removeIf(null);
            case 71 -> m.keySet().removeAll(null);
            case 72 -> m.values().retainAll(null);
            case 73 -> m.keySet().toArray((IntFunction<Object[]>) null);
            case 74 -> bad(3).get(x);
            case 75 -> bad(3).get(y);
            case 76 -> bad(3).getOrDefault(y, 1);
            case 77 -> bad(1).put(x, 1);
            case 78 -> bad(1).put(y, 1);
            case 79 -> bad(1).putIfAbsent(y, 1);
            case 80 -> bad(3).remove(x);
            case 81 -> bad(3).remove(y);
            case 82 -> bad(3).replace(y, 1);
            case 83 -> bad(3).replace(y, 1, 2);
            case 84 -> bad(3).computeIfAbsent(y, k -> 1);
            case 85 -> bad(3).computeIfPresent(y, (k, v) -> 1);
            case 86 -> bad(3).compute(y, (k, v) -> 1);
            case 87 -> bad(3).merge(y, 1, (k, v) -> 1);
            case 88 -> bad(3).containsKey(y);
            case 89 -> bad(3).containsValue(y);
            case 90 -> bad(3).keySet().contains(y);
            case 91 -> bad(3).keySet().remove(y);
            case 92 -> bad(3).values().contains(y);
            case 93 -> bad(3).values().remove(y);
            case 94 -> bad(3).entrySet().contains(new AbstractMap.SimpleEntry<Object, Object>(y, 1));
            case 95 -> bad(3).entrySet().remove(new AbstractMap.SimpleEntry<Object, Object>(y, 1));
            case 96 -> badSet().add(y);
            case 97 -> badSet().contains(y);
            case 98 -> badSet().remove(y);
            case 99 -> map().firstEntry().setValue(9);
            case 100 -> { LinkedHashMap<Object, Object> e = new LinkedHashMap<>(); e.put("a", 1); e.forEach((k, v) -> e.put("z", 1)); }
            case 101 -> { LinkedHashMap<Object, Object> e = new LinkedHashMap<>(); e.put("a", 1); e.replaceAll((k, v) -> { e.put("z", 1); return v; }); }
            case 102 -> { LinkedHashMap<Object, Object> e = new LinkedHashMap<>(); e.put("a", 1); e.keySet().forEach(k -> e.put("z", 1)); }
            case 103 -> { LinkedHashMap<Object, Object> e = new LinkedHashMap<>(); e.put("a", 1); e.values().forEach(v -> e.put("z", 1)); }
            case 104 -> { LinkedHashMap<Object, Object> e = new LinkedHashMap<>(); e.put("a", 1); e.entrySet().forEach(v -> e.put("z", 1)); }
            case 105 -> { LinkedHashMap<Object, Object> e = new LinkedHashMap<>(); e.put("a", 1); for (Object k : e.keySet()) e.put("z", 1); }
            case 106 -> { LinkedHashMap<Object, Object> e = new LinkedHashMap<>(); e.put("a", 1); for (Object v : e.values()) e.clear(); }
            case 107 -> { LinkedHashMap<Object, Object> e = new LinkedHashMap<>(); e.put("a", 1); for (Map.Entry<Object, Object> v : e.entrySet()) e.put("z", 1); }
            case 108 -> { LinkedHashMap<Object, Object> e = new LinkedHashMap<>(); e.put("a", 1); for (Object k : e.reversed().keySet()) e.put("z", 1); }
            case 109 -> { LinkedHashMap<Object, Object> e = new LinkedHashMap<>(); e.put("a", 1); e.reversed().keySet().forEach(k -> e.put("z", 1)); }
            case 110 -> { LinkedHashSet<Object> e = new LinkedHashSet<>(); e.add("a"); e.forEach(v -> e.add("b")); }
            case 111 -> { LinkedHashSet<Object> e = new LinkedHashSet<>(); e.add("a"); e.removeIf(v -> { e.add("b"); return false; }); }
            case 112 -> { LinkedHashSet<Object> e = new LinkedHashSet<>(); e.add("a"); for (Object v : e) e.add("b"); }
        }
    }

    public static void main(String[] args) {
        broken = false;
        go(Integer.parseInt(args[0]));
    }
}
