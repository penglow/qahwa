import java.util.*;
import java.util.function.*;

/**
 * Random operations on maps and sets of all kinds, and on their views, iterators and entries. The order counts after
 * every operation, also with many keys that have the same hash. Some functions fail or change the map.
 * Prints a sum for each method after every block. Arguments: the seed, the count of operations, and the number of a
 * method, to see what it did; 100 shows all.
 */
@SuppressWarnings("unchecked")
class Maps {
    static long state;
    static long[] sums = new long[100];
    static int watch = -1, method;

    static long random() {
        long z = state += 0x9E3779B97F4A7C15L;
        z = (z ^ z >>> 30) * 0xBF58476D1CE4E5B9L;
        z = (z ^ z >>> 27) * 0x94D049BB133111EBL;
        return z ^ z >>> 31;
    }

    static int random(int n) {
        return (int) ((random() >>> 33) % n);
    }

    /** Sets and maps of the JDK that cannot change have another order in each run, so what they do in between does not count. */
    static boolean quiet;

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

    /** Many of these have the same hash. In crowded buckets keys are found in another way, so calls do not count there. */
    static class Key implements Comparable<Key> {
        final int id, hash;

        Key(int id, int hash) {
            this.id = id;
            this.hash = hash;
        }

        public int hashCode() {
            return hash;
        }

        public boolean equals(Object o) {
            return o instanceof Key && ((Key) o).id == id && ((Key) o).hash == hash;
        }

        public int compareTo(Key o) {
            return hash != o.hash ? Integer.compare(hash, o.hash) : Integer.compare(id, o.id);
        }

        public String toString() {
            return id + ":" + hash;
        }
    }

    /** Few of these are in one bucket, and every question that a map asks them counts. */
    static class Asked implements Comparable<Asked> {
        final int id;

        Asked(int id) {
            this.id = id;
        }

        // Only trees need it: without it their order differs between two runs of the JDK.
        public int compareTo(Asked o) {
            return Integer.compare(id, o.id);
        }

        public int hashCode() {
            add(id);
            return id / 3 * 17 + 1000003;
        }

        public boolean equals(Object o) {
            int other = o instanceof Asked ? ((Asked) o).id : -1;
            add(id * 1000 + other);
            // One value is not even equal to itself, but maps look for the same object first.
            return other == id && (id != 13 || o != this);
        }

        public String toString() {
            return "a" + id;
        }
    }

    /** A map with only what `AbstractMap` asks for. */
    static class Own extends AbstractMap<Object, Object> {
        final ArrayList<Map.Entry<Object, Object>> in = new ArrayList<>();

        public Set<Map.Entry<Object, Object>> entrySet() {
            return new AbstractSet<>() {
                public int size() {
                    return in.size();
                }

                public Iterator<Map.Entry<Object, Object>> iterator() {
                    return in.iterator();
                }
            };
        }

        public Object put(Object k, Object v) {
            for (Map.Entry<Object, Object> e : in) if (Objects.equals(k, e.getKey())) return e.setValue(v);
            in.add(new AbstractMap.SimpleEntry<>(k, v));
            return null;
        }
    }

    static Map<Object, Object>[] maps = new Map[8];
    static Set<Object>[] sets = new Set[8];
    /** What the keys of a map are, and how many there can be. */
    static int[] kinds = new int[8], counts = new int[8], hashes = new int[8], steps = new int[8];

    static Object key(int at) {
        int n = counts[at];
        if (random(30) == 0) return null;
        return switch (kinds[at]) {
            case 0 -> random(n) - n / 4;
            case 1 -> "k" + random(n);
            case 2 -> new Asked(random(Math.min(n, 60)));
            case 3 -> random(n) * 0x10001L;
            case 4 -> (char) ('a' + random(26));
            case 5 -> random(n) / 4.0;
            default -> new Key(random(n), random(hashes[at]) * steps[at] + (random(8) == 0 ? random(100) : 0));
        };
    }

