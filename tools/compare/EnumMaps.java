import java.util.*;
import java.util.function.*;

/**
 * Random operations on enum maps and sets with 3, 64 and 70 constants, and on their views and iterators. Order and
 * exceptions count. Prints a sum for each method after every block. Arguments: the seed, the count of operations,
 * and the number of a method to see what it did; 100 shows all.
 */
@SuppressWarnings({ "unchecked", "rawtypes" })
class EnumMaps {
    enum Small { A, B, C }
    enum SixtyFour {
        C00,C01,C02,C03,C04,C05,C06,C07,C08,C09,C10,C11,C12,C13,C14,C15,
        C16,C17,C18,C19,C20,C21,C22,C23,C24,C25,C26,C27,C28,C29,C30,C31,
        C32,C33,C34,C35,C36,C37,C38,C39,C40,C41,C42,C43,C44,C45,C46,C47,
        C48,C49,C50,C51,C52,C53,C54,C55,C56,C57,C58,C59,C60,C61,C62,C63
    }
    enum Seventy {
        C00,C01,C02,C03,C04,C05,C06,C07,C08,C09,C10,C11,C12,C13,C14,C15,
        C16,C17,C18,C19,C20,C21,C22,C23,C24,C25,C26,C27,C28,C29,C30,C31,
        C32,C33,C34,C35,C36,C37,C38,C39,C40,C41,C42,C43,C44,C45,C46,C47,
        C48,C49,C50,C51,C52,C53,C54,C55,C56,C57,C58,C59,C60,C61,C62,C63,
        C64,C65,C66,C67,C68,C69
    }
    static final Enum[][] UNIV = { Small.values(), SixtyFour.values(), Seventy.values() };
    static final Class[] TYPES = { Small.class, SixtyFour.class, Seventy.class };

