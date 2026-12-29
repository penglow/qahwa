import java.util.*;
import java.util.function.*;

/**
 * Random operations on sorted maps and sets with several kinds of keys and comparators, and on their views, iterators
 * and entries. Every comparison and every question to a key is noted, with both arguments in order. Results, exceptions
 * and the order after every operation count. Prints a sum for each method after every block. Arguments: the seed, the
 * count of operations, and the number of a method to watch; 100 shows all.
 */
@SuppressWarnings("unchecked")
class Sorted {
    static long state;
    static final int MAP_START = 0;
    static final int MAP_COUNT = 78;
    static final int SET_START = MAP_START + MAP_COUNT;
    static final int SET_COUNT = 52;
    static final int OTHER_START = SET_START + SET_COUNT;
    static final int OTHER_COUNT = 15;
    static final int TOTAL = OTHER_START + OTHER_COUNT;
    static long[] sums = new long[TOTAL + 8];
    static int watch = -1, method, next, uniqueCount, busyAt;
    static boolean quiet;

    static long random() {
        long z = state += 0x9E3779B97F4A7C15L;
        z = (z ^ z >>> 30) * 0xBF58476D1CE4E5B9L;
        z = (z ^ z >>> 27) * 0x94D049BB133111EBL;
        return z ^ z >>> 31;
    }

    static int random(int n) {
        return (int) ((random() >>> 33) % n);
    }

    static void add(Object x) {
        if (quiet) return;
        String s = x instanceof Object[] ? x.getClass().getName() + Arrays.toString((Object[]) x) : String.valueOf(x);
        if (method == watch || watch == 100) System.out.println(" -> " + s);
        sums[method] = sums[method] * 31 + s.hashCode();
    }

    static void add(int x) {
        if (quiet) return;
        if (method == watch || watch == 100) System.out.println(" -> " + x);
        sums[method] = sums[method] * 31 + x;
    }

    static void add(long x) {
        if (quiet) return;
        if (method == watch || watch == 100) System.out.println(" -> " + x);
        sums[method] = sums[method] * 31 + x;
    }

    static void add(boolean x) {
        add(x ? 1 : 0);
    }

    static String fail(RuntimeException e) {
        // The messages for null and a wrong class name variables, classes and class loaders of the JDK.
        if (e instanceof NullPointerException || e instanceof ClassCastException || e instanceof ArrayStoreException)
            return e.getClass().getName();
        return e.toString();
    }

    /** Keys note every comparison, equality test and hash question. */
    static class Item implements Comparable<Item> {
        final int key, id = next++;

        Item(int key) {
            this.key = key;
        }

        public int compareTo(Item o) {
            add("n(" + this + "," + o + ")");
            return Integer.compare(key, o.key);
        }

        public boolean equals(Object o) {
            int other = o instanceof Item ? ((Item) o).id : -1;
            add("e(" + id + "," + other + ")");
            return o instanceof Item && ((Item) o).key == key;
        }

        public int hashCode() {
            add("h(" + id + ")");
            return key / 3 * 17 + 1000003;
        }

        public String toString() {
            return key + "#" + id;
        }
    }

    /** A key of the wrong class. */
    static class Wrong {
        public int hashCode() {
            return 777;
        }

        public boolean equals(Object o) {
            return o instanceof Wrong;
        }

        public String toString() {
            return "wrong";
        }
    }

    static String text(Object x) {
        if (x == null) return "null";
        if (x instanceof Item || x instanceof String || x instanceof Wrong) return String.valueOf(x);
        return "?";
    }

    /** Reversed, collapsing and null-accepting comparators that note every comparison. */
    static class Cmp implements Comparator<Object> {
        final int mode;

        Cmp(int mode) {
            this.mode = mode;
        }

        public int compare(Object a, Object b) {
            add("c" + mode + "(" + text(a) + "," + text(b) + ")");
            if (mode == 0) return Integer.compare(((Item) b).key, ((Item) a).key);
            if (mode == 1) return Integer.compare(((Item) a).key / 4, ((Item) b).key / 4);
            if (a == null && b == null) return 0;
            if (a == null) return -1;
            if (b == null) return 1;
            return Integer.compare(((Item) a).key, ((Item) b).key);
        }

        public String toString() {
            return "c" + mode;
        }
    }

    static class CaseCmp implements Comparator<Object> {
        public int compare(Object a, Object b) {
            add("ci(" + text(a) + "," + text(b) + ")");
            return String.CASE_INSENSITIVE_ORDER.compare((String) a, (String) b);
        }

        public String toString() {
            return "ci";
        }
    }

    static Comparator<Object> comparatorFor(int kind) {
        return switch (kind) {
            case 0 -> null;
            case 1 -> new Cmp(0);
            case 2 -> new CaseCmp();
            case 3 -> new Cmp(1);
            default -> new Cmp(2);
        };
    }

    static String describe(Comparator<Object> c) {
        if (c == null) return "null";
        if (c instanceof Cmp) return "c" + ((Cmp) c).mode;
        if (c instanceof CaseCmp) return "ci";
        return "other comparator";
    }

    static TreeMap<Object, Object>[] maps = new TreeMap[8];
    static TreeSet<Object>[] sets = new TreeSet[8];
    static int[] mkinds = new int[8], skinds = new int[8];

    static Object baseKey(int kind) {
        if (kind == 2) {
            int n = random(24);
            return random(2) == 0 ? "K" + n : "k" + n;
        }
        return new Item(random(26) - 3);
    }

    static Object seedKey(int kind) {
        return baseKey(kind);
    }

    static Object extremeKey(int kind) {
        if (kind == 2) return random(2) == 0 ? "a" : "zzz";
        return new Item(random(2) == 0 ? -1000 - random(50) : 1000 + random(50));
    }

    static Object uniqueKey(int kind) {
        if (kind == 2) return "zz" + uniqueCount++;
        return new Item(100000 + uniqueCount++);
    }

    static Object key(int kind) {
        int r = random(16);
        if (r == 0) return null;
        if (r == 1) return new Wrong();
        if (r == 2) return extremeKey(kind);
        return baseKey(kind);
    }

    static Object bound(int kind) {
        int r = random(24);
        if (r == 0) return null;
        if (r == 1) return new Wrong();
        if (r < 5) return extremeKey(kind);
        return baseKey(kind);
    }

    static Object value() {
        int n = random(12);
        if (n == 0) return null;
        if (n < 3) return new Item(random(10));
        if (n < 5) return random(50);
        return "v" + random(40);
    }

    static List<Object> keyList(int kind) {
        List<Object> l = new ArrayList<>();
        for (int i = random(random(4) == 0 ? 20 : 5); i > 0; i--) l.add(key(kind));
        return l;
    }

    static List<Object> seedKeyList(int kind) {
        List<Object> l = new ArrayList<>();
        for (int i = random(random(4) == 0 ? 20 : 5); i > 0; i--) l.add(seedKey(kind));
        return l;
    }

