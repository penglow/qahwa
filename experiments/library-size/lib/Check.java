package lib;

import java.util.*;
import java.util.function.Supplier;

/** Random comparison with the real JDK. */
public class Check {
    static long checks;

    static void same(Object a, Object b) {
        checks++;
        if (!Objects.equals(a, b)) throw new AssertionError(a + " != " + b);
    }

    static Object run(Supplier<Object> s) {
        try {
            return s.get();
        } catch (RuntimeException e) {
            return e.getClass();
        }
    }

    public static void main(String[] args) {
        Random r = new Random(1);
        for (int round = 0; round < 300; round++) {
            Text t = new Text();
            StringBuilder s = new StringBuilder();
            for (int k = 0; k < 200; k++) {
                int a = r.nextInt(s.length() + 3) - 1, b = r.nextInt(s.length() + 3) - 1, v = r.nextInt() >> r.nextInt(32);
                String x = r.nextInt(20) == 0 ? "a\ud83d\ude00b" : Integer.toString(v, 36);
                char c = (char) ('a' + r.nextInt(5));
                int op = r.nextInt(14);
                if (op == 12 && r.nextInt(3) > 0) op = 0;
                final int o = op;
                Supplier<Object> f = () -> switch (o) {
                    case 0 -> t.append(x); case 1 -> t.append(v); case 2 -> t.append((long) v * v * v);
                    case 3 -> t.append(c); case 4 -> t.append(v > 0); case 5 -> t.insert(a, x);
                    case 6 -> t.insert(a, c); case 7 -> t.delete(a, b); case 8 -> t.deleteCharAt(a);
                    case 9 -> t.replace(a, b, x); case 10 -> { t.setCharAt(a, c); yield 1; }
                    case 11 -> t.reverse(); case 12 -> { t.setLength(a); yield 1; }
                    default -> t.charAt(a) + "," + t.indexOf("" + c, b); };
                Supplier<Object> g = () -> switch (o) {
                    case 0 -> s.append(x); case 1 -> s.append(v); case 2 -> s.append((long) v * v * v);
                    case 3 -> s.append(c); case 4 -> s.append(v > 0); case 5 -> s.insert(a, x);
                    case 6 -> s.insert(a, c); case 7 -> s.delete(a, b); case 8 -> s.deleteCharAt(a);
                    case 9 -> s.replace(a, b, x); case 10 -> { s.setCharAt(a, c); yield 1; }
                    case 11 -> s.reverse(); case 12 -> { s.setLength(a); yield 1; }
                    default -> s.charAt(a) + "," + s.indexOf("" + c, b); };
                Object p = run(f), q = run(g);
                if (p instanceof Class || q instanceof Class) same(p, q);
                same(t.toString(), s.toString());
                same(run(() -> t.substring(a, b)), run(() -> s.substring(a, b)));
                int radix = 2 + r.nextInt(35);
                same(Numbers.toString(v, radix), Integer.toString(v, radix));
                same(Numbers.toHexString(v), Integer.toHexString(v));
                same(Numbers.toBinaryString(v), Integer.toBinaryString(v));
                same(Numbers.toString((long) v << 32 | k), Long.toString((long) v << 32 | k));
                same(Numbers.bitCount(v), Integer.bitCount(v));
                String num = r.nextInt(4) == 0 ? Long.toString(r.nextLong() >> r.nextInt(64)) : Integer.toString(v, radix);
                same(run(() -> Numbers.parseInt(num, radix)), run(() -> Integer.parseInt(num, radix)));
            }
            Items<Object> l = new Items<>();
            ArrayList<Object> m = new ArrayList<>();
            Table<Object, Object> h = new Table<>();
            HashMap<Object, Object> j = new HashMap<>();
            for (int k = 0; k < 200; k++) {
                int i = r.nextInt(m.size() + 3) - 1;
                Object e = r.nextInt(9) == 0 ? null : (Object) (r.nextInt(300) * 7919);
                switch (r.nextInt(8)) {
                    case 0, 1 -> same(l.add(e), m.add(e));
                    case 2 -> same(run(() -> { l.add(i, e); return 0; }), run(() -> { m.add(i, e); return 0; }));
                    case 3 -> same(run(() -> l.remove(i)), run(() -> m.remove(i)));
                    case 4 -> same(l.remove(e), m.remove(e));
                    case 5 -> same(run(() -> l.set(i, e)), run(() -> m.set(i, e)));
                    case 6 -> same(l.addAll(List.of(i, 5)), m.addAll(List.of(i, 5)));
                    default -> { Iterator<Object> x = l.iterator(), y = m.iterator();
                        while (y.hasNext()) { same(x.next(), y.next()); if (r.nextInt(9) == 0) { x.remove(); y.remove(); } }
                        same(x.hasNext(), false); }
                }
                same(l.toString(), m.toString());
                same(l.hashCode(), m.hashCode());
                same(l.indexOf(e), m.indexOf(e));
                Object key = r.nextInt(3) == 0 ? "k" + r.nextInt(99) : e;
                switch (r.nextInt(6)) {
                    case 0, 1, 2 -> same(h.put(key, k), j.put(key, k));
                    case 3 -> same(h.putIfAbsent(key, k), j.putIfAbsent(key, k));
                    case 4 -> same(h.remove(key), j.remove(key));
                    default -> same(h.getOrDefault(key, 1), j.getOrDefault(key, 1));
                }
                Iterator<Object> x = h.keys(), y = j.keySet().iterator();
                while (y.hasNext()) { same(x.next(), y.next()); if (r.nextInt(99) == 0) { x.remove(); y.remove(); } }
                same(x.hasNext(), false);
                same(h.size(), j.size());
                same(h.get(key), j.get(key));
            }
        }
        System.out.println("JDK comparison passed: " + checks + " checks");
    }
}
