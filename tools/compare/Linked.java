import java.util.*;
import java.util.function.*;

/**
 * Random operations on linked maps and sets, deques, priority queues, stacks and vectors, and on their views and
 * iterators. Results, exceptions and the order after every operation count, and so does every question to keys,
 * comparators and functions. Prints a sum for each method after every block. Arguments: the seed, the count of
 * operations, and the number of a method to watch; 100 shows all.
 */
@SuppressWarnings("unchecked")
class Linked {
    static long state;
    static final int MAP_START = 0;
    static final int MAP_COUNT = 82;
    static final int SET_START = MAP_START + MAP_COUNT;
    static final int SET_COUNT = 34;
    static final int DEQUE_START = SET_START + SET_COUNT;
    static final int DEQUE_COUNT = 44;
    static final int QUEUE_START = DEQUE_START + DEQUE_COUNT;
    static final int QUEUE_COUNT = 25;
    static final int VECTOR_START = QUEUE_START + QUEUE_COUNT;
    static final int VECTOR_COUNT = 53;
    static final int STACK_START = VECTOR_START + VECTOR_COUNT;
    static final int STACK_COUNT = 6;
    static final int TOTAL = STACK_START + STACK_COUNT;
    static long[] sums = new long[TOTAL + 8];
    static int watch = -1, method, next, busyAt;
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
        // The messages for null, a wrong class and an array store name variables and class loaders of the JDK.
        if (e instanceof NullPointerException || e instanceof ClassCastException || e instanceof ArrayStoreException)
            return e.getClass().getName();
        return e.toString();
    }

    /** Keys and elements note every question that they are asked. */
    static class Item implements Comparable<Item> {
        final int key, id = next++;

        Item(int key) {
            this.key = key;
        }

        public int compareTo(Item o) {
            add(id * 1000003L + o.id);
            return Integer.compare(key, o.key);
        }

        public boolean equals(Object o) {
            int other = o instanceof Item ? ((Item) o).id : -1;
            add(id * 100019L + other);
            return o instanceof Item && ((Item) o).key == key;
        }

        public int hashCode() {
            add(1000033L + id);
            return key / 3 * 17 + 1000003;
        }

        public String toString() {
            return key + "#" + id;
        }
    }

    /** A comparator for priority queues that notes every comparison. */
    static class QOrder implements Comparator<Item> {
        final int mode;

        QOrder(int mode) {
            this.mode = mode;
        }

        public int compare(Item a, Item b) {
            add("q" + mode + "(" + a.id + "," + b.id + ")");
            return switch (mode) {
                case 1 -> Integer.compare(b.key, a.key);
                case 2 -> Integer.compare(a.key / 4, b.key / 4);
                default -> Integer.compare(a.key, b.key);
            };
        }

        public String toString() {
            return "q" + mode;
        }
    }

    /** A comparator for vectors that notes every comparison. */
    static class VOrder implements Comparator<Item> {
        final int mode;

        VOrder(int mode) {
            this.mode = mode;
        }

        public int compare(Item a, Item b) {
            add("v" + mode + "(" + a.id + "," + b.id + ")");
            return switch (mode) {
                case 1 -> Integer.compare(b.key, a.key);
                case 2 -> Integer.compare(a.key / 3, b.key / 3);
                default -> Integer.compare(a.key * 7 + a.id, b.key * 7 + b.id);
            };
        }

        public String toString() {
            return "v" + mode;
        }
    }

    static LinkedHashMap<Item, Object>[] maps = new LinkedHashMap[8];
    static LinkedHashSet<Item>[] sets = new LinkedHashSet[8];
    static ArrayDeque<Item>[] deques = new ArrayDeque[8];
    static PriorityQueue<Item>[] queues = new PriorityQueue[8];
    static Vector<Item>[] vectors = new Vector[8];
    static Stack<Item>[] stacks = new Stack[8];
    static int[] counts = new int[8], qkinds = new int[8];

    static Item item() {
        return new Item(random(26) - 5);
    }

    static Item valueItem() {
        return new Item(random(10));
    }

    static Item fresh() {
        return new Item(random(30));
    }

    static Item key() {
        return random(14) == 0 ? null : item();
    }

    static Item unique() {
        return new Item(100000 + next);
    }

    static Object value() {
        int n = random(12);
        if (n == 0) return null;
        if (n < 3) return valueItem();
        if (n < 5) return random(50);
        return "v" + random(40);
    }

    static Collection<Item> some() {
        int k = random(7);
        if (k == 0) return new ArrayList<>(sets[random(8)]);
        if (k == 1) return new ArrayList<>(deques[random(8)]);
        if (k == 2) return new ArrayList<>(vectors[random(8)]);
        Collection<Item> c;
        if (random(2) == 0) {
            c = new ArrayList<>();
        } else if (random(2) == 0) {
            c = new LinkedList<>();
        } else {
            c = new LinkedHashSet<>();
        }
        for (int i = random(random(4) == 0 ? 24 : 6); i > 0; i--) c.add(item());
        return c;
    }

    static Map<Item, Object> someMap() {
        switch (random(6)) {
            case 0 -> {
                return new LinkedHashMap<>(maps[random(8)]);
            }
            case 1 -> {
                return new HashMap<>(maps[random(8)]);
            }
            case 2 -> {
                Map<Item, Object> m = new LinkedHashMap<>();
                for (int i = random(12); i > 0; i--) m.put(key(), value());
                return m;
            }
            case 3 -> {
                Map<Item, Object> m = new HashMap<>();
                for (int i = random(10); i > 0; i--) m.put(key(), value());
                return m;
            }
            case 4 -> {
                return Collections.emptyMap();
            }
            default -> {
                return new LinkedHashMap<>(maps[random(8)]);
            }
        }
    }

    static Map.Entry<Item, Object> entryOf(Map<Item, Object> m) {
        if (!m.isEmpty() && random(2) == 0) {
            Iterator<Map.Entry<Item, Object>> it = m.entrySet().iterator();
            if (it.hasNext()) return it.next();
        }
        Item k = key();
        Object v = value();
        if (k != null && v != null && random(3) == 0) return Map.entry(k, v);
        return random(2) == 0 ? new AbstractMap.SimpleEntry<>(k, v) : new AbstractMap.SimpleImmutableEntry<>(k, v);
    }

    static void order(Map<Item, Object> m) {
        add(m.size());
        if (m.size() < 50 || random(8) == 0) for (Map.Entry<Item, Object> e : m.entrySet()) add(e.toString());
    }

    static void order(Collection<?> c) {
        add(c.size());
        if (c.size() < 50 || random(8) == 0) for (Object x : c) add(String.valueOf(x));
    }

    static <T> void walk(Iterator<T> it) {
        int drop = random(3) == 0 ? 0 : 1 + random(6);
        for (int i = random(3) == 0 ? random(20) : 1000; i > 0 && it.hasNext(); i--) {
            T x = it.next();
            add(String.valueOf(x));
            if (drop > 0 && random(drop) == 0) it.remove();
            if (random(400) == 0) it.remove();
            if (x instanceof Map.Entry && random(9) == 0) add(((Map.Entry<Item, Object>) x).setValue(value()));
        }
        if (random(9) == 0) it.forEachRemaining(x -> add(String.valueOf(x)));
        if (random(50) == 0) it.next();
    }

    static Object result(Object a, Object b) {
        add(a + "," + b);
        switch (random(40)) {
            case 0 -> throw new IllegalStateException("on " + a);
            case 1 -> {
                if (maps[busyAt] != null) maps[busyAt].put(unique(), 1);
            }
            case 2 -> {
                if (maps[busyAt] != null) maps[busyAt].remove(item());
            }
            default -> { }
        }
        return random(4) == 0 ? null : value();
    }

    // ----- LinkedHashMap -------------------------------------------------------------------------------------

    static void fillMap(int at, int n) {
        for (int i = 0; i < n; i++) maps[at].put(unique(), value());
    }

    static LinkedHashMap<Item, Object> eldest(boolean access, int style, final int limit) {
        final int cap = random(40);
        final float load = 0.4f + random(10) / 10f;
        if (style == 0) {
            return new LinkedHashMap<Item, Object>() {
                protected boolean removeEldestEntry(Map.Entry<Item, Object> e) {
                    add("eldest " + size() + " " + e.getKey());
                    return size() > limit;
                }
            };
        }
        if (style == 1) {
            return new LinkedHashMap<Item, Object>(cap) {
                protected boolean removeEldestEntry(Map.Entry<Item, Object> e) {
                    add("eldest " + size() + " " + e.getKey());
                    return size() > limit;
                }
            };
        }
        if (style == 2) {
            return new LinkedHashMap<Item, Object>(cap, load) {
                protected boolean removeEldestEntry(Map.Entry<Item, Object> e) {
                    add("eldest " + size() + " " + e.getKey());
                    return size() > limit;
                }
            };
        }
        if (style == 3) {
            return new LinkedHashMap<Item, Object>(cap, load, access) {
                protected boolean removeEldestEntry(Map.Entry<Item, Object> e) {
                    add("eldest " + size() + " " + e.getKey());
                    return size() > limit;
                }
            };
        }
        return new LinkedHashMap<Item, Object>(maps[random(8)]) {
            protected boolean removeEldestEntry(Map.Entry<Item, Object> e) {
                add("eldest " + size() + " " + e.getKey());
                return size() > limit;
            }
        };
    }

    static LinkedHashMap<Item, Object> basicMap(int kind) {
        return switch (kind) {
            case 0 -> new LinkedHashMap<>();
            case 1 -> new LinkedHashMap<>(random(70));
            case 2 -> new LinkedHashMap<>(random(40), 0.4f + random(10) / 10f);
            case 3 -> new LinkedHashMap<>(random(40), 0.75f, true);
            case 4 -> eldest(true, random(4), random(8));
            case 5 -> eldest(false, random(4), random(8));
            default -> new LinkedHashMap<>();
        };
    }

    static SequencedMap<Item, Object> seqTarget(LinkedHashMap<Item, Object> m) {
        Object x = m;
        for (int i = random(4); i > 0; i--) x = ((SequencedMap<Item, Object>) x).reversed();
        return (SequencedMap<Item, Object>) x;
    }

    static Map<Item, Object> mapTarget(LinkedHashMap<Item, Object> m) {
        return seqTarget(m);
    }

    static Set<Item> keySetTarget(LinkedHashMap<Item, Object> m) {
        SequencedMap<Item, Object> sm = seqTarget(m);
        if (random(3) == 0) return sm.keySet();
        SequencedSet<Item> s = sm.sequencedKeySet();
        for (int i = random(3); i > 0; i--) s = s.reversed();
        return s;
    }

    static SequencedSet<Item> seqKeyTarget(LinkedHashMap<Item, Object> m) {
        SequencedMap<Item, Object> sm = seqTarget(m);
        SequencedSet<Item> s = sm.sequencedKeySet();
        for (int i = random(3); i > 0; i--) s = s.reversed();
        return s;
    }

    static Collection<Object> valuesTarget(LinkedHashMap<Item, Object> m) {
        SequencedMap<Item, Object> sm = seqTarget(m);
        if (random(3) == 0) return sm.values();
        SequencedCollection<Object> c = sm.sequencedValues();
        for (int i = random(3); i > 0; i--) c = c.reversed();
        return c;
    }

    static SequencedCollection<Object> seqValuesTarget(LinkedHashMap<Item, Object> m) {
        SequencedMap<Item, Object> sm = seqTarget(m);
        SequencedCollection<Object> c = sm.sequencedValues();
        for (int i = random(3); i > 0; i--) c = c.reversed();
        return c;
    }

    static Set<Map.Entry<Item, Object>> entrySetTarget(LinkedHashMap<Item, Object> m) {
        SequencedMap<Item, Object> sm = seqTarget(m);
        if (random(3) == 0) return sm.entrySet();
        SequencedSet<Map.Entry<Item, Object>> s = sm.sequencedEntrySet();
        for (int i = random(3); i > 0; i--) s = s.reversed();
        return s;
    }

    static SequencedSet<Map.Entry<Item, Object>> seqEntryTarget(LinkedHashMap<Item, Object> m) {
        SequencedMap<Item, Object> sm = seqTarget(m);
        SequencedSet<Map.Entry<Item, Object>> s = sm.sequencedEntrySet();
        for (int i = random(3); i > 0; i--) s = s.reversed();
        return s;
    }

    static void mapOp(int at) {
        int k = method - MAP_START;
        LinkedHashMap<Item, Object> m = maps[at];
        Map<Item, Object> t = mapTarget(m);
        SequencedMap<Item, Object> st = (SequencedMap<Item, Object>) (Object) t;
        Item key = key();
        BiFunction<Object, Object, Object> f = random(70) == 0 ? null : Linked::result;
        switch (k) {
            case 0 -> maps[at] = new LinkedHashMap<>();
            case 1 -> maps[at] = new LinkedHashMap<>(random(80));
            case 2 -> maps[at] = new LinkedHashMap<>(random(80), 0.1f + random(20) / 10f);
            case 3 -> maps[at] = new LinkedHashMap<>(random(80), 0.2f + random(20) / 10f, random(2) == 0);
            case 4 -> {
                Map<Item, Object> src = someMap();
                maps[at] = random(3) == 0 ? new LinkedHashMap<>(src) : new LinkedHashMap<>(maps[random(8)]);
            }
            case 5 -> maps[at] = eldest(false, random(5), random(10));
            case 6 -> maps[at] = eldest(true, random(5), random(10));
            case 7 -> {
                if (random(2) == 0) {
                    add(LinkedHashMap.newLinkedHashMap(random(80)));
                } else {
                    add(LinkedHashMap.newHashMap(random(80)));
                }
            }
            case 8 -> {
                LinkedHashMap<Item, Object> src = maps[random(8)];
                // Qahwa can't copy an object of a class below LinkedHashMap.
                if (src.getClass().getName().startsWith("java.util.")) maps[at] = (LinkedHashMap<Item, Object>) src.clone();
            }
            case 9 -> add(t.put(key, value()));
            case 10 -> add(t.putIfAbsent(key, value()));
            case 11 -> add(t.get(key));
            case 12 -> add(t.getOrDefault(key, 77));
            case 13 -> add(t.remove(key));
            case 14 -> add(t.remove(key, random(2) == 0 ? value() : t.get(key)));
            case 15 -> add(t.containsKey(key));
            case 16 -> add(t.containsValue(value()));
            case 17 -> add(t.replace(key, value()));
            case 18 -> add(t.replace(key, random(2) == 0 ? value() : t.get(key), value()));
            case 19 -> t.putAll(someMap());
            case 20 -> t.clear();
            case 21 -> add(t.computeIfAbsent(key, f == null ? null : x -> result(x, null)));
            case 22 -> add(t.computeIfPresent(key, f));
            case 23 -> add(t.compute(key, f));
            case 24 -> add(t.merge(key, value(), f));
            case 25 -> t.replaceAll(f);
            case 26 -> t.forEach(f == null ? null : (x, y) -> result(x, y));
            case 27 -> add(t.equals(random(3) == 0 ? new LinkedHashMap<>(m) : maps[random(8)]));
            case 28 -> add(t.hashCode());
            case 29 -> add(t.toString());
            case 30 -> add(st.putFirst(key, value()));
            case 31 -> add(st.putLast(key, value()));
            case 32 -> add(st.firstEntry());
            case 33 -> add(st.lastEntry());
            case 34 -> add(st.pollFirstEntry());
            case 35 -> add(st.pollLastEntry());
            case 36 -> add(t.size() + " " + t.isEmpty());
            case 37 -> {
                add(m.reversed());
                add(m.reversed().reversed() == m);
            }
            case 38 -> {
                Set<Item> ks = t.keySet();
                SequencedSet<Item> sk = st.sequencedKeySet();
                add(ks.contains(key));
                add(sk.contains(key));
                add(ks.size() + " " + ks.isEmpty());
                add(ks.toArray());
                add(ks.toString());
                add(sk.toString());
                add(ks.containsAll(some()));
                add(ks.hashCode());
                add(ks.equals(new LinkedHashSet<>(sk)));
            }
            case 39 -> {
                Collection<Object> vs = st.values();
                SequencedCollection<Object> sv = st.sequencedValues();
                add(vs.contains(key));
                add(sv.contains(key));
                add(vs.size() + " " + vs.isEmpty());
                add(vs.toArray());
                add(vs.toArray(new Item[random(8)]));
                add(vs.toString());
                add(sv.toString());
                add(vs.containsAll(some()));
                add(vs.equals(vs));
                add(vs.equals(new ArrayList<>(sv)));
            }
            case 40 -> {
                Set<Item> ks = keySetTarget(m);
                add(ks.remove(key));
                add(ks.removeAll(some()));
                add(ks.retainAll(some()));
            }
            case 41 -> walk(keySetTarget(m).iterator());
            case 42 -> {
                LinkedHashMap<Item, Object> b = maps[at];
                Iterator<Item> it = b.keySet().iterator();
                if (it.hasNext()) {
                    it.next();
                    b.put(unique(), value());
                    it.next();
                }
            }
            case 43 -> add(keySetTarget(m).add(key));
            case 44 -> add(keySetTarget(m).addAll(some()));
            case 45 -> {
                Set<Item> ks = keySetTarget(m);
                add(ks.containsAll(some()));
                add(ks.hashCode());
                add(ks.toArray(new Item[random(10)]));
                add(ks.toArray(Item[]::new));
                add(ks.toString());
            }
            case 46 -> {
                fillMap(at, 3);
                SequencedSet<Item> s = seqKeyTarget(m);
                add(s.getFirst());
                add(s.getLast());
            }
            case 47 -> {
                fillMap(at, 3);
                SequencedSet<Item> s = seqKeyTarget(m);
                add(s.removeFirst());
                add(s.removeLast());
            }
            case 48 -> seqKeyTarget(m).addFirst(key);
            case 49 -> seqKeyTarget(m).addLast(key);
            case 50 -> {
                SequencedSet<Item> s = seqKeyTarget(m);
                add(s.removeIf(x -> {
                    add(x);
                    return random(5) == 0;
                }));
                s.forEach(x -> add(x));
            }
            case 51 -> {
                SequencedSet<Item> s = seqKeyTarget(m);
                add(s.reversed());
                add(s.reversed().reversed().toString());
            }
            case 52 -> {
                Collection<Object> vs = valuesTarget(m);
                add(vs.contains(key));
                add(vs.size() + " " + vs.isEmpty());
                add(vs.toArray());
                add(vs.toArray(new Object[random(8)]));
                add(vs.toString());
                add(vs.containsAll(some()));
                add(vs.equals(vs));
                add(vs.equals(new ArrayList<>(vs)));
            }
            case 53 -> {
                Collection<Object> vs = valuesTarget(m);
                add(vs.remove(key));
                add(vs.removeAll(some()));
                add(vs.retainAll(some()));
            }
            case 54 -> walk(valuesTarget(m).iterator());
            case 55 -> {
                LinkedHashMap<Item, Object> b = maps[at];
                Iterator<Object> it = b.values().iterator();
                if (it.hasNext()) {
                    it.next();
                    b.put(unique(), value());
                    it.next();
                }
            }
            case 56 -> add(valuesTarget(m).add(key));
            case 57 -> add(valuesTarget(m).addAll(some()));
            case 58 -> {
                Collection<Object> vs = valuesTarget(m);
                add(vs.removeIf(x -> {
                    add(x);
                    return random(5) == 0;
                }));
                vs.forEach(x -> add(x));
            }
            case 59 -> valuesTarget(m).clear();
            case 60 -> {
                fillMap(at, 3);
                SequencedCollection<Object> c = seqValuesTarget(m);
                add(c.getFirst());
                add(c.getLast());
            }
            case 61 -> {
                fillMap(at, 3);
                SequencedCollection<Object> c = seqValuesTarget(m);
                add(c.removeFirst());
                add(c.removeLast());
            }
            case 62 -> seqValuesTarget(m).addFirst(key);
            case 63 -> seqValuesTarget(m).addLast(key);
            case 64 -> {
                SequencedCollection<Object> c = seqValuesTarget(m);
                add(c.reversed());
                add(c.reversed().reversed().toString());
            }
            case 65 -> {
                Set<Map.Entry<Item, Object>> es = st.entrySet();
                SequencedSet<Map.Entry<Item, Object>> se = st.sequencedEntrySet();
                Map.Entry<Item, Object> e = entryOf(m);
                add(es.contains(e));
                add(se.contains(e));
                add(es.size() + " " + es.isEmpty());
                add(es.toArray());
                add(es.toString());
                add(se.toString());
                add(es.containsAll(new ArrayList<>(se)));
                add(es.equals(se));
                add(e.hashCode() + " " + e.equals(entryOf(m)));
                add(Map.Entry.copyOf(new AbstractMap.SimpleEntry<>(key, value())));
            }
            case 66 -> {
                Set<Map.Entry<Item, Object>> es = entrySetTarget(m);
                Map.Entry<Item, Object> e = entryOf(m);
                add(es.remove(e));
                add(es.removeAll(new LinkedHashSet<>(es)));
                add(es.retainAll(new ArrayList<>(es)));
            }
            case 67 -> {
                Iterator<Map.Entry<Item, Object>> it = entrySetTarget(m).iterator();
                walk(it);
            }
            case 68 -> {
                LinkedHashMap<Item, Object> b = maps[at];
                if (b.isEmpty()) b.put(unique(), value());
                Iterator<Map.Entry<Item, Object>> it = b.entrySet().iterator();
                it.next();
                b.put(unique(), value());
                it.next();
            }
            case 69 -> add(entrySetTarget(m).add(new AbstractMap.SimpleEntry<>(key, value())));
            case 70 -> add(entrySetTarget(m).addAll(new LinkedHashSet<>(entrySetTarget(m))));
            case 71 -> {
                Set<Map.Entry<Item, Object>> es = entrySetTarget(m);
                add(es.removeIf(e -> {
                    add(e);
                    return random(5) == 0;
                }));
                es.forEach(e -> add(e));
            }
            case 72 -> entrySetTarget(m).clear();
            case 73 -> {
                fillMap(at, 3);
                SequencedSet<Map.Entry<Item, Object>> se = seqEntryTarget(m);
                add(se.getFirst());
                add(se.getLast());
            }
            case 74 -> {
                fillMap(at, 3);
                SequencedSet<Map.Entry<Item, Object>> se = seqEntryTarget(m);
                add(se.removeFirst());
                add(se.removeLast());
            }
            case 75 -> seqEntryTarget(m).addFirst(new AbstractMap.SimpleEntry<>(key, value()));
            case 76 -> seqEntryTarget(m).addLast(new AbstractMap.SimpleEntry<>(key, value()));
            case 77 -> {
                SequencedSet<Map.Entry<Item, Object>> se = seqEntryTarget(m);
                add(se.reversed());
                add(se.reversed().reversed().toString());
            }
            case 78 -> {
                fillMap(at, 3);
                SequencedSet<Map.Entry<Item, Object>> se = seqEntryTarget(m);
                Map.Entry<Item, Object> e = se.getFirst();
                add(e.getKey() + " " + e.getValue() + " " + e.setValue(value()));
            }
            case 79 -> {
                fillMap(at, 3);
                Map.Entry<Item, Object> e = random(2) == 0 ? st.firstEntry() : st.lastEntry();
                if (e == null) {
                    add("no entry");
                } else {
                    add(e.getKey() + " " + e.getValue() + " " + e.hashCode() + " " + e.setValue(value()));
                }
            }
            case 80 -> keySetTarget(m).clear();
            case 81 -> {
                Map.Entry<Item, Object> a = st.firstEntry(), b = st.lastEntry();
                add(a == null ? "none" : a.getKey() + "=" + a.getValue());
                add(b == null ? "none" : b.getKey() + "=" + b.getValue());
                add(a == null ? false : a.equals(b));
            }
        }
    }

    // ----- LinkedHashSet -------------------------------------------------------------------------------------

    static SequencedSet<Item> setTarget(LinkedHashSet<Item> s) {
        Object x = s;
        for (int i = random(4); i > 0; i--) x = ((SequencedSet<Item>) x).reversed();
        return (SequencedSet<Item>) x;
    }

    static LinkedHashSet<Item> madeSet() {
        return switch (random(4)) {
            case 0 -> new LinkedHashSet<>();
            case 1 -> new LinkedHashSet<>(random(60));
            case 2 -> new LinkedHashSet<>(random(40), 0.2f + random(16) / 10f);
            default -> new LinkedHashSet<>(some());
        };
    }

    static void setOp(int at) {
        int k = method - SET_START;
        LinkedHashSet<Item> s0 = sets[at];
        SequencedSet<Item> s = setTarget(s0);
        Item key = key();
        switch (k) {
            case 0 -> sets[at] = new LinkedHashSet<>();
            case 1 -> sets[at] = new LinkedHashSet<>(random(70));
            case 2 -> sets[at] = new LinkedHashSet<>(random(70), 0.1f + random(20) / 10f);
            case 3 -> sets[at] = new LinkedHashSet<>(some());
            case 4 -> {
                if (random(2) == 0) add(LinkedHashSet.newLinkedHashSet(random(70)));
                else add(LinkedHashSet.newHashSet(random(70)));
            }
            case 5 -> sets[at] = (LinkedHashSet<Item>) s0.clone();
            case 6 -> add(s.add(key));
            case 7 -> add(s.remove(key));
            case 8 -> add(s.contains(key));
            case 9 -> add(s.addAll(some()));
            case 10 -> add(s.retainAll(some()));
            case 11 -> add(s.removeAll(some()));
            case 12 -> add(s.containsAll(some()));
            case 13 -> s.clear();
            case 14 -> add(s.size() + " " + s.isEmpty());
            case 15 -> walk(s.iterator());
            case 16 -> {
                Iterator<Item> it = s.iterator();
                if (it.hasNext()) {
                    it.next();
                    s.add(unique());
                    it.next();
                }
            }
            case 17 -> {
                add(s.toArray());
                add(s.toArray(new Item[random(10)]));
                add(s.toArray(new Object[random(10)]));
                add(s.toArray(Item[]::new));
            }
            case 18 -> {
                add(s.hashCode());
                add(s.toString());
                add(s.equals(random(3) == 0 ? new LinkedHashSet<>(s0) : sets[random(8)]));
            }
            case 19 -> {
                add(s.removeIf(x -> {
                    add(x);
                    return random(5) == 0;
                }));
                s.forEach(x -> add(x));
            }
            case 20 -> s.addFirst(key);
            case 21 -> s.addLast(key);
            case 22 -> add(s.getFirst());
            case 23 -> add(s.getLast());
            case 24 -> add(s.removeFirst());
            case 25 -> add(s.removeLast());
            case 26 -> {
                add(s0.reversed());
                add(s0.reversed().reversed());
                add(s0.reversed().getFirst());
                add(s0.reversed().getLast());
                add(s0.reversed().iterator().hasNext());
            }
            case 27 -> {
                add(s.contains(key));
                add(s.size() + " " + s.isEmpty());
                add(s.toArray());
                add(s.toString());
                add(s.containsAll(some()));
                add(s.hashCode());
                add(s.equals(new LinkedHashSet<>(s)));
            }
            case 28 -> {
                add(s.remove(key));
                add(s.removeAll(some()));
                add(s.retainAll(some()));
            }
            case 29 -> walk(s.reversed().iterator());
            case 30 -> {
                SequencedSet<Item> r = s.reversed();
                add(r.getFirst());
                add(r.getLast());
                add(r.removeFirst());
                add(r.removeLast());
            }
            case 31 -> {
                SequencedSet<Item> r = s.reversed();
                r.addFirst(key);
                r.addLast(key);
                add(r.reversed());
                add(r.reversed().reversed().toString());
            }
            case 32 -> {
                SequencedSet<Item> r = s.reversed();
                if (r.isEmpty()) r.add(item());
                Iterator<Item> it = r.iterator();
                it.next();
                r.add(unique());
                it.next();
            }
            case 33 -> {
                s.addFirst(key);
                add(s.removeFirst());
            }
        }
    }

    // ----- ArrayDeque ----------------------------------------------------------------------------------------

    static Item elem() {
        return random(12) == 0 ? null : item();
    }

    static ArrayDeque<Item> madeDeque() {
        int[] starts = { 0, 1, 2, 3, 7, 8, 9, 15, 16, 17, 31, 32, 33, 63, 64, 65, 100 };
        ArrayDeque<Item> d = new ArrayDeque<>(starts[random(starts.length)]);
        for (int i = random(10); i > 0; i--) d.addLast(item());
        return d;
    }

    static Deque<Item> dequeTarget(ArrayDeque<Item> d) {
        Object x = d;
        for (int i = random(4); i > 0; i--) x = ((Deque<Item>) x).reversed();
        return (Deque<Item>) x;
    }

    static void dequeOp(int at) {
        int k = method - DEQUE_START;
        ArrayDeque<Item> d0 = deques[at];
        Deque<Item> d = dequeTarget(d0);
        Item key = elem();
        Item find = random(8) == 0 ? null : item();
        switch (k) {
            case 0 -> deques[at] = new ArrayDeque<>();
            case 1 -> {
                int[] starts = { 0, 1, 2, 3, 4, 7, 8, 9, 15, 16, 17, 31, 32, 33, 63, 64, 65, 127, 128, 129, 200 };
                deques[at] = new ArrayDeque<>(starts[random(starts.length)]);
            }
            case 2 -> {
                Collection<Item> c;
                if (random(4) == 0) {
                    c = new ArrayList<>(deques[random(8)]);
                } else if (random(3) == 0) {
                    c = new ArrayList<>(vectors[random(8)]);
                } else {
                    c = some();
                }
                if (random(10) == 0) c.add(null);
                deques[at] = new ArrayDeque<>(c);
            }
            case 3 -> deques[at] = (ArrayDeque<Item>) d0.clone();
            case 4 -> add(d.add(key));
            case 5 -> d.addFirst(key);
            case 6 -> d.addLast(key);
            case 7 -> add(d.offer(key));
            case 8 -> add(d.offerFirst(key));
            case 9 -> add(d.offerLast(key));
            case 10 -> d.push(key);
            case 11 -> add(d.remove());
            case 12 -> add(d.removeFirst());
            case 13 -> add(d.removeLast());
            case 14 -> add(d.remove(find));
            case 15 -> add(d.removeFirstOccurrence(find));
            case 16 -> add(d.removeLastOccurrence(find));
            case 17 -> add(d.poll());
            case 18 -> add(d.pollFirst());
            case 19 -> add(d.pollLast());
            case 20 -> add(d.element());
            case 21 -> add(d.getFirst());
            case 22 -> add(d.getLast());
            case 23 -> add(d.peek());
            case 24 -> add(d.peekFirst());
            case 25 -> add(d.peekLast());
            case 26 -> add(d.pop());
            case 27 -> add(d.contains(find));
            case 28 -> add(d.size() + " " + d.isEmpty());
            case 29 -> d.clear();
            case 30 -> walk(d.iterator());
            case 31 -> {
                if (d.size() < 2) {
                    d.add(item());
                    d.add(item());
                }
                Iterator<Item> it = d.iterator();
                it.next();
                d.add(item());
                it.next();
            }
            case 32 -> {
                Iterator<Item> it = d.descendingIterator();
                int drop = random(3) == 0 ? 0 : 1 + random(4);
                for (int i = 0; i < 1000 && it.hasNext(); i++) {
                    add(it.next());
                    if (drop > 0 && random(drop) == 0) it.remove();
                }
            }
            case 33 -> {
                if (d.size() < 2) {
                    d.add(item());
                    d.add(item());
                }
                Iterator<Item> it = d.descendingIterator();
                it.next();
                d.add(item());
                it.next();
            }
            case 34 -> {
                add(d0.reversed());
                add(d0.reversed().reversed());
                add(d0.reversed().descendingIterator().hasNext());
                add(d0.reversed().getFirst());
                add(d0.reversed().getLast());
            }
            case 35 -> add(d.removeIf(x -> {
                add(x);
                return random(5) == 0;
            }));
            case 36 -> add(d.removeAll(some()));
            case 37 -> add(d.retainAll(some()));
            case 38 -> add(d.containsAll(some()));
            case 39 -> add(d.addAll(some()));
            case 40 -> {
                add(d.toArray());
                add(d.toArray(new Item[random(10)]));
                add(d.toArray(new Object[random(10)]));
                add(d.toArray(Item[]::new));
            }
            case 41 -> {
                add(d.toString());
                add(d.equals(new ArrayDeque<>(d)));
                add(d.equals(some()));
            }
            case 42 -> d.forEach(x -> add(x));
            case 43 -> {
                ArrayDeque<Item> z = new ArrayDeque<>(d);
                add(z.addAll(Arrays.asList(item(), null)));
            }
        }
    }

    // ----- PriorityQueue -------------------------------------------------------------------------------------

    static Comparator<Item> qComparator(int kind) {
        return switch (kind) {
            case 0 -> null;
            default -> new QOrder(kind);
        };
    }

    static PriorityQueue<Item> madeQueue() {
        int kind = random(4);
        PriorityQueue<Item> q = new PriorityQueue<>(qComparator(kind));
        for (int i = random(12); i > 0; i--) q.add(item());
        return q;
    }

    static void queueOp(int at) {
        int k = method - QUEUE_START;
        PriorityQueue<Item> q = queues[at];
        Item key = random(10) == 0 ? null : item();
        BiFunction<Item, Object, Object> ignored = null;
        switch (k) {
            case 0 -> queues[at] = new PriorityQueue<>();
            case 1 -> queues[at] = new PriorityQueue<>(random(80));
            case 2 -> queues[at] = new PriorityQueue<>(random(80), qComparator(random(4)));
            case 3 -> queues[at] = new PriorityQueue<>(qComparator(random(4)));
            case 4 -> {
                Collection<Item> c = new ArrayList<>(some());
                if (random(9) == 0) c.add(null);
                queues[at] = new PriorityQueue<>(c);
            }
            case 5 -> queues[at] = new PriorityQueue<>(queues[random(8)]);
            case 6 -> {
                TreeSet<Item> ts = new TreeSet<>(qComparator(random(4)));
                for (int i = random(12); i > 0; i--) ts.add(item());
                queues[at] = new PriorityQueue<>(ts);
            }
            case 7 -> add(q.add(key));
            case 8 -> add(q.offer(key));
            case 9 -> add(q.peek());
            case 10 -> {
                if (random(10) == 0) add(new PriorityQueue<Item>().element());
                else add(q.element());
            }
            case 11 -> add(q.poll());
            case 12 -> {
                if (random(10) == 0) add(new PriorityQueue<Item>().remove());
                else add(q.remove());
            }
            case 13 -> add(q.remove(key));
            case 14 -> add(q.contains(key));
            case 15 -> add(q.size() + " " + q.isEmpty());
            case 16 -> q.clear();
            case 17 -> walk(q.iterator());
            case 18 -> {
                if (q.size() < 2) {
                    q.add(item());
                    q.add(item());
                }
                Iterator<Item> it = q.iterator();
                it.next();
                q.add(item());
                it.next();
            }
            case 19 -> add(q.removeIf(x -> {
                add(x);
                return random(5) == 0;
            }));
            case 20 -> q.forEach(x -> add(x));
            case 21 -> {
                Collection<Item> c = random(12) == 0 ? new ArrayList<>(Arrays.asList(item(), null)) : some();
                add(q.addAll(c));
            }
            case 22 -> {
                Collection<Item> c = some();
                add(q.removeAll(c));
                add(q.retainAll(c));
                add(q.containsAll(c));
            }
            case 23 -> {
                add(q.toArray());
                add(q.toArray(new Item[random(10)]));
                add(q.toArray(new Object[random(10)]));
                add(q.toArray(Item[]::new));
                add(q.toString());
            }
            case 24 -> add(q.comparator());
        }
    }

    // ----- Vector and Stack ---------------------------------------------------------------------------------

    static Comparator<Item> vComparator() {
        return random(3) == 0 ? null : new VOrder(random(3));
    }

    static Vector<Item> madeVector() {
        Vector<Item> v;
        switch (random(4)) {
            case 0 -> v = new Vector<>();
            case 1 -> v = new Vector<>(random(20));
            case 2 -> v = new Vector<>(random(20), random(10));
            default -> v = new Vector<>(some());
        }
        for (int i = random(10); i > 0; i--) v.add(item());
        return v;
    }

    static List<Item> listTarget(Vector<Item> v) {
        Object x = v;
        for (int i = random(4); i > 0; i--) x = ((List<Item>) x).reversed();
        return (List<Item>) x;
    }

    static void vectorOp(int at) {
        int k = method - VECTOR_START;
        Vector<Item> v0 = vectors[at];
        List<Item> l = listTarget(v0);
        Item key = key();
        switch (k) {
            case 0 -> vectors[at] = new Vector<>();
            case 1 -> vectors[at] = new Vector<>(random(30));
            case 2 -> vectors[at] = new Vector<>(random(30), random(15));
            case 3 -> vectors[at] = new Vector<>(some());
            case 4 -> vectors[at] = (Vector<Item>) v0.clone();
            case 5 -> add(l.add(key));
            case 6 -> l.add(random(l.size() + 1), key);
            case 7 -> {
                v0.addElement(key);
                add(v0.get(v0.size() - 1));
            }
            case 8 -> {
                int i = random(12) == 0 ? l.size() + random(3) : random(l.size() + 1);
                add(l.get(i));
            }
            case 9 -> {
                int i = random(12) == 0 ? v0.size() + random(3) : random(v0.size() + 1);
                add(v0.elementAt(i));
            }
            case 10 -> add(l.size() + " " + l.isEmpty());
            case 11 -> {
                if (random(8) == 0) add(new Vector<Item>().firstElement());
                else add(v0.firstElement());
            }
            case 12 -> {
                if (random(8) == 0) add(new Vector<Item>().lastElement());
                else add(v0.lastElement());
            }
            case 13 -> {
                int i = random(12) == 0 ? l.size() + random(3) : random(l.size() + 1);
                add(l.remove(i));
            }
            case 14 -> add(l.remove((Object) key));
            case 15 -> add(v0.removeElement(key));
            case 16 -> {
                int i = random(12) == 0 ? v0.size() + random(3) : random(v0.size() + 1);
                v0.removeElementAt(i);
            }
            case 17 -> v0.removeAllElements();
            case 18 -> {
                int i = random(12) == 0 ? v0.size() + random(4) : random(v0.size() + 1);
                v0.insertElementAt(key, i);
            }
            case 19 -> {
                int i = random(12) == 0 ? v0.size() + random(3) : random(v0.size() + 1);
                v0.setElementAt(key, i);
            }
            case 20 -> {
                int i = random(12) == 0 ? l.size() + random(3) : random(l.size() + 1);
                add(l.set(i, key));
            }
            case 21 -> add(l.indexOf(key));
            case 22 -> add(v0.indexOf(key, random(v0.size() + 2)));
            case 23 -> add(l.lastIndexOf(key));
            case 24 -> add(v0.lastIndexOf(key, random(v0.size() + 2)));
            case 25 -> add(l.contains(key));
            case 26 -> l.clear();
            case 27 -> walk(l.iterator());
            case 28 -> {
                if (l.isEmpty()) l.add(item());
                Iterator<Item> it = l.iterator();
                it.next();
                l.add(unique());
                it.next();
            }
            case 29 -> {
                ListIterator<Item> it = l.listIterator();
                for (int i = random(10); i > 0; i--) {
                    int what = random(6);
                    if (what < 2 && it.hasNext()) add(it.next());
                    else if (what == 2 && it.hasPrevious()) add(it.previous());
                    else if (what == 3) it.add(item());
                    else if (what == 4 && it.hasPrevious()) it.set(item());
                    else if (what == 5 && it.hasPrevious()) it.remove();
                    add(it.nextIndex() * 1000L + it.previousIndex());
                }
            }
            case 30 -> {
                ListIterator<Item> it = l.listIterator(random(l.size() + 1));
                for (int i = random(10); i > 0; i--) {
                    if (it.hasNext()) add(it.next());
                    if (it.hasPrevious() && random(3) == 0) add(it.previous());
                    if (random(4) == 0) it.add(item());
                    if (it.hasPrevious() && random(5) == 0) it.set(item());
                    if (it.hasPrevious() && random(6) == 0) it.remove();
                    add(it.nextIndex() * 1000L + it.previousIndex());
                }
            }
            case 31 -> {
                if (l.isEmpty()) l.add(item());
                ListIterator<Item> it = l.listIterator();
                it.next();
                l.add(item());
                it.next();
            }
            case 32 -> {
                int n = l.size();
                int from, to;
                if (random(10) == 0) {
                    from = random(n + 2);
                    to = random(n + 2);
                } else {
                    from = random(n + 1);
                    to = from + random(n - from + 1);
                }
                List<Item> sub = l.subList(from, to);
                add(sub.size() + " " + sub);
                if (random(2) == 0 && !sub.isEmpty()) add(sub.get(random(sub.size())));
                if (random(3) == 0) {
                    sub.add(item());
                } else if (random(3) == 0 && !sub.isEmpty()) {
                    sub.set(random(sub.size()), item());
                } else if (random(4) == 0 && !sub.isEmpty()) {
                    sub.remove(random(sub.size()));
                } else if (random(5) == 0) {
                    sub.sort(vComparator());
                } else if (random(6) == 0) {
                    add(sub.reversed());
                    add(sub.reversed().reversed());
                    add(new ArrayList<>(sub.subList(0, sub.size() / 2)));
                }
            }
            case 33 -> l.sort(vComparator());
            case 34 -> l.forEach(x -> add(x));
            case 35 -> add(l.removeIf(x -> {
                add(x);
                return random(5) == 0;
            }));
            case 36 -> {
                Object other = switch (random(4)) {
                    case 0 -> new Vector<>(v0);
                    case 1 -> new ArrayList<>(v0);
                    case 2 -> new LinkedList<>(v0);
                    default -> v0;
                };
                add(l.equals(other));
                add(l.equals(listsFor(l)));
            }
            case 37 -> add(l.toString());
            case 38 -> add(l.hashCode());
            case 39 -> add(l.addAll(some()));
            case 40 -> add(l.addAll(random(l.size() + 1), some()));
            case 41 -> {
                Collection<Item> c = some();
                add(l.removeAll(c));
                add(l.retainAll(c));
                add(l.containsAll(c));
            }
            case 42 -> {
                add(l.toArray());
                add(l.toArray(new Item[random(10)]));
                add(l.toArray(new Object[random(10)]));
                add(l.toArray(Item[]::new));
            }
            case 43 -> {
                add(v0.capacity());
                v0.ensureCapacity(random(50));
                v0.trimToSize();
                add(v0.capacity());
            }
            case 44 -> {
                int n = random(15) == 0 ? -1 : random(v0.size() + 5);
                v0.setSize(n);
            }
            case 45 -> {
                Object[] a = new Object[v0.size() + (random(5) == 0 ? -1 : random(3))];
                if (a.length < 0) a = new Object[0];
                v0.copyInto(a);
                add(a);
            }
            case 46 -> {
                Enumeration<Item> e = v0.elements();
                for (int i = random(20); i > 0 && e.hasMoreElements(); i--) add(e.nextElement());
                if (random(10) == 0) add(e.nextElement());
            }
            case 47 -> v0.replaceAll(x -> {
                add(x);
                if (random(30) == 0) throw new IllegalStateException("on " + x);
                return random(4) == 0 ? null : item();
            });
            case 48 -> {
                List<Item> r = v0.reversed();
                add(r);
                add(r.reversed());
                if (!r.isEmpty()) add(r.getFirst());
                if (!r.isEmpty()) add(r.getLast());
                if (random(2) == 0) r.addFirst(item());
                if (random(2) == 0) r.addLast(item());
            }
            case 49 -> l.addFirst(key);
            case 50 -> l.addLast(key);
            case 51 -> {
                if (l.isEmpty()) l.add(item());
                add(l.getFirst());
                add(l.getLast());
            }
            case 52 -> {
                if (l.size() < 1) {
                    l.add(item());
                    l.add(item());
                }
                add(l.removeFirst());
                if (!l.isEmpty()) add(l.removeLast());
            }
        }
    }

    static <E> List<E> listsFor(List<E> l) {
        return random(2) == 0 ? new ArrayList<>(l) : new LinkedList<>(l);
    }

    static void stackOp(int at) {
        int k = method - STACK_START;
        Stack<Item> s = stacks[at];
        Item key = key();
        switch (k) {
            case 0 -> stacks[at] = new Stack<>();
            case 1 -> add(s.push(key));
            case 2 -> {
                if (random(8) == 0) add(new Stack<Item>().pop());
                else add(s.pop());
            }
            case 3 -> {
                if (random(8) == 0) add(new Stack<Item>().peek());
                else add(s.peek());
            }
            case 4 -> add(s.empty());
            case 5 -> add(s.search(key));
        }
    }

    static void orderFor(int at) {
        if (method < SET_START) order(maps[at]);
        else if (method < DEQUE_START) order(sets[at]);
        else if (method < QUEUE_START) order(deques[at]);
        else if (method < VECTOR_START) order(queues[at]);
        else if (method < STACK_START) order(vectors[at]);
        else order(stacks[at]);
    }

    public static void main(String[] args) {
        state = Long.parseLong(args[0]);
        int count = Integer.parseInt(args[1]);
        if (args.length > 2) watch = Integer.parseInt(args[2]);
        quiet = true;
        for (int i = 0; i < 8; i++) {
            counts[i] = 4 + random(26);
            maps[i] = new LinkedHashMap<>();
            sets[i] = new LinkedHashSet<>();
            deques[i] = new ArrayDeque<>();
            queues[i] = new PriorityQueue<>();
            vectors[i] = new Vector<>();
            stacks[i] = new Stack<>();
        }
        // Start with different map kinds and some contents.
        for (int i = 0; i < 8; i++) {
            maps[i] = madeMapKind(i);
            for (int j = random(8); j > 0; j--) maps[i].put(item(), value());
            sets[i] = madeSet();
            for (int j = random(8); j > 0; j--) sets[i].add(item());
            deques[i] = madeDeque();
            queues[i] = madeQueue();
            vectors[i] = madeVector();
            for (int j = random(5); j > 0; j--) stacks[i].push(item());
        }
        quiet = false;
        int[] failures = new int[sums.length];
        for (int i = 1; i <= count; i++) {
            method = random(TOTAL);
            if (method == watch || watch == 100) System.out.println("operation " + i + " " + method);
            int at = busyAt = random(8);
            try {
                if (method < SET_START) mapOp(at);
                else if (method < DEQUE_START) setOp(at);
                else if (method < QUEUE_START) dequeOp(at);
                else if (method < VECTOR_START) queueOp(at);
                else if (method < STACK_START) vectorOp(at);
                else stackOp(at);
            } catch (RuntimeException e) {
                failures[method]++;
                add(fail(e));
            }
            orderFor(at);
            if (method < SET_START) {
                if (maps[at].size() > 240) maps[at] = basicMap(random(6));
            } else if (method < DEQUE_START) {
                if (sets[at].size() > 240) sets[at] = new LinkedHashSet<>();
            } else if (method < QUEUE_START) {
                if (deques[at].size() > 300) deques[at] = new ArrayDeque<>();
            } else if (method < VECTOR_START) {
                if (queues[at].size() > 300) queues[at] = new PriorityQueue<>(qComparator(random(4)));
            } else if (method < STACK_START) {
                if (vectors[at].size() > 300) vectors[at] = new Vector<>();
            } else {
                if (stacks[at].size() > 300) stacks[at] = new Stack<>();
            }
            if (i % 50000 == 0 || i == count) {
                System.out.println("after " + i);
                for (int j = 0; j < sums.length; j++)
                    if (sums[j] != 0) System.out.println(j + " " + sums[j] + " " + failures[j]);
            }
        }
    }

    static LinkedHashMap<Item, Object> madeMapKind(int i) {
        switch (i % 6) {
            case 0: return new LinkedHashMap<>();
            case 1: return new LinkedHashMap<>(random(60));
            case 2: return new LinkedHashMap<>(random(40), 0.5f + random(10) / 10f, true);
            case 3: return eldest(false, random(4), 3 + random(6));
            case 4: return eldest(true, random(4), 3 + random(6));
            default: return new LinkedHashMap<>(random(60), 0.75f, random(2) == 0);
        }
    }
}