    static Map<Object, Object> someMap(int kind) {
        switch (random(7)) {
            case 0 -> {
                return new TreeMap<>(maps[random(8)]);
            }
            case 1 -> {
                return maps[random(8)].descendingMap();
            }
            case 2 -> {
                Map<Object, Object> m = new HashMap<>();
                for (int i = random(12); i > 0; i--) m.put(seedKey(kind), value());
                return m;
            }
            case 3 -> {
                Map<Object, Object> m = new LinkedHashMap<>();
                for (int i = random(12); i > 0; i--) m.put(seedKey(kind), value());
                return m;
            }
            case 4 -> {
                return Collections.singletonMap(seedKey(kind), value());
            }
            case 5 -> {
                Map<Object, Object> m = new HashMap<>();
                for (int i = random(12); i > 0; i--) m.put(key(kind), value());
                return m;
            }
            default -> {
                Map<Object, Object> m = new TreeMap<>(comparatorFor(kind));
                for (int i = random(10); i > 0; i--) m.put(seedKey(kind), value());
                return m;
            }
        }
    }

    static Collection<Object> someSet(int kind) {
        switch (random(7)) {
            case 0 -> {
                return new TreeSet<>(sets[random(8)]);
            }
            case 1 -> {
                return sets[random(8)].descendingSet();
            }
            case 2 -> {
                return new ArrayList<>(seedKeyList(kind));
            }
            case 3 -> {
                return new LinkedHashSet<>(seedKeyList(kind));
            }
            case 4 -> {
                List<Object> l = new ArrayList<>(seedKeyList(kind));
                l.add(null);
                return l;
            }
            case 5 -> {
                return Collections.emptyList();
            }
            default -> {
                TreeSet<Object> s = new TreeSet<>(comparatorFor(kind));
                for (int i = random(10); i > 0; i--) s.add(seedKey(kind));
                return s;
            }
        }
    }

    static Map.Entry<Object, Object> entryOf(Object target, int kind) {
        Map<Object, Object> m = (Map<Object, Object>) target;
        if (!m.isEmpty() && random(2) == 0) {
            Iterator<Map.Entry<Object, Object>> it = m.entrySet().iterator();
            if (it.hasNext()) return it.next();
        }
        Object k = key(kind), v = value();
        if (k != null && v != null && random(3) == 0) return Map.entry(k, v);
        return random(2) == 0 ? new AbstractMap.SimpleEntry<>(k, v) : new AbstractMap.SimpleImmutableEntry<>(k, v);
    }

    static void order(Map<Object, Object> m) {
        add(m.size());
        if (m.size() < 40 || random(8) == 0) for (Map.Entry<Object, Object> e : m.entrySet()) add(e.toString());
    }

    static void order(Collection<?> c) {
        add(c.size());
        if (c.size() < 40 || random(8) == 0) for (Object x : c) add(String.valueOf(x));
    }

    static <T> void walk(Iterator<T> it) {
        int drop = random(3) == 0 ? 0 : 1 + random(6);
        for (int i = random(3) == 0 ? random(20) : 1000; i > 0 && it.hasNext(); i--) {
            T x = it.next();
            add(String.valueOf(x));
            if (drop > 0 && random(drop) == 0) it.remove();
            if (random(400) == 0) it.remove();
            if (x instanceof Map.Entry && random(9) == 0) add(((Map.Entry<Object, Object>) x).setValue(value()));
        }
        if (random(9) == 0) it.forEachRemaining(x -> add(String.valueOf(x)));
        if (random(50) == 0) it.next();
    }

    static Object result(Object a, Object b) {
        add(a + "," + b);
        switch (random(40)) {
            case 0 -> throw new IllegalStateException("on " + a);
            case 1 -> {
                if (maps[busyAt] != null) maps[busyAt].put(uniqueKey(mkinds[busyAt]), 1);
            }
            case 2 -> {
                if (maps[busyAt] != null) maps[busyAt].remove(key(mkinds[busyAt]));
            }
            default -> { }
        }
        return random(4) == 0 ? null : value();
    }

    static void resetMap(int at) {
        mkinds[at] = random(5);
        maps[at] = new TreeMap<>(comparatorFor(mkinds[at]));
        for (int i = random(10); i > 0; i--) maps[at].put(seedKey(mkinds[at]), value());
    }

    static void resetSet(int at) {
        skinds[at] = random(5);
        sets[at] = new TreeSet<>(comparatorFor(skinds[at]));
        for (int i = random(10); i > 0; i--) sets[at].add(seedKey(skinds[at]));
    }

    static Object oneMapView(Object x, int kind) {
        NavigableMap<Object, Object> nm = (NavigableMap<Object, Object>) x;
        Object a = bound(kind), b = bound(kind);
        if (random(12) == 0) {
            Object tmp = a;
            a = b;
            b = tmp;
        }
        switch (random(10)) {
            case 0 -> {
                return nm.headMap(a, random(2) == 0);
            }
            case 1 -> {
                return nm.tailMap(a, random(2) == 0);
            }
            case 2, 3 -> {
                return nm.subMap(a, random(2) == 0, b, random(2) == 0);
            }
            case 4 -> {
                return nm.descendingMap();
            }
            case 5 -> {
                return nm.reversed();
            }
            case 6 -> {
                return ((SortedMap<Object, Object>) nm).headMap(a);
            }
            case 7 -> {
                return ((SortedMap<Object, Object>) nm).tailMap(a);
            }
            default -> {
                return ((SortedMap<Object, Object>) nm).subMap(a, b);
            }
        }
    }

    static Object mapTarget(int at) {
        Object x = maps[at];
        if (random(2) == 0) return x;
        int depth = 1 + random(3);
        for (int i = 0; i < depth; i++) x = oneMapView(x, mkinds[at]);
        return x;
    }

    static Object mapView(int at, int depth) {
        Object x = maps[at];
        for (int i = 0; i < depth; i++) x = oneMapView(x, mkinds[at]);
        return x;
    }

    static Object oneSetView(Object x, int kind) {
        NavigableSet<Object> ns = (NavigableSet<Object>) x;
        Object a = bound(kind), b = bound(kind);
        if (random(12) == 0) {
            Object tmp = a;
            a = b;
            b = tmp;
        }
        switch (random(9)) {
            case 0 -> {
                return ns.headSet(a, random(2) == 0);
            }
            case 1 -> {
                return ns.tailSet(a, random(2) == 0);
            }
            case 2, 3 -> {
                return ns.subSet(a, random(2) == 0, b, random(2) == 0);
            }
            case 4 -> {
                return ns.descendingSet();
            }
            case 5 -> {
                return ns.reversed();
            }
            case 6 -> {
                return ((SortedSet<Object>) ns).headSet(a);
            }
            case 7 -> {
                return ((SortedSet<Object>) ns).tailSet(a);
            }
            default -> {
                return ((SortedSet<Object>) ns).subSet(a, b);
            }
        }
    }