    static long state;
    static long[] sums = new long[100];
    static int watch = -1, method;
    static EnumMap[] maps = new EnumMap[6];
    static EnumSet[] sets = new EnumSet[6];
    static int[] kinds = new int[6];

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
        String s = x instanceof Object[] ? Arrays.toString((Object[]) x) : String.valueOf(x);
        if (method == watch || watch == 100) System.out.println(" -> " + s);
        sums[method] = sums[method] * 31 + s.hashCode();
    }
    static void add(int x) {
        if (method == watch || watch == 100) System.out.println(" -> " + x);
        sums[method] = sums[method] * 31 + x;
    }

    static int kind(int at) {
        return at < 2 ? 0 : at < 4 ? 1 : 2;
    }
    static void reset(int at) {
        kinds[at] = kind(at);
        maps[at] = new EnumMap(TYPES[kinds[at]]);
        sets[at] = EnumSet.noneOf(TYPES[kinds[at]]);
    }
    static Object key(int at) {
        int k = kinds[at];
        int r = random(50);
        if (r == 0) return null;
        if (r == 1) {
            int o = (k + 1 + random(2)) % 3;
            return UNIV[o][random(UNIV[o].length)];
        }
        if (r == 2) return "s" + random(5);
        return UNIV[k][random(UNIV[k].length)];
    }
    static Object value() {
        int r = random(10);
        return r == 0 ? null : r == 1 ? "v" + random(8) : (Object) (random(80) - 20);
    }

    /** A collection to use with bulk operations: an enum set, a list, null, or one of another kind. */
    static Collection<Object> some(int at) {
        int r = random(12);
        if (r == 0) return null;
        if (r < 4) return sets[random(6)];
        if (r < 7) return EnumSet.copyOf((EnumSet) sets[at]);
        List<Object> l = new ArrayList<>();
        for (int i = random(8); i > 0; i--) l.add(random(5) == 0 ? value() : key(at));
        if (r == 11) l.add(null);
        return l;
    }
    static Map<Object, Object> someMap(int at) {
        int r = random(8);
        if (r == 0) return null;
        if (r == 1) return new EnumMap(maps[at]);
        if (r == 2) return new HashMap<>();
        if (r == 3) return new LinkedHashMap<>();
        EnumMap c = new EnumMap(TYPES[kinds[at]]);
        for (int i = random(6); i > 0; i--) {
            Object k = key(at);
            try { c.put(k, value()); } catch (RuntimeException e) { }
        }
        return c;
    }
    static Map.Entry entry(int at) {
        Object k = key(at);
        Object v = random(3) == 0 ? value() : maps[at].get(k);
        return random(2) == 0 ? new AbstractMap.SimpleEntry(k, v) : new AbstractMap.SimpleImmutableEntry(k, v);
    }

    static Object result(Object a, Object b) {
        add(a + "," + b);
        if (random(60) == 0) throw new IllegalStateException("on " + a);
        int r = random(8);
        return r == 0 ? null : r == 1 ? (Object) ("r" + random(10)) : (Object) random(100);
    }
    static void order(EnumMap m) {
        add(m.size());
        if (m.size() < 12 || random(12) == 0) for (Object o : m.entrySet()) add(o);
        if (random(20) == 0) add(m.toString());
    }
    static void order(EnumSet s) {
        add(s.size());
        if (s.size() < 12 || random(12) == 0) for (Object o : s) add(o);
        if (random(20) == 0) add(s.toString());
    }
    static void walk(Iterator it, boolean entries) {
        int drop = random(3) == 0 ? 0 : 1 + random(4);
        for (int i = random(3) == 0 ? random(12) : 1000; i > 0 && it.hasNext(); i--) {
            Object x = it.next();
            add(x);
            if (drop > 0 && random(drop) == 0) it.remove();
            if (random(200) == 0) it.remove();
            if (entries && x instanceof Map.Entry && random(7) == 0) add(((Map.Entry) x).setValue(value()));
        }
        if (random(20) == 0 && it.hasNext()) {
            try { it.next(); } catch (RuntimeException e) { }
        }
    }
    static void views(Collection c, int at) {
        Object x = random(3) == 0 ? value() : random(2) == 0 ? key(at) : entry(at);
        switch (random(14)) {
            case 0 -> add(c.contains(x));
            case 1 -> add(c.remove(x));
            case 2 -> add(c.toArray());
            case 3 -> add(c.toArray(new Object[random(12)]));
            case 4 -> add(c.toString());
            case 5 -> add(c.removeAll(some(at)));
            case 6 -> add(c.retainAll(some(at)));
            case 7 -> add(c.containsAll(some(at)));
            case 8 -> add(c.removeIf(y -> { add(y); return y instanceof Number && ((Number) y).intValue() % 3 == 0; }));
            case 9 -> c.forEach(y -> result(y, null));
            case 10 -> walk(c.iterator(), c instanceof Set && random(2) == 0);
            case 11 -> add(c.isEmpty() + " " + c.size());
            case 12 -> { if (random(6) == 0) c.add(x); }
            default -> { if (random(12) == 0) c.clear(); }
        }
    }

    static void mapOp(int at) {
        EnumMap m = maps[at];
        Object k = key(at);
        Object v = value();
        BiFunction f = random(40) == 0 ? null : EnumMaps::result;
        switch (method) {
            case 0, 1, 2 -> add(m.put(k, v));
            case 3 -> add(m.get(k));
            case 4 -> add(m.remove(k));
            case 5 -> add(m.containsKey(k));
            case 6 -> add(m.containsValue(v));
            case 7 -> add(m.getOrDefault(k, 99));
            case 8 -> add(m.putIfAbsent(k, v));
            case 9 -> add(m.replace(k, v));
            case 10 -> add(m.replace(k, random(2) == 0 ? v : m.get(k), v));
            case 11 -> add(m.remove(k, random(2) == 0 ? v : m.get(k)));
            case 12 -> add(m.computeIfAbsent(k, x -> result(x, null)));
            case 13 -> add(m.computeIfPresent(k, f));
            case 14 -> add(m.compute(k, f));
            case 15 -> add(m.merge(k, v, f));
            case 16 -> m.replaceAll(f == null ? null : (x, y) -> result(y, x));
            case 17 -> m.forEach(f == null ? null : (x, y) -> result(x, y));
            case 18 -> add(m.size() + " " + m.isEmpty());
            case 19 -> add(m.toString());
            case 20 -> add(m.equals(random(3) == 0 ? new EnumMap(m) : maps[random(6)]));
            case 21 -> add(m.hashCode() == new EnumMap(m).hashCode());
            case 22 -> {
                EnumMap c = (EnumMap) m.clone();
                c.put(UNIV[kinds[at]][random(UNIV[kinds[at]].length)], value());
                c.remove(UNIV[kinds[at]][random(UNIV[kinds[at]].length)]);
                add(m.size() + " " + c.size() + " " + m.equals(c) + " " + (m != c));
            }
            case 23 -> views(m.keySet(), at);
            case 24 -> views(m.values(), at);
            case 25 -> views((Collection) (Collection<?>) m.entrySet(), at);
            case 26 -> walk(m.keySet().iterator(), false);
            case 27 -> walk(m.values().iterator(), false);
            case 28 -> walk(m.entrySet().iterator(), true);
            case 29 -> {
                Map.Entry e = entry(at);
                add(e + " " + e.equals(entry(at)) + " " + m.entrySet().contains(e));
                add(m.entrySet().remove(e));
            }
            case 30 -> {
                Iterator<Map.Entry> it = m.entrySet().iterator();
                if (it.hasNext()) {
                    Map.Entry e = it.next();
                    Object old = e.getValue();
                    m.put(e.getKey(), "live");
                    add(e.getValue());
                    add(e.setValue(old));
                    add(e);
                }
            }
            case 31 -> {
                Map src = someMap(at);
                try { m.putAll(src); } catch (RuntimeException e) { add(e.getClass().getName()); }
            }
            case 32 -> {
                Map src = someMap(at);
                if (src instanceof EnumMap) add(m.equals(src));
                else add(m.equals(new EnumMap(m)));
            }
            case 33 -> {
                if (random(30) == 0) {
                    EnumMap c = new EnumMap(m);
                    add(c.size() + " " + c.equals(m) + " " + c.entrySet().stream().count());
                } else add(m.size());
            }
            case 34 -> {
                if (random(40) == 0) {
                    try { new EnumMap(new HashMap()); } catch (RuntimeException e) { add(e.getClass().getName() + ":" + e.getMessage()); }
                }
                add(m.compute(k, (x, y) -> y == null ? v : null));
            }
            case 35 -> {
                Map raw = m;
                if (random(3) == 0) add(raw.put(k, v));
                else if (random(2) == 0) add(raw.remove(k));
                else add(raw.get(k));
            }
            case 36 -> {
                Map src = new LinkedHashMap();
                for (int i = random(4); i > 0; i--) {
                    Object o = random(6) == 0 ? key((at + 1) % 6) : UNIV[kinds[at]][random(UNIV[kinds[at]].length)];
                    src.put(o, value());
                }
                try { add(new EnumMap(src).toString()); } catch (RuntimeException e) { add(e.getClass().getName()); }
            }
            case 37 -> {
                if (random(10) == 0) m.clear();
                add(m.size());
            }
            default -> {
                int kk = random(3);
                kinds[at] = kk;
                maps[at] = new EnumMap(TYPES[kk]);
                add(kk);
            }
        }
        order(m);
    }

    static void setOp(int at) {
        EnumSet s = sets[at];
        Object k = key(at);
        switch (method) {
            case 50 -> add(s.add(k));
            case 51 -> add(s.remove(k));
            case 52 -> add(s.contains(k));
            case 53 -> add(s.isEmpty() + " " + s.size());
            case 54 -> add(s.toString());
            case 55 -> add(s.toArray());
            case 56 -> {
                Collection c = some(at);
                try { add(s.addAll(c)); } catch (RuntimeException e) { add(e.getClass().getName()); }
            }
            case 57 -> {
                Collection c = some(at);
                try { add(s.removeAll(c)); } catch (RuntimeException e) { add(e.getClass().getName()); }
            }
            case 58 -> {
                Collection c = some(at);
                try { add(s.retainAll(c)); } catch (RuntimeException e) { add(e.getClass().getName()); }
            }
            case 59 -> {
                Collection c = some(at);
                try { add(s.containsAll(c)); } catch (RuntimeException e) { add(e.getClass().getName()); }
            }
            case 60 -> s.clear();
            case 61 -> walk(s.iterator(), false);
            case 62 -> add(s.removeIf(x -> ((Enum) x).ordinal() % 3 == 0));
            case 63 -> {
                EnumSet c = (EnumSet) s.clone();
                c.add(UNIV[kinds[at]][random(UNIV[kinds[at]].length)]);
                c.remove(UNIV[kinds[at]][random(UNIV[kinds[at]].length)]);
                add(s.size() + " " + c.size() + " " + s.equals(c) + " " + (s != c));
            }
            case 64 -> add(s.equals(random(3) == 0 ? EnumSet.copyOf(s) : sets[random(6)]));
            case 65 -> {
                int r = random(10);
                Class t = TYPES[kinds[at]];
                try {
                    EnumSet c;
                    if (r == 0) c = EnumSet.noneOf(t);
                    else if (r == 1) c = EnumSet.allOf(t);
                    else if (r == 2) c = EnumSet.complementOf(s);
                    else if (r == 3) c = EnumSet.copyOf(s);
                    else if (r == 4) c = EnumSet.copyOf((Collection) some(at));
                    else if (r == 5) {
                        Enum[] u = UNIV[kinds[at]];
                        Object a = random(8) == 0 ? null : u[random(u.length)];
                        Object b = random(8) == 0 ? null : u[random(u.length)];
                        c = EnumSet.range((Enum) a, (Enum) b);
                    } else {
                        Enum[] u = UNIV[kinds[at]];
                        Enum[] args = new Enum[2 + random(5)];
                        for (int i = 0; i < args.length; i++) args[i] = random(12) == 0 ? null : u[random(u.length)];
                        c = EnumSet.of(args[0], args[1]);
                        for (int i = 2; i < args.length; i++) c.add(args[i]);
                    }
                    add(c);
                } catch (RuntimeException e) {
                    add(e.getClass().getName() + ":" + e.getMessage());
                }
            }
            case 66 -> {
                Enum[] u = UNIV[kinds[at]];
                Enum[] args = new Enum[1 + random(5)];
                for (int i = 0; i < args.length; i++) args[i] = random(8) == 0 ? null : u[random(u.length)];
                try {
                    EnumSet c;
                    if (args.length == 1) c = EnumSet.of(args[0]);
                    else if (args.length == 2) c = EnumSet.of(args[0], args[1]);
                    else if (args.length == 3) c = EnumSet.of(args[0], args[1], args[2]);
                    else if (args.length == 4) c = EnumSet.of(args[0], args[1], args[2], args[3]);
                    else c = EnumSet.of(args[0], args[1], args[2], args[3], args[4]);
                    add(c);
                } catch (RuntimeException e) { add(e.getClass().getName() + ":" + e.getMessage()); }
            }
            case 67 -> {
                Set raw = s;
                Object x = k;
                if (random(3) == 0) add(raw.add(x));
                else if (random(2) == 0) add(raw.remove(x));
                else add(raw.contains(x));
            }
            case 68 -> {
                if (random(8) == 0) {
                    Class t = TYPES[random(3)];
                    sets[at] = random(2) == 0 ? EnumSet.allOf(t) : EnumSet.noneOf(t);
                    kinds[at] = t == Small.class ? 0 : t == SixtyFour.class ? 1 : 2;
                }
                add(sets[at].size());
            }
            case 69 -> {
                if (random(25) == 0) {
                    EnumSet c = (EnumSet) sets[at].clone();
                    long total = c.stream().mapToLong(x -> ((Enum) x).ordinal()).sum();
                    add(c.size() + " " + total + " " + (sets[at].hashCode() == sets[at].clone().hashCode()));
                }
                add(sets[at].size());
            }
            default -> {
                int kk = random(3);
                kinds[at] = kk;
                sets[at] = EnumSet.noneOf(TYPES[kk]);
                add(kk);
            }
        }
        order(sets[at]);
    }

    public static void main(String[] args) {
        state = Long.parseLong(args[0]);
        int count = Integer.parseInt(args[1]);
        if (args.length > 2) watch = Integer.parseInt(args[2]);
        for (int i = 0; i < 6; i++) reset(i);
        int[] failures = new int[sums.length];
        for (int i = 1; i <= count; i++) {
            int r = random(100);
            if (r < 44) method = random(38);
            else if (r < 88) method = 50 + random(20);
            else if (r < 95) method = random(2) == 0 ? 0 : 50;
            else method = random(2) == 0 ? 19 : 54;
            if (method == watch || watch == 100) System.out.println("operation " + i + " " + method);
            int at = busy = random(6);
            try {
                if (method < 50) mapOp(at);
                else setOp(at);
            } catch (RuntimeException e) {
                failures[method]++;
                add(e instanceof NullPointerException || e instanceof ArrayStoreException ? e.getClass().getName() : e.getClass().getName() + ":" + e.getMessage());
            }
            if (maps[at].size() > 200) maps[at].clear();
            if (i % 50000 == 0 || i == count) {
                System.out.println("after " + i);
                for (int j = 0; j < sums.length; j++) if (sums[j] != 0) System.out.println(j + " " + sums[j] + " " + failures[j]);
            }
        }
    }
    static int busy;
}