    static Object value() {
        int n = random(12);
        return n == 0 ? null : n < 4 ? new Asked(random(20)) : (Object) random(50);
    }

    static void kind(int at) {
        kinds[at] = random(9);
        counts[at] = 1 + random(random(3) == 0 ? 400 : 30);
        hashes[at] = 1 + random(random(12) + 1);
        steps[at] = 16 << random(6);
    }

    static Map<Object, Object> made(int at) {
        return switch (random(12)) {
            case 0 -> new HashMap<>(random(200));
            case 1 -> new HashMap<>(random(40), 0.1f + random(30) / 10f);
            case 2 -> new HashMap<>(maps[random(8)]);
            case 3 -> HashMap.newHashMap(random(100));
            case 4 -> new Own();
            case 5 -> Collections.unmodifiableMap(maps[at]);
            case 6 -> new HashMap<>() {
                public Object put(Object k, Object v) {
                    add("put");
                    return super.put(k, v);
                }
            };
            case 7 -> maps[at] instanceof HashMap && maps[at].getClass() == new HashMap<Object, Object>().getClass() ? (Map<Object, Object>) ((HashMap<Object, Object>) maps[at]).clone() : new HashMap<>();
            case 8 -> random(8) > 0 ? new HashMap<>() : random(2) == 0 ? Map.of() : Collections.emptyMap();
            case 9 -> random(4) > 0 ? new HashMap<>() : random(2) == 0 ? Map.of(1, random(3)) : Collections.singletonMap(key(at), value());
            default -> new HashMap<>();
        };
    }

    static Set<Object> madeSet(int at) {
        return switch (random(12)) {
            case 0 -> new HashSet<>(random(200));
            case 1 -> new HashSet<>(random(40), 0.1f + random(30) / 10f);
            case 2 -> new HashSet<>(some(at));
            case 3 -> HashSet.newHashSet(random(100));
            case 4 -> Collections.unmodifiableSet(sets[at]);
            case 5 -> sets[at] instanceof HashSet ? (Set<Object>) ((HashSet<Object>) sets[at]).clone() : new HashSet<>();
            case 6 -> maps[at].keySet();
            case 7 -> random(4) > 0 ? new HashSet<>() : random(2) == 0 ? Set.of() : Collections.emptySet();
            case 8 -> random(4) > 0 ? new HashSet<>() : random(2) == 0 ? Set.of(random(3)) : Collections.singleton(key(at));
            case 9 -> Collections.unmodifiableMap(maps[at]).keySet();
            default -> new HashSet<>();
        };
    }

    /** Some keys in a list or a set. */
    static Collection<Object> some(int at) {
        if (random(4) == 0) return sets[random(8)];
        Collection<Object> c = random(2) == 0 ? new ArrayList<>() : new HashSet<>();
        for (int i = random(random(4) == 0 ? 60 : 6); i > 0; i--) c.add(key(at));
        return c;
    }

    static Map.Entry<Object, Object> entry(int at) {
        Object k = key(at), v = random(3) == 0 ? value() : maps[at].get(k);
        if (k != null && v != null && random(3) == 0) return Map.entry(k, v);
        return random(2) == 0 ? new AbstractMap.SimpleEntry<>(k, v) : new AbstractMap.SimpleImmutableEntry<>(k, v);
    }

    /** The map for which a function runs. */
    static int busy;

    static Object result(Object a, Object b) {
        add(a + "," + b);
        switch (random(40)) {
            case 0 -> throw new IllegalStateException("on " + a);
            case 1 -> maps[busy].put(key(busy), 1);
            case 2 -> maps[busy].remove(key(busy));
            default -> { }
        }
        return random(4) == 0 ? null : (Object) random(50);
    }