    static Object setTarget(int at) {
        Object x = sets[at];
        if (random(2) == 0) return x;
        int depth = 1 + random(3);
        for (int i = 0; i < depth; i++) x = oneSetView(x, skinds[at]);
        return x;
    }

    static Object setView(int at, int depth) {
        Object x = sets[at];
        for (int i = 0; i < depth; i++) x = oneSetView(x, skinds[at]);
        return x;
    }

    // ----- TreeMap and the map interfaces ---------------------------------------------------------------

    static void mapOp(int at) {
        int k = method - MAP_START;
        int kind = mkinds[at];
        TreeMap<Object, Object> root = maps[at];
        Object target = mapTarget(at);
        Map<Object, Object> t = (Map<Object, Object>) target;
        NavigableMap<Object, Object> nm = (NavigableMap<Object, Object>) target;
        SortedMap<Object, Object> sm = (SortedMap<Object, Object>) target;
        SequencedMap<Object, Object> sq = (SequencedMap<Object, Object>) target;
        Object key = key(kind), value = value();
        BiFunction<Object, Object, Object> f = random(60) == 0 ? null : Sorted::result;
        switch (k) {
            case 0 -> {
                maps[at] = new TreeMap<>();
                mkinds[at] = 0;
            }
            case 1 -> {
                int nk = random(5);
                maps[at] = new TreeMap<>(comparatorFor(nk));
                mkinds[at] = nk;
            }
            case 2 -> {
                int srcAt = random(8);
                Map<Object, Object> src = random(3) == 0 ? someMap(kind) : maps[srcAt];
                maps[at] = new TreeMap<>(src);
                mkinds[at] = random(3) == 0 ? kind : mkinds[srcAt];
            }
            case 3 -> {
                int srcAt = random(8);
                SortedMap<Object, Object> src = random(2) == 0 ? maps[srcAt] : maps[srcAt].descendingMap();
                maps[at] = new TreeMap<>(src);
                mkinds[at] = mkinds[srcAt];
            }
            case 4 -> maps[at] = (TreeMap<Object, Object>) root.clone();
            case 5 -> add(t.put(key, value));
            case 6 -> add(t.putIfAbsent(key, value));
            case 7 -> add(t.get(key));
            case 8 -> add(t.getOrDefault(key, value()));
            case 9 -> add(t.remove(key));
            case 10 -> add(t.remove(key, random(2) == 0 ? value() : t.get(key)));
            case 11 -> add(t.containsKey(key));
            case 12 -> add(t.containsValue(value()));
            case 13 -> add(t.replace(key, value));
            case 14 -> add(t.replace(key, random(2) == 0 ? value() : t.get(key), value));
            case 15 -> t.putAll(someMap(kind));
            case 16 -> t.clear();
            case 17 -> {
                Object kk = random(2) == 0 ? uniqueKey(kind) : key;
                add(t.computeIfAbsent(kk, f == null ? null : x -> result(x, null)));
            }
            case 18 -> add(t.computeIfPresent(existingKey(nm, kind), f));
            case 19 -> add(t.compute(existingKey(nm, kind), f));
            case 20 -> add(t.merge(existingKey(nm, kind), value, f));
            case 21 -> t.replaceAll(f);
            case 22 -> t.forEach(f == null ? null : (x, y) -> result(x, y));
            case 23 -> {
                Object other = random(3) == 0 ? new HashMap<>(root) : maps[random(8)];
                add(t.equals(other));
                add(t.equals(new TreeMap<>(root)));
            }
            case 24 -> {
                add(t.hashCode());
                add(root.hashCode());
            }
            case 25 -> add(t.toString());
            case 26 -> add(t.size() + " " + t.isEmpty());
            case 27 -> {
                if (random(10) == 0) add(new TreeMap<>(comparatorFor(kind)).firstKey());
                else add(nm.firstKey());
            }
            case 28 -> {
                if (random(10) == 0) add(new TreeMap<>(comparatorFor(kind)).lastKey());
                else add(nm.lastKey());
            }
            case 29 -> add(nm.firstEntry());
            case 30 -> add(nm.lastEntry());
            case 31 -> add(nm.pollFirstEntry());
            case 32 -> add(nm.pollLastEntry());
            case 33 -> add(nm.ceilingKey(key));
            case 34 -> add(nm.floorKey(key));
            case 35 -> add(nm.higherKey(key));
            case 36 -> add(nm.lowerKey(key));
            case 37 -> add(nm.ceilingEntry(key));
            case 38 -> add(nm.floorEntry(key));
            case 39 -> add(nm.higherEntry(key));
            case 40 -> add(nm.lowerEntry(key));
            case 41 -> {
                NavigableSet<Object> s = nm.descendingKeySet();
                add(s.toString());
                viewSetOps(s, kind);
            }
            case 42 -> {
                NavigableMap<Object, Object> m = nm.descendingMap();
                add(m.toString());
                add(m.comparator() == null ? "null" : "cmp");
                add(m.size() + " " + m.isEmpty());
                if (!m.isEmpty()) {
                    add(m.firstKey() + " " + m.lastKey());
                    add(m.firstEntry() + " " + m.lastEntry());
                }
            }
            case 43 -> {
                NavigableSet<Object> s = nm.navigableKeySet();
                add(s.toString());
                viewSetOps(s, kind);
            }
            case 44 -> {
                Set<Object> s = t.keySet();
                add(s.toString());
                add(s.size() + " " + s.isEmpty());
                add(s.contains(key));
                add(s.toArray());
                add(s.hashCode());
                add(s.equals(new LinkedHashSet<>(s)));
            }
            case 45 -> {
                Collection<Object> c = t.values();
                add(c.toString());
                add(c.size() + " " + c.isEmpty());
                add(c.contains(value()));
                add(c.toArray());
                add(c.containsAll(new ArrayList<>(c)));
            }
            case 46 -> {
                Set<Map.Entry<Object, Object>> es = t.entrySet();
                add(es.toString());
                add(es.size() + " " + es.isEmpty());
                Map.Entry<Object, Object> e = entryOf(target, kind);
                add(es.contains(e));
                add(es.containsAll(new ArrayList<>(es)));
                add(es.toArray());
                add(e.hashCode() + " " + e.equals(entryOf(target, kind)));
                add(Map.Entry.copyOf(new AbstractMap.SimpleEntry<>(seedKey(kind), value())));
            }
            case 47 -> {
                SequencedSet<Object> s = sq.sequencedKeySet();
                add(s.toString());
                add(s.reversed());
                add(s.size() + " " + s.isEmpty());
                add(s.contains(key));
                add(s.containsAll(keyList(kind)));
                add(s.toArray());
                add(s.hashCode());
                if (!s.isEmpty()) {
                    add(s.getFirst());
                    add(s.getLast());
                    add(s.removeFirst());
                    if (!s.isEmpty()) add(s.removeLast());
                }
                add(s.reversed().toString());
                if (!s.reversed().isEmpty()) add(s.reversed().getFirst());
                refuse(() -> s.add(key));
                refuse(() -> s.addFirst(key));
                refuse(() -> s.addLast(key));
            }
            case 48 -> {
                SequencedCollection<Object> c = sq.sequencedValues();
                add(c.toString());
                add(c.reversed());
                add(c.size() + " " + c.isEmpty());
                add(c.contains(value()));
                add(c.toArray());
                if (!c.isEmpty()) {
                    add(c.getFirst());
                    add(c.getLast());
                }
            }
            case 49 -> {
                SequencedSet<Map.Entry<Object, Object>> s = sq.sequencedEntrySet();
                add(s.toString());
                add(s.reversed());
                add(s.size() + " " + s.isEmpty());
                if (!s.isEmpty()) {
                    add(s.getFirst());
                    add(s.getLast());
                }
            }
            case 50 -> {
                NavigableMap<Object, Object> r = nm.reversed();
                add(r);
                add(r.reversed());
                add(r.comparator() == null ? "null" : "cmp");
                add(r.size() + " " + r.isEmpty());
            }
            case 51 -> {
                sq.putFirst(key, value);
                add(t.size());
            }
            case 52 -> {
                sq.putLast(key, value);
                add(t.size());
            }
            case 53 -> {
                SortedMap<Object, Object> h = sm.headMap(key);
                add(h.size() + " " + h);
                add(h.comparator() == null ? "null" : "cmp");
            }
            case 54 -> {
                NavigableMap<Object, Object> h = nm.headMap(key, random(2) == 0);
                add(h.size() + " " + h);
            }
            case 55 -> {
                SortedMap<Object, Object> h = sm.tailMap(key);
                add(h.size() + " " + h);
            }
            case 56 -> {
                NavigableMap<Object, Object> h = nm.tailMap(key, random(2) == 0);
                add(h.size() + " " + h);
            }
            case 57 -> {
                Object b = bound(kind);
                SortedMap<Object, Object> h = sm.subMap(key, b);
                add(h.size() + " " + h);
            }
            case 58 -> {
                Object b = bound(kind);
                NavigableMap<Object, Object> h = nm.subMap(key, random(2) == 0, b, random(2) == 0);
                add(h.size() + " " + h);
            }
            case 59 -> add(describe(nm.comparator()));
            case 60 -> walk(t.keySet().iterator());
            case 61 -> walk(t.values().iterator());
            case 62 -> walk(t.entrySet().iterator());
            case 63 -> {
                if (t.isEmpty()) root.put(seedKey(kind), value());
                Iterator<Object> it = t.keySet().iterator();
                it.next();
                root.put(uniqueKey(kind), value());
                it.next();
            }
            case 64 -> {
                if (t.isEmpty()) root.put(seedKey(kind), value());
                Iterator<Object> it = t.values().iterator();
                it.next();
                root.put(uniqueKey(kind), value());
                it.next();
            }
            case 65 -> {
                if (t.isEmpty()) root.put(seedKey(kind), value());
                Iterator<Map.Entry<Object, Object>> it = t.entrySet().iterator();
                it.next();
                root.put(uniqueKey(kind), value());
                it.next();
            }
            case 66 -> {
                Map.Entry<Object, Object> e;
                switch (random(6)) {
                    case 0 -> e = nm.firstEntry();
                    case 1 -> e = nm.lastEntry();
                    case 2 -> e = nm.ceilingEntry(key);
                    case 3 -> e = nm.floorEntry(key);
                    case 4 -> e = nm.higherEntry(key);
                    default -> e = nm.lowerEntry(key);
                }
                if (e == null) {
                    add("no entry");
                } else {
                    add(e.getKey() + " " + e.getValue());
                    add(e.hashCode() + " " + e.equals(new AbstractMap.SimpleEntry<>(e.getKey(), e.getValue())));
                    add(e.setValue(value));
                    add(e.getValue());
                }
            }
            case 67 -> {
                Set<Object> ks = t.keySet();
                add(ks.remove(key));
                add(ks.removeAll(keyList(kind)));
                add(ks.retainAll(keyList(kind)));
                add(ks.removeIf(x -> {
                    add(x);
                    return random(5) == 0;
                }));
                ks.forEach(x -> add(x));
            }
            case 68 -> {
                Collection<Object> vs = t.values();
                add(vs.remove(value()));
                add(vs.removeAll(keyList(kind)));
                add(vs.retainAll(keyList(kind)));
                add(vs.removeIf(x -> {
                    add(x);
                    return random(5) == 0;
                }));
                vs.forEach(x -> add(x));
            }
            case 69 -> {
                Set<Map.Entry<Object, Object>> es = t.entrySet();
                Map.Entry<Object, Object> e = entryOf(target, kind);
                add(es.remove(e));
                add(es.removeAll(new ArrayList<>(es)));
                add(es.retainAll(new ArrayList<>(es)));
                add(es.removeIf(x -> {
                    add(x);
                    return random(5) == 0;
                }));
                es.forEach(x -> add(x));
            }
            case 70 -> add(t.keySet().add(key));
            case 71 -> add(t.keySet().addAll(keyList(kind)));
            case 72 -> add(t.entrySet().add(new AbstractMap.SimpleEntry<>(key, value)));
            case 73 -> add(t.entrySet().addAll(new ArrayList<>(t.entrySet())));
            case 74 -> add(t.values().add(key));
            case 75 -> add(t.values().addAll(keyList(kind)));
            case 76 -> {
                t.keySet().clear();
                add(root.size());
                t.values().clear();
                add(root.size());
                t.entrySet().clear();
                add(root.size());
            }
            case 77 -> {
                Object v = mapView(at, 3);
                Map<Object, Object> vm = (Map<Object, Object>) v;
                add(vm.size() + " " + vm);
                add(vm.containsKey(key));
                add(vm.get(key));
                if (random(3) == 0) vm.put(key, value);
                if (random(4) == 0) vm.remove(key);
            }
        }
    }

