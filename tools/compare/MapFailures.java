import java.util.*;
import java.util.function.*;

/** What maps and sets refuse, and functions, keys and values that fail inside them: the lines of the JDK in the traces
 * count, too. The argument is the number of the case. */
class MapFailures {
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

    /** A map with only what `AbstractMap` asks for. */
    static class Own extends AbstractMap<Object, Object> {
        final Set<Map.Entry<Object, Object>> in;
        Own(Object... all) {
            in = new HashSet<>();
            for (Object x : all) in.add(new AbstractMap.SimpleEntry<>(x, x));
        }
        public Set<Map.Entry<Object, Object>> entrySet() { return in; }
    }

    static HashMap<Object, Object> map() {
        HashMap<Object, Object> m = new HashMap<>();
        for (int i = 1; i < 4; i++) m.put("k" + i, i);
        return m;
    }

    static HashMap<Object, Object> bad(int n) {
        HashMap<Object, Object> m = new HashMap<>();
        for (int i = 1; i <= n; i++) m.put(new Bad(i), new Bad(i));
        broken = true;
        return m;
    }

    static Object fail(Object a, Object b) { throw new IllegalStateException(a + " " + b); }
    static void fail(Object a) { throw new IllegalStateException("on " + a); }

    static void go(int n) {
        Map<Object, Object> m = map(), un = Collections.unmodifiableMap(m);
        Map<Object, Object> one = Map.of(1, 2), two = Map.of(1, 2, 3, 4), single = Collections.singletonMap(1, 2), empty = Collections.emptyMap();
        Bad x = new Bad(0), y = new Bad(5);
        switch (n) {
            case 0 -> bad(1).put(x, 1);
            case 1 -> bad(1).put(y, 1);
            case 2 -> bad(2).put(y, 1);
            case 3 -> bad(3).get(x);
            case 4 -> bad(3).get(y);
            case 5 -> bad(3).containsKey(y);
            case 6 -> bad(3).getOrDefault(y, 1);
            case 7 -> bad(3).remove(x);
            case 8 -> bad(3).remove(y);
            case 9 -> bad(3).remove(y, 1);
            case 10 -> bad(3).replace(y, 1);
            case 11 -> bad(3).replace(y, 1, 2);
            case 12 -> bad(3).computeIfAbsent(x, k -> 1);
            case 13 -> bad(3).computeIfAbsent(y, k -> 1);
            case 14 -> bad(3).computeIfPresent(y, (k, v) -> 1);
            case 15 -> bad(3).compute(y, (k, v) -> 1);
            case 16 -> bad(3).merge(y, 1, (k, v) -> 1);
            case 17 -> bad(3).compute(x, (k, v) -> 1);
            case 18 -> bad(3).merge(x, 1, (k, v) -> 1);
            case 19 -> bad(3).putIfAbsent(y, 1);
            case 20 -> bad(3).containsValue(y);
            case 21 -> bad(3).toString();
            case 22 -> bad(3).keySet().contains(y);
            case 23 -> bad(3).keySet().remove(y);
            case 24 -> bad(3).values().contains(y);
            case 25 -> bad(3).values().remove(y);
            case 26 -> bad(3).entrySet().contains(new AbstractMap.SimpleEntry<>(y, 1));
            case 27 -> bad(3).entrySet().remove(new AbstractMap.SimpleEntry<>(y, 1));
            case 28 -> bad(3).equals(bad(3));
            case 29 -> new HashSet<>(bad(3).keySet()).add(x);
            case 30 -> new HashSet<Object>(List.of(x)).hashCode();
            case 31 -> { broken = true; new HashSet<Object>(List.of(x)); }
            case 32 -> { broken = true; Set.of(x); }
            case 33 -> { broken = true; Set.of(x, 1).contains(1); }
            case 34 -> { Set<Object> s = Set.of(y); broken = true; s.contains(y); }
            case 35 -> { Map<Object, Object> s = Map.of(y, 1); broken = true; s.get(y); }
            case 36 -> { Map<Object, Object> s = Map.of(y, 1); broken = true; s.containsKey(y); }
            case 37 -> { Map<Object, Object> s = Map.of(1, y); broken = true; s.containsValue(y); }
            case 38 -> { Own s = new Own(y); broken = true; s.get(y); }
            case 39 -> { Own s = new Own(y); broken = true; s.containsKey(y); }
            case 40 -> { Own s = new Own(y); broken = true; s.containsValue(y); }
            case 41 -> { Own s = new Own(y); broken = true; s.remove(y); }
            case 42 -> { Own s = new Own(y); s.toString(); }
            case 43 -> { Own s = new Own(x); broken = true; s.hashCode(); }
            case 44 -> { Own s = new Own(y); broken = true; s.keySet().contains(y); }
            case 45 -> { Own s = new Own(y); broken = true; s.values().contains(y); }
            case 46 -> new Own(1).put(1, 1);
            case 47 -> new Own(1).putAll(m);
            case 48 -> new Own(1).computeIfAbsent(2, k -> 1);
            case 49 -> new Own(1).merge(1, 1, MapFailures::fail);
            case 50 -> new Own(1).compute(1, MapFailures::fail);
            case 51 -> new Own(1).computeIfPresent(1, MapFailures::fail);
            case 52 -> new Own(1).forEach(MapFailures::fail);
            case 53 -> new Own(1).replaceAll(MapFailures::fail);
            case 54 -> new Own(1).putIfAbsent(2, 1);
            case 55 -> new Own(1).replace(1, 1);
            case 56 -> new Own(1).replace(1, 1, 1);
            case 57 -> m.forEach(MapFailures::fail);
            case 58 -> m.replaceAll(MapFailures::fail);
            case 59 -> m.computeIfAbsent("a", k -> fail(k, 1));
            case 60 -> m.computeIfPresent("k1", MapFailures::fail);
            case 61 -> m.compute("k1", MapFailures::fail);
            case 62 -> m.merge("k1", 1, MapFailures::fail);
            case 63 -> m.keySet().forEach(MapFailures::fail);
            case 64 -> m.values().forEach(MapFailures::fail);
            case 65 -> m.entrySet().forEach(MapFailures::fail);
            case 66 -> m.keySet().removeIf(k -> fail(k, 1) == null);
            case 67 -> m.forEach((k, v) -> m.put("z", 1));
            case 68 -> m.replaceAll((k, v) -> m.remove("k1"));
            case 69 -> m.computeIfAbsent("a", k -> m.put("z", 1));
            case 70 -> m.computeIfPresent("k1", (k, v) -> m.put("z", 1));
            case 71 -> m.compute("k1", (k, v) -> m.put("z", 1));
            case 72 -> m.merge("k1", 1, (k, v) -> m.put("z", 1));
            case 73 -> m.keySet().forEach(k -> m.remove(k));
            case 74 -> m.values().forEach(k -> m.put("z", 1));
            case 75 -> m.entrySet().forEach(k -> m.put("z", 1));
            case 76 -> { for (Object k : m.keySet()) m.remove(k); }
            case 77 -> { for (Object k : m.values()) m.put("z", 1); }
            case 78 -> { for (Map.Entry<Object, Object> e : m.entrySet()) m.clear(); }
            case 79 -> { Iterator<Object> it = m.keySet().iterator(); it.remove(); }
            case 80 -> { Iterator<Object> it = m.keySet().iterator(); it.next(); m.put("z", 1); it.remove(); }
            case 81 -> { Iterator<Object> it = m.values().iterator(); while (true) it.next(); }
            case 82 -> new HashMap<>().entrySet().iterator().next();
            case 83 -> new HashSet<>().iterator().next();
            case 84 -> new HashSet<>().iterator().remove();
            case 85 -> { Set<Object> s = new HashSet<>(List.of(1, 2, 3)); for (Object k : s) s.remove(k); }
            case 86 -> m.keySet().add(1);
            case 87 -> m.values().add(1);
            case 88 -> m.keySet().addAll(List.of(1));
            case 89 -> new HashMap<>(-1);
            case 90 -> new HashMap<>(1, 0);
            case 91 -> new HashMap<>(1, Float.NaN);
            case 92 -> new HashSet<>(-2);
            case 93 -> new HashSet<>(1, -1f);
            case 94 -> HashMap.newHashMap(-1);
            case 95 -> HashSet.newHashSet(-1);
            case 96 -> new HashMap<>(null);
            case 97 -> new HashSet<>(null);
            case 98 -> m.putAll(null);
            case 99 -> m.computeIfAbsent(1, null);
            case 100 -> m.compute(1, null);
            case 101 -> m.merge(1, null, (k, v) -> k);
            case 102 -> m.merge(1, 1, null);
            case 103 -> m.forEach(null);
            case 104 -> m.replaceAll(null);
            case 105 -> m.keySet().forEach(null);
            case 106 -> m.keySet().toArray(new Integer[0]);
            case 107 -> m.values().toArray(new String[5]);
            case 108 -> m.entrySet().toArray(new String[5]);
            case 109 -> new HashSet<>(List.of(1)).toArray(new String[0]);
            case 110 -> un.put(1, 1);
            case 111 -> un.remove(1);
            case 112 -> un.clear();
            case 113 -> un.putAll(m);
            case 114 -> un.compute(1, null);
            case 115 -> un.merge(1, 1, null);
            case 116 -> un.keySet().remove(1);
            case 117 -> un.values().clear();
            case 118 -> un.entrySet().iterator().next().setValue(1);
            case 119 -> { Iterator<Object> it = un.keySet().iterator(); it.next(); it.remove(); }
            case 120 -> { var it = un.entrySet().iterator(); it.next(); it.remove(); }
            case 121 -> un.forEach(MapFailures::fail);
            case 122 -> un.entrySet().forEach(MapFailures::fail);
            case 123 -> un.keySet().forEach(MapFailures::fail);
            case 124 -> Collections.unmodifiableMap(null);
            case 125 -> Collections.unmodifiableSet(null);
            case 126 -> Collections.unmodifiableSet(new HashSet<>()).add(1);
            case 127 -> one.put(1, 1);
            case 128 -> one.remove(1);
            case 129 -> one.get(null);
            case 130 -> one.containsKey(null);
            case 131 -> one.containsValue(null);
            case 132 -> two.get(null);
            case 133 -> two.containsKey(null);
            case 134 -> two.containsValue(null);
            case 135 -> two.putIfAbsent(1, 1);
            case 136 -> two.entrySet().iterator().next().setValue(1);
            case 137 -> two.keySet().remove(1);
            case 138 -> two.entrySet().clear();
            case 139 -> one.entrySet().clear();
            case 140 -> one.forEach(MapFailures::fail);
            case 141 -> Map.of(null, 1);
            case 142 -> Map.of(1, null);
            case 143 -> Map.of(1, 1, null, 1);
            case 144 -> Map.of(1, 1, 2, null);
            case 145 -> Map.of(1, 1, 1, 2);
            case 146 -> Map.ofEntries(Map.entry(1, 1), Map.entry(1, 2));
            case 147 -> Map.ofEntries((Map.Entry<Object, Object>) null);
            case 148 -> Map.ofEntries((Map.Entry<Object, Object>[]) null);
            case 149 -> Map.entry(null, 1);
            case 150 -> Map.entry(1, null);
            case 151 -> Map.entry(1, 1).setValue(2);
            case 152 -> Map.copyOf(null);
            case 153 -> { m.put(null, 1); Map.copyOf(m); }
            case 154 -> Map.Entry.copyOf(null);
            case 155 -> Set.of((Object) null);
            case 156 -> Set.of(1, null);
            case 157 -> Set.of(1, 1);
            case 158 -> Set.of(1, 2, 1);
            case 159 -> Set.of(1, 2, null);
            case 160 -> Set.of((Object[]) null);
            case 161 -> Set.of(1, 2).add(3);
            case 162 -> Set.of(1, 2, 3).removeIf(null);
            case 163 -> Set.of(1, 2).contains(null);
            case 164 -> Set.of(1, 2, 3).contains(null);
            case 165 -> Set.copyOf(null);
            case 166 -> { List<Object> l = new ArrayList<>(); l.add(null); Set.copyOf(l); }
            case 167 -> Set.of(1, 2, 3).toArray(new String[0]);
            case 168 -> Set.of(1).toArray(new String[0]);
            case 169 -> single.put(1, 1);
            case 170 -> single.remove(1);
            case 171 -> single.clear();
            case 172 -> single.forEach(MapFailures::fail);
            case 173 -> single.entrySet().iterator().next().setValue(3);
            case 174 -> Collections.singleton(1).add(2);
            case 175 -> Collections.singleton(1).removeIf(k -> true);
            case 176 -> Collections.singleton(1).forEach(MapFailures::fail);
            case 177 -> empty.put(1, 1);
            case 178 -> empty.putIfAbsent(1, 1);
            case 179 -> empty.forEach(null);
            case 180 -> Collections.emptySet().add(1);
            case 181 -> Collections.emptySet().iterator().next();
            case 182 -> new AbstractMap.SimpleImmutableEntry<>(1, 1).setValue(2);
            case 183 -> new AbstractMap.SimpleEntry<Object, Object>(null);
            case 184 -> new AbstractMap.SimpleEntry<>(x, 1).toString();
            case 185 -> { broken = true; new AbstractMap.SimpleEntry<>(x, 1).hashCode(); }
            case 186 -> { broken = true; new AbstractMap.SimpleEntry<>(x, 1).equals(Map.entry(y, 1)); }
            case 187 -> { broken = true; Map.entry(x, 1).hashCode(); }
            case 188 -> { broken = true; Map.entry(x, 1).equals(Map.entry(y, 1)); }
            case 189 -> Map.entry(x, 1).toString();
            case 190 -> Map.Entry.comparingByKey(null);
            case 191 -> Map.Entry.<Integer, Integer>comparingByKey().compare(new AbstractMap.SimpleEntry<>(null, 1), Map.entry(1, 1));
            case 192 -> Map.Entry.<Integer, Integer>comparingByValue().compare(new AbstractMap.SimpleEntry<>(1, null), Map.entry(1, 1));
            case 193 -> Map.Entry.<Integer, Integer>comparingByKey((a, b) -> a / zero).compare(Map.entry(1, 1), Map.entry(1, 1));
            case 194 -> Map.Entry.<Integer, Integer>comparingByValue((a, b) -> a / zero).compare(Map.entry(1, 1), Map.entry(1, 1));
            case 195 -> new HashSet<>(List.of(1)).removeAll(null);
            case 196 -> new HashSet<>(List.of(1)).retainAll(null);
            case 197 -> new HashSet<>().addAll(null);
            case 198 -> { int i = (Integer) m.get("missing"); }
            case 199 -> { Map<String, Integer> c = new HashMap<>(); int i = c.get("missing") + 1; }
            case 200 -> { Map<String, List<Integer>> c = new HashMap<>(); c.get("a").add(1); }
            case 201 -> { Map<String, Integer> c = new HashMap<>(); c.put("a", null); c.merge("b", c.get("a"), Integer::sum); }
            case 202 -> bad(1).entrySet().iterator().next().toString();
            case 203 -> un.toString().concat("" + bad(1).entrySet());
        }
    }

    public static void main(String[] args) {
        broken = false;
        go(Integer.parseInt(args[0]));
    }
}