    static void order(Map<Object, Object> m) {
        add(m.size());
        if (m.size() < 50 || random(8) == 0) for (Map.Entry<Object, Object> e : m.entrySet()) add(e.toString());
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
            if (x instanceof Map.Entry && random(9) == 0) add(((Map.Entry<Object, Object>) x).setValue(random(30)));
        }
        if (random(9) == 0) it.forEachRemaining(x -> add(String.valueOf(x)));
        if (random(50) == 0) it.next();
    }

    static void views(int at, Collection<Object> c) {
        Object x = random(3) == 0 ? value() : random(2) == 0 ? key(at) : entry(at);
        switch (random(14)) {
            case 0 -> add(c.contains(x));
            case 1 -> add(c.remove(x));
            case 2 -> add(c.toArray());
            case 3 -> add(c.toArray(new Object[random(20)]));
            case 4 -> add(c.toString());
            case 5 -> add(c.removeAll(some(at)));
            case 6 -> add(c.retainAll(some(at)));
            case 7 -> add(c.containsAll(some(at)));
            case 8 -> add(c.removeIf(y -> { add(String.valueOf(y)); return random(5) == 0; }));
            case 9 -> c.forEach(y -> result(y, null));
            case 10 -> walk(c.iterator());
            case 11 -> add(c.isEmpty() + " " + c.size());
            case 12 -> add(random(2) == 0 ? c.toArray(new String[0]) : c.toArray(Object[]::new));
            default -> { if (random(5) == 0) c.add(x); else if (random(20) == 0) c.clear(); }
        }
    }

    static void maps(int at) {
        Map<Object, Object> m = maps[at];
        Object k = key(at);
        BiFunction<Object, Object, Object> f = random(60) == 0 ? null : Maps::result;
        switch (method) {
            case 0, 1, 2 -> add(m.put(k, value()));
            case 3 -> add(m.putIfAbsent(k, value()));
            case 4 -> add(m.computeIfAbsent(k, f == null ? null : x -> result(x, null)));
            case 5 -> add(m.computeIfPresent(k, f));
            case 6 -> add(m.compute(k, f));
            case 7 -> add(m.merge(k, value(), f));
            case 8, 9 -> add(m.remove(k));
            case 10 -> add(m.remove(k, random(2) == 0 ? value() : m.get(k)));
            case 11 -> add(m.get(k));
            case 12 -> add(m.getOrDefault(k, 99));
            case 13 -> add(m.containsKey(k));
            case 14 -> add(m.containsValue(value()));
            case 15 -> add(m.replace(k, value()));
            case 16 -> add(m.replace(k, random(2) == 0 ? value() : m.get(k), value()));
            case 17 -> m.replaceAll(f);
            case 18 -> m.forEach(f == null ? null : (x, y) -> result(x, y));
            case 19 -> { if (random(4) == 0) m.putAll(maps[random(8)]); }
            case 20 -> { if (random(20) == 0) m.clear(); }
            case 21 -> add(m.equals(random(3) == 0 ? new HashMap<>(m) : maps[random(8)]));
            case 22 -> { if (kinds[at] < 9) add(m.hashCode()); }
            case 23 -> add(m.toString());
            case 24 -> views(at, m.keySet());
            case 25 -> views(at, m.values());
            case 26 -> views(at, (Collection<Object>) (Collection<?>) m.entrySet());
            case 27 -> walk(m.keySet().iterator());
            case 28 -> walk(m.entrySet().iterator());
            case 29 -> walk(m.values().iterator());
            case 30 -> {
                Map.Entry<Object, Object> e = entry(at);
                add(e + " " + e.hashCode() + " " + e.equals(entry(at)) + " " + m.entrySet().contains(e));
                add(Map.Entry.copyOf(e).setValue(1));
            }
            case 31 -> add(m.keySet() == m.keySet() && m.values() == m.values());
            case 32 -> {
                List<Map.Entry<Object, Object>> l = new ArrayList<>(m.entrySet());
                l.removeIf(e -> !(e.getKey() instanceof Integer && e.getValue() instanceof Integer));
                List<Map.Entry<Integer, Integer>> t = (List<Map.Entry<Integer, Integer>>) (List<?>) l;
                t.sort(switch (random(4)) {
                    case 0 -> Map.Entry.comparingByKey();
                    case 1 -> Map.Entry.comparingByValue();
                    case 2 -> Map.Entry.comparingByValue(Comparator.reverseOrder());
                    default -> Map.Entry.<Integer, Integer>comparingByKey(Comparator.reverseOrder()).reversed();
                });
                add(t.toString());
            }
            case 33 -> { kind(at); maps[at] = made(at); }
            case 34 -> { if (random(6) == 0) maps[at] = made(at); }
            case 35 -> {
                quiet = true;
                Map<Object, Object> c = Map.copyOf(m);
                String t = c.size() + " " + c.equals(m) + " " + c.hashCode() + " " + c.getOrDefault(k, 7) + " " + c.containsValue(1) + " " + c.keySet().equals(m.keySet());
                quiet = false;
                add(t);
            }
            default -> {
                quiet = true;
                Map<Object, Object> c = random(3) == 0 ? Map.of(k, 1, key(at), 2) : random(2) == 0 ? Map.of(1, 2, 3, 4, 5, 6) : Map.ofEntries(entry(at), Map.entry("x", 1));
                String t = c.size() + " " + c.get(k) + " " + c.equals(new HashMap<>(c));
                quiet = false;
                add(t);
            }
        }
        order(maps[at]);
    }

    static void sets(int at) {
        Set<Object> s = sets[at];
        Object k = key(at);
        switch (method) {
            case 50, 51 -> add(s.add(k));
            case 52 -> add(s.remove(k));
            case 53 -> add(s.contains(k));
            case 54 -> add(s.addAll(some(at)));
            case 55 -> views(at, s);
            case 56 -> walk(s.iterator());
            case 57 -> add(s.equals(random(3) == 0 ? new HashSet<>(s) : sets[random(8)]));
            case 58 -> add(s.hashCode());
            case 59 -> { kind(at); sets[at] = madeSet(at); }
            case 60 -> { if (random(4) == 0) sets[at] = madeSet(at); }
            case 61 -> {
                quiet = true;
                Set<Object> c = random(2) == 0 ? Set.copyOf(s) : (Set<Object>) (Set<?>) Set.of(s.toArray());
                String t = c.size() + " " + c.equals(s) + " " + c.hashCode() + " " + c.contains(k) + " " + c.containsAll(s);
                quiet = false;
                add(t);
            }
            case 62 -> { if (random(9) == 0) s.clear(); }
            default -> {
                quiet = true;
                Set<Object> c = random(3) == 0 ? Set.of(k, key(at)) : Set.of(1, 2, 3, k, "x");
                String t = c.size() + " " + c.contains(k) + " " + c.equals(new HashSet<>(c));
                quiet = false;
                add(t);
            }
        }
        order(sets[at]);
    }

    public static void main(String[] args) {
        state = Long.parseLong(args[0]);
        int count = Integer.parseInt(args[1]);
        if (args.length > 2) watch = Integer.parseInt(args[2]);
        for (int i = 0; i < 8; i++) {
            kind(i);
            maps[i] = new HashMap<>();
            sets[i] = new HashSet<>();
        }
        int[] failures = new int[sums.length];
        for (int i = 1; i <= count; i++) {
            method = random(3) > 0 ? random(37) : 50 + random(14);
            if (method == watch || watch == 100) System.out.println("operation " + i + " " + method);
            int at = busy = random(8);
            try {
                if (method < 50) maps(at);
                else sets(at);
            } catch (RuntimeException e) {
                quiet = false;
                failures[method]++;
                // The messages for null in the JDK's own code have names of its variables, and compiled code of the JVM leaves out others.
                add(e instanceof NullPointerException || e instanceof ArrayStoreException ? e.getClass().getName() : e.toString());
                order(maps[at]);
                order(sets[at]);
            }
            if (maps[at].size() > 700) maps[at] = new HashMap<>();
            if (i % 50000 == 0 || i == count) {
                System.out.println("after " + i);
                for (int j = 0; j < sums.length; j++) if (sums[j] != 0) System.out.println(j + " " + sums[j] + " " + failures[j]);
            }
        }
    }
}