    static Object existingKey(NavigableMap<Object, Object> m, int kind) {
        if (!m.isEmpty() && random(3) != 0) {
            Iterator<Object> it = m.keySet().iterator();
            if (it.hasNext()) return it.next();
        }
        return key(kind);
    }

    static void viewSetOps(NavigableSet<Object> s, int kind) {
        add(s.size() + " " + s.isEmpty());
        add(s.toString());
        add(s.contains(key(kind)));
        add(s.containsAll(keyList(kind)));
        add(s.toArray());
        add(s.toArray(new Object[random(8)]));
        add(s.toArray(Object[]::new));
        add(describe(s.comparator()));
        if (!s.isEmpty()) {
            add(s.first());
            add(s.last());
            add(s.getFirst());
            add(s.getLast());
            add(s.lower(key(kind)));
            add(s.floor(key(kind)));
            add(s.ceiling(key(kind)));
            add(s.higher(key(kind)));
            add(s.reversed());
            add(s.descendingSet());
            add(s.headSet(bound(kind), random(2) == 0));
            add(s.tailSet(bound(kind), random(2) == 0));
            add(s.subSet(bound(kind), random(2) == 0, bound(kind), random(2) == 0));
            Iterator<Object> it = s.descendingIterator();
            if (it.hasNext()) add(it.next());
        }
    }

    // ----- TreeSet and the set interfaces --------------------------------------------------------------

    static void setOp(int at) {
        int k = method - SET_START;
        int kind = skinds[at];
        TreeSet<Object> root = sets[at];
        Object target = setTarget(at);
        Set<Object> t = (Set<Object>) target;
        NavigableSet<Object> ns = (NavigableSet<Object>) target;
        SortedSet<Object> ss = (SortedSet<Object>) target;
        SequencedSet<Object> sq = (SequencedSet<Object>) target;
        Object key = key(kind);
        switch (k) {
            case 0 -> {
                sets[at] = new TreeSet<>();
                skinds[at] = 0;
            }
            case 1 -> {
                sets[at] = new TreeSet<>(someSet(kind));
                skinds[at] = kind;
            }
            case 2 -> {
                int nk = random(5);
                sets[at] = new TreeSet<>(comparatorFor(nk));
                skinds[at] = nk;
            }
            case 3 -> {
                int srcAt = random(8);
                sets[at] = new TreeSet<>(sets[srcAt]);
                skinds[at] = skinds[srcAt];
            }
            case 4 -> sets[at] = (TreeSet<Object>) root.clone();
            case 5 -> add(t.add(key));
            case 6 -> add(t.remove(key));
            case 7 -> add(t.contains(key));
            case 8 -> add(t.addAll(someSet(kind)));
            case 9 -> add(t.retainAll(someSet(kind)));
            case 10 -> add(t.removeAll(someSet(kind)));
            case 11 -> add(t.containsAll(someSet(kind)));
            case 12 -> add(t.removeIf(x -> {
                add(x);
                return random(5) == 0;
            }));
            case 13 -> t.forEach(x -> add(x));
            case 14 -> t.clear();
            case 15 -> add(t.size() + " " + t.isEmpty());
            case 16 -> walk(t.iterator());
            case 17 -> walk(ns.descendingIterator());
            case 18 -> {
                if (t.isEmpty()) root.add(seedKey(kind));
                Iterator<Object> it = t.iterator();
                it.next();
                root.add(uniqueKey(kind));
                it.next();
            }
            case 19 -> {
                if (t.isEmpty()) root.add(seedKey(kind));
                Iterator<Object> it = ns.descendingIterator();
                it.next();
                root.add(uniqueKey(kind));
                it.next();
            }
            case 20 -> {
                add(t.toArray());
                add(t.toArray(new Object[random(10)]));
                add(t.toArray(Object[]::new));
                add(t.toString());
            }
            case 21 -> {
                add(t.hashCode());
                add(t.equals(random(3) == 0 ? new TreeSet<>(root) : sets[random(8)]));
                add(t.equals(new LinkedHashSet<>(t)));
            }
            case 22 -> {
                if (random(10) == 0) add(new TreeSet<>(comparatorFor(kind)).first());
                else add(ns.first());
            }
            case 23 -> {
                if (random(10) == 0) add(new TreeSet<>(comparatorFor(kind)).last());
                else add(ns.last());
            }
            case 24 -> add(ns.lower(key));
            case 25 -> add(ns.floor(key));
            case 26 -> add(ns.ceiling(key));
            case 27 -> add(ns.higher(key));
            case 28 -> add(ns.pollFirst());
            case 29 -> add(ns.pollLast());
            case 30 -> {
                SortedSet<Object> h = ss.headSet(key);
                add(h.size() + " " + h);
            }
            case 31 -> {
                NavigableSet<Object> h = ns.headSet(key, random(2) == 0);
                add(h.size() + " " + h);
            }
            case 32 -> {
                SortedSet<Object> h = ss.tailSet(key);
                add(h.size() + " " + h);
            }
            case 33 -> {
                NavigableSet<Object> h = ns.tailSet(key, random(2) == 0);
                add(h.size() + " " + h);
            }
            case 34 -> {
                Object b = bound(kind);
                SortedSet<Object> h = ss.subSet(key, b);
                add(h.size() + " " + h);
            }
            case 35 -> {
                Object b = bound(kind);
                NavigableSet<Object> h = ns.subSet(key, random(2) == 0, b, random(2) == 0);
                add(h.size() + " " + h);
            }
            case 36 -> {
                NavigableSet<Object> d = ns.descendingSet();
                add(d);
                viewSetOps(d, kind);
            }
            case 37 -> {
                NavigableSet<Object> r = ns.reversed();
                add(r);
                add(r.reversed());
                add(r.comparator() == null ? "null" : "cmp");
            }
            case 38 -> add(describe(ns.comparator()));
            case 39 -> {
                sq.addFirst(key);
                add(t.size());
            }
            case 40 -> {
                sq.addLast(key);
                add(t.size());
            }
            case 41 -> add(ns.getFirst());
            case 42 -> add(ns.getLast());
            case 43 -> add(ns.removeFirst());
            case 44 -> add(ns.removeLast());
            case 45 -> {
                Object v = setView(at, 1 + random(3));
                Set<Object> vs = (Set<Object>) v;
                vs.clear();
                add(vs.size());
            }
            case 46 -> {
                Object v = setView(at, 1 + random(3));
                Set<Object> vs = (Set<Object>) v;
                add(vs.remove(key));
                add(vs.removeAll(keyList(kind)));
                add(vs.retainAll(keyList(kind)));
                add(vs.removeIf(x -> {
                    add(x);
                    return random(5) == 0;
                }));
                vs.forEach(x -> add(x));
            }
            case 47 -> {
                Object v = setView(at, 3);
                NavigableSet<Object> vn = (NavigableSet<Object>) v;
                add(vn.size() + " " + vn);
                add(vn.contains(key));
                add(vn.reversed());
                if (!vn.isEmpty()) {
                    add(vn.first() + " " + vn.last());
                    add(vn.pollFirst());
                }
            }
            case 48 -> {
                Object other;
                if (kind == 2) {
                    other = new TreeSet<>(new CaseCmp());
                    for (Object x : root) ((Set<Object>) other).add(x);
                } else {
                    other = new TreeSet<>(new Cmp(0));
                    for (Object x : root) ((Set<Object>) other).add(x);
                }
                add(t.equals(other));
                add(t.hashCode() == ((Set<Object>) other).hashCode());
                add(((Set<Object>) other).toString());
            }
            case 49 -> {
                TreeSet<Object> c = new TreeSet<>(comparatorFor(kind));
                for (Object x : root) c.add(x);
                add(c.equals(root));
                add(c.hashCode() == root.hashCode());
            }
            case 50 -> {
                Object v = setView(at, 1 + random(3));
                Set<Object> vs = (Set<Object>) v;
                add(vs.add(key));
                add(vs.addAll(keyList(kind)));
            }
            case 51 -> {
                Object v = setView(at, 2);
                NavigableSet<Object> vn = (NavigableSet<Object>) v;
                add(vn.size() + " " + vn);
                add(vn.headSet(bound(kind), random(2) == 0));
                add(vn.tailSet(bound(kind), random(2) == 0));
                add(vn.subSet(bound(kind), random(2) == 0, bound(kind), random(2) == 0));
                add(vn.descendingSet());
            }
        }
    }

    // ----- Collections wrappers and empty sorted collections --------------------------------------------

    /** The JDK makes these views from headMap and the like and compares more often. */
    static String unwatched(Object x) {
        boolean before = quiet;
        quiet = true;
        String s = x.toString();
        quiet = before;
        return s;
    }

    static void refuse(Runnable r) {
        try {
            r.run();
            add("accepted");
        } catch (RuntimeException e) {
            add(fail(e));
        }
    }

    static void otherOp(int at) {
        int k = method - OTHER_START;
        int kind = mkinds[at];
        TreeMap<Object, Object> root = maps[at];
        TreeSet<Object> rootSet = sets[at];
        Object key = key(kind);
        switch (k) {
            case 0 -> {
                SortedMap<Object, Object> um = Collections.unmodifiableSortedMap(root);
                add(um.size() + " " + um.isEmpty());
                add(um.comparator() == null ? "null" : "cmp");
                add(um.get(key) + " " + um.getOrDefault(key, 9));
                add(um.containsKey(key) + " " + um.containsValue(value()));
                add(um.toString());
                add(um.hashCode() + " " + um.equals(root));
                add(um.keySet() + " " + um.values() + " " + um.entrySet());
                add(um.headMap(key).size() + " " + um.tailMap(key).size() + " " + um.subMap(key, bound(kind)).size());
                add(unwatched(um.reversed()));
                add(unwatched(um.firstEntry() + " ") + unwatched(new Object() { public String toString() { return "" + um.lastEntry(); } }));
                refuse(() -> add(um.firstKey()));
                refuse(() -> add(um.lastKey()));
                refuse(() -> um.keySet().remove(key));
                refuse(() -> um.entrySet().clear());
            }
            case 1 -> {
                SortedMap<Object, Object> um = Collections.unmodifiableSortedMap(root);
                refuse(() -> um.put(key, value()));
                refuse(() -> um.remove(key));
                refuse(() -> um.clear());
                refuse(() -> um.putAll(someMap(kind)));
                refuse(() -> um.putIfAbsent(key, value()));
                refuse(() -> um.replace(key, value()));
                refuse(() -> um.replace(key, value(), value()));
                refuse(() -> um.replaceAll(Sorted::result));
                refuse(() -> um.compute(key, Sorted::result));
                refuse(() -> um.computeIfAbsent(key, x -> result(x, null)));
                refuse(() -> um.computeIfPresent(key, Sorted::result));
                refuse(() -> um.merge(key, value(), Sorted::result));
                refuse(() -> um.forEach(Sorted::result));
                refuse(() -> um.putFirst(key, value()));
                refuse(() -> um.putLast(key, value()));
                refuse(() -> um.pollFirstEntry());
            }
            case 2 -> {
                SortedMap<Object, Object> um = Collections.unmodifiableSortedMap(root);
                SortedMap<Object, Object> h = um.headMap(bound(kind));
                refuse(() -> h.put(key, value()));
                refuse(() -> h.remove(key));
                refuse(() -> h.clear());
                refuse(() -> h.entrySet().iterator().next().setValue(value()));
                refuse(() -> um.headMap(key).clear());
                refuse(() -> um.tailMap(key).clear());
                refuse(() -> um.subMap(bound(kind), bound(kind)).clear());
                refuse(() -> um.keySet().clear());
                refuse(() -> um.values().clear());
                refuse(() -> um.entrySet().clear());
                refuse(() -> um.sequencedKeySet().removeFirst());
                refuse(() -> um.sequencedValues().removeFirst());
                refuse(() -> um.sequencedEntrySet().removeFirst());
            }
            case 3 -> {
                NavigableMap<Object, Object> un = Collections.unmodifiableNavigableMap(root);
                add(un.size() + " " + un.isEmpty());
                add(un.toString());
                add(un.get(key) + " " + un.getOrDefault(key, 9));
                add(un.containsKey(key) + " " + un.containsValue(value()));
                add(un.hashCode() + " " + un.equals(root));
                add(un.ceilingKey(key) + " " + un.floorKey(key) + " " + un.higherKey(key) + " " + un.lowerKey(key));
                add(un.ceilingEntry(key) + " " + un.floorEntry(key) + " " + un.higherEntry(key) + " " + un.lowerEntry(key));
                add(un.firstEntry() + " " + un.lastEntry() + " " + un.firstKey() + " " + un.lastKey());
                add(un.headMap(key, random(2) == 0) + " " + un.tailMap(key, random(2) == 0));
                add(un.subMap(bound(kind), random(2) == 0, bound(kind), random(2) == 0));
                add(un.descendingMap() + " " + un.descendingKeySet() + " " + un.navigableKeySet());
                add(un.reversed() + " " + un.sequencedKeySet() + " " + un.sequencedValues() + " " + un.sequencedEntrySet());
                add(describe(un.comparator()));
            }
            case 4 -> {
                NavigableMap<Object, Object> un = Collections.unmodifiableNavigableMap(root);
                refuse(() -> un.put(key, value()));
                refuse(() -> un.remove(key));
                refuse(() -> un.clear());
                refuse(() -> un.putAll(someMap(kind)));
                refuse(() -> un.putIfAbsent(key, value()));
                refuse(() -> un.replace(key, value()));
                refuse(() -> un.replace(key, value(), value()));
                refuse(() -> un.replaceAll(Sorted::result));
                refuse(() -> un.compute(key, Sorted::result));
                refuse(() -> un.computeIfAbsent(key, x -> result(x, null)));
                refuse(() -> un.computeIfPresent(key, Sorted::result));
                refuse(() -> un.merge(key, value(), Sorted::result));
                refuse(() -> un.forEach(Sorted::result));
                refuse(() -> un.putFirst(key, value()));
                refuse(() -> un.putLast(key, value()));
                refuse(() -> un.pollFirstEntry());
                refuse(() -> un.pollLastEntry());
                refuse(() -> un.descendingMap().put(key, value()));
                refuse(() -> un.headMap(key, true).clear());
                refuse(() -> un.keySet().remove(key));
                refuse(() -> un.values().remove(key));
                refuse(() -> un.entrySet().remove(entryOf(root, kind)));
            }
            case 5 -> {
                SortedSet<Object> us = Collections.unmodifiableSortedSet(rootSet);
                add(us.size() + " " + us.isEmpty());
                add(us.toString());
                add(us.contains(key) + " " + us.containsAll(keyList(skinds[at])));
                add(us.toArray());
                add(us.toArray(new Object[0]));
                add(us.hashCode() + " " + us.equals(rootSet));
                add(us.comparator() == null ? "null" : "cmp");
                add(us.headSet(key) + " " + us.tailSet(key) + " " + us.subSet(key, bound(skinds[at])));
                add(unwatched(us.reversed()));
                refuse(() -> add(us.first()));
                refuse(() -> add(us.last()));
                refuse(() -> us.add(key));
                refuse(() -> us.addAll(keyList(skinds[at])));
                refuse(() -> us.remove(key));
                refuse(() -> us.removeAll(keyList(skinds[at])));
                refuse(() -> us.retainAll(keyList(skinds[at])));
                refuse(() -> us.removeIf(x -> true));
                refuse(() -> us.clear());
                refuse(() -> us.iterator().next());
            }
            case 6 -> {
                SortedSet<Object> us = Collections.unmodifiableSortedSet(rootSet);
                refuse(() -> us.add(key));
                refuse(() -> us.remove(key));
                refuse(() -> us.addAll(keyList(skinds[at])));
                refuse(() -> us.removeAll(keyList(skinds[at])));
                refuse(() -> us.retainAll(keyList(skinds[at])));
                refuse(() -> us.removeIf(x -> true));
                refuse(() -> us.clear());
                refuse(() -> us.forEach(x -> { }));
                refuse(() -> us.headSet(bound(skinds[at])).add(key));
                refuse(() -> us.tailSet(bound(skinds[at])).clear());
                refuse(() -> us.subSet(bound(skinds[at]), bound(skinds[at])).clear());
                if (!us.isEmpty()) {
                    refuse(() -> us.iterator().next());
                    refuse(() -> us.iterator().remove());
                }
                refuse(() -> us.reversed().add(key));
            }
            case 7 -> {
                NavigableSet<Object> un = Collections.unmodifiableNavigableSet(rootSet);
                int kind2 = skinds[at];
                add(un.size() + " " + un.isEmpty());
                add(un.toString());
                add(un.contains(key) + " " + un.containsAll(keyList(kind2)));
                add(un.toArray());
                add(un.toArray(new Object[0]));
                add(un.hashCode() + " " + un.equals(rootSet));
                add(describe(un.comparator()));
                add(un.lower(key) + " " + un.floor(key) + " " + un.ceiling(key) + " " + un.higher(key));
                add(un.first() + " " + un.last() + " " + un.getFirst() + " " + un.getLast());
                add(un.headSet(key, random(2) == 0) + " " + un.tailSet(key, random(2) == 0));
                add(un.subSet(bound(kind2), random(2) == 0, bound(kind2), random(2) == 0));
                add(un.descendingSet() + " " + un.reversed());
                Iterator<Object> it = un.descendingIterator();
                if (it.hasNext()) add(it.next());
                refuse(() -> un.pollFirst());
                refuse(() -> un.pollLast());
            }
            case 8 -> {
                NavigableSet<Object> un = Collections.unmodifiableNavigableSet(rootSet);
                int kind2 = skinds[at];
                refuse(() -> un.add(key));
                refuse(() -> un.addAll(keyList(kind2)));
                refuse(() -> un.remove(key));
                refuse(() -> un.removeAll(keyList(kind2)));
                refuse(() -> un.retainAll(keyList(kind2)));
                refuse(() -> un.removeIf(x -> true));
                refuse(() -> un.clear());
                refuse(() -> un.addFirst(key));
                refuse(() -> un.addLast(key));
                refuse(() -> un.pollFirst());
                refuse(() -> un.pollLast());
                refuse(() -> un.removeFirst());
                refuse(() -> un.removeLast());
                refuse(() -> un.addAll(keyList(kind2)));
                refuse(() -> un.forEach(x -> { }));
                refuse(() -> un.headSet(bound(kind2), true).add(key));
                refuse(() -> un.descendingSet().clear());
                refuse(() -> un.reversed().clear());
                refuse(() -> un.iterator().remove());
                refuse(() -> un.descendingIterator().remove());
            }
            case 9 -> {
                NavigableMap<Object, Object> em = Collections.emptyNavigableMap();
                add(em.size() + " " + em.isEmpty());
                add(em.toString());
                add(em.comparator());
                add(em.get(key) + " " + em.getOrDefault(key, 5) + " " + em.containsKey(key) + " " + em.containsValue(value()));
                add(em.firstEntry() + " " + em.lastEntry());
                refuse(() -> add(em.pollFirstEntry()));
                refuse(() -> add(em.pollLastEntry()));
                add(em.keySet() + " " + em.values() + " " + em.entrySet());
                add(em.descendingMap() + " " + em.descendingKeySet() + " " + em.navigableKeySet());
                add(em.reversed() + " " + em.sequencedKeySet() + " " + em.sequencedValues() + " " + em.sequencedEntrySet());
                add(em.headMap(key, true) + " " + em.tailMap(key, false));
                add(em.subMap(bound(kind), true, bound(kind), false));
                add(em.hashCode() + " " + em.equals(new HashMap<>()));
                add(em.ceilingKey(key) + " " + em.floorKey(key) + " " + em.higherKey(key) + " " + em.lowerKey(key));
                add(em.ceilingEntry(key) + " " + em.floorEntry(key) + " " + em.higherEntry(key) + " " + em.lowerEntry(key));
            }
            case 10 -> {
                NavigableMap<Object, Object> em = Collections.emptyNavigableMap();
                int kind2 = kind;
                refuse(() -> add(em.headMap(key)));
                refuse(() -> add(em.tailMap(key)));
                refuse(() -> add(em.subMap(bound(kind2), bound(kind2))));
                refuse(() -> add(em.firstKey()));
                refuse(() -> add(em.lastKey()));
                refuse(() -> add(em.pollFirstEntry()));
                refuse(() -> add(em.pollLastEntry()));
                refuse(() -> em.put(key, value()));
                refuse(() -> em.putAll(someMap(kind2)));
                refuse(() -> em.remove(key));
                refuse(() -> em.clear());
                refuse(() -> em.compute(key, Sorted::result));
                refuse(() -> em.computeIfAbsent(key, x -> result(x, null)));
                refuse(() -> em.computeIfPresent(key, Sorted::result));
                refuse(() -> em.merge(key, value(), Sorted::result));
                refuse(() -> em.putIfAbsent(key, value()));
                refuse(() -> em.replace(key, value()));
                refuse(() -> em.replaceAll(Sorted::result));
                refuse(() -> em.putFirst(key, value()));
                refuse(() -> em.putLast(key, value()));
                refuse(() -> em.keySet().add(key));
                refuse(() -> em.keySet().remove(key));
                refuse(() -> em.values().add(value()));
                refuse(() -> em.entrySet().add(new AbstractMap.SimpleEntry<>(key, value())));
                refuse(() -> em.entrySet().clear());
                refuse(() -> em.descendingMap().put(key, value()));
                refuse(() -> em.reversed().clear());
            }
            case 11 -> {
                SortedSet<Object> es = Collections.emptySortedSet();
                add(es.size() + " " + es.isEmpty());
                add(es.toString());
                add(es.comparator());
                add(es.contains(key) + " " + es.containsAll(keyList(kind)));
                add(es.toArray());
                add(es.toArray(new Object[0]));
                add(es.headSet(key) + " " + es.tailSet(key) + " " + es.subSet(bound(kind), bound(kind)));
                add(es.reversed());
                add(es.hashCode() + " " + es.equals(new TreeSet<>()));
                refuse(() -> add(es.first()));
                refuse(() -> add(es.last()));
                refuse(() -> es.add(key));
                refuse(() -> es.addAll(keyList(kind)));
                refuse(() -> es.remove(key));
                refuse(() -> es.removeAll(keyList(kind)));
                refuse(() -> es.retainAll(keyList(kind)));
                refuse(() -> es.removeIf(x -> true));
                refuse(() -> es.clear());
                refuse(() -> es.forEach(x -> { }));
                refuse(() -> es.iterator().next());
                refuse(() -> es.iterator().remove());
            }
            case 12 -> {
                SortedSet<Object> es = Collections.emptySortedSet();
                int kind2 = skinds[at];
                refuse(() -> add(es.first()));
                refuse(() -> add(es.last()));
                refuse(() -> add(es.headSet(bound(kind2)).first()));
                refuse(() -> add(es.tailSet(bound(kind2)).first()));
                refuse(() -> add(es.subSet(bound(kind2), bound(kind2)).first()));
                refuse(() -> add(es.reversed().first()));
                refuse(() -> es.add(key));
                refuse(() -> es.addAll(keyList(kind2)));
                refuse(() -> es.remove(key));
                refuse(() -> es.removeAll(keyList(kind2)));
                refuse(() -> es.retainAll(keyList(kind2)));
                refuse(() -> es.removeIf(x -> true));
                refuse(() -> es.clear());
                refuse(() -> es.headSet(bound(kind2)).add(key));
                refuse(() -> es.tailSet(bound(kind2)).clear());
                refuse(() -> es.subSet(bound(kind2), bound(kind2)).clear());
                refuse(() -> es.reversed().add(key));
                refuse(() -> es.reversed().clear());
            }
            case 13 -> {
                SortedMap<Object, Object> um = Collections.unmodifiableSortedMap(root);
                add(um.sequencedKeySet() + " " + um.sequencedValues() + " " + um.sequencedEntrySet());
                add(unwatched(um.reversed().reversed()));
                add(describe(um.comparator()));
                add(um.entrySet().toString());
                refuse(() -> um.putFirst(key, value()));
                refuse(() -> um.putLast(key, value()));
                refuse(() -> um.sequencedKeySet().removeFirst());
                refuse(() -> um.sequencedValues().removeFirst());
                refuse(() -> um.sequencedEntrySet().removeFirst());
                refuse(() -> um.headMap(bound(kind)).put(key, value()));
                refuse(() -> um.tailMap(bound(kind)).clear());
                refuse(() -> um.subMap(bound(kind), bound(kind)).clear());
                refuse(() -> um.keySet().add(key));
                refuse(() -> um.values().clear());
                refuse(() -> um.entrySet().clear());
                refuse(() -> um.headMap(bound(kind)).keySet().clear());
            }
            case 14 -> {
                NavigableMap<Object, Object> em = Collections.emptyNavigableMap();
                add(em.descendingMap().size() + " " + em.descendingKeySet().size());
                add(em.headMap(bound(kind), true).size() + " " + em.tailMap(bound(kind), false).size());
                add(em.navigableKeySet() + " " + em.keySet() + " " + em.values() + " " + em.entrySet());
                refuse(() -> em.entrySet().clear());
                refuse(() -> em.firstKey());
                refuse(() -> em.lastKey());
                refuse(() -> em.pollFirstEntry());
                refuse(() -> em.pollLastEntry());
                refuse(() -> em.headMap(bound(kind), true).put(key, value()));
                refuse(() -> em.descendingMap().clear());
                refuse(() -> em.reversed().clear());
                refuse(() -> em.sequencedKeySet().add(key));
                refuse(() -> em.sequencedValues().add(value()));
                refuse(() -> em.sequencedEntrySet().clear());
            }
        }
    }

    static void orderFor(int at) {
        if (method < SET_START) order(maps[at]);
        else if (method < OTHER_START) order(sets[at]);
        else {
            order(maps[at]);
            order(sets[at]);
        }
    }

    public static void main(String[] args) {
        state = Long.parseLong(args[0]);
        int count = Integer.parseInt(args[1]);
        if (args.length > 2) watch = Integer.parseInt(args[2]);
        quiet = true;
        for (int i = 0; i < 8; i++) {
            mkinds[i] = random(5);
            skinds[i] = random(5);
            maps[i] = new TreeMap<>(comparatorFor(mkinds[i]));
            sets[i] = new TreeSet<>(comparatorFor(skinds[i]));
        }
        for (int i = 0; i < 8; i++) {
            resetMap(i);
            resetSet(i);
        }
        quiet = false;
        int[] failures = new int[sums.length];
        for (int i = 1; i <= count; i++) {
            method = random(TOTAL);
            if (method == watch || watch == 100) System.out.println("operation " + i + " " + method);
            int at = busyAt = random(8);
            try {
                if (method < SET_START) mapOp(at);
                else if (method < OTHER_START) setOp(at);
                else otherOp(at);
            } catch (RuntimeException e) {
                failures[method]++;
                add(fail(e));
            }
            orderFor(at);
            if (method < SET_START) {
                if (maps[at].size() > 120) {
                    quiet = true;
                    resetMap(at);
                    quiet = false;
                }
            } else if (method < OTHER_START) {
                if (sets[at].size() > 120) {
                    quiet = true;
                    resetSet(at);
                    quiet = false;
                }
            } else {
                if (maps[at].size() > 120 || sets[at].size() > 120) {
                    quiet = true;
                    resetMap(at);
                    resetSet(at);
                    quiet = false;
                }
            }
            if (i % 50000 == 0 || i == count) {
                System.out.println("after " + i);
                for (int j = 0; j < sums.length; j++)
                    if (sums[j] != 0) System.out.println(j + " " + sums[j] + " " + failures[j]);
            }
        }
    }
}
