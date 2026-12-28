import java.util.*;
import java.util.function.*;

/**
 * Random calls of the methods of the library that take a function, and of the methods that the interfaces of
 * `java.util.function` have. Every call of a function counts with its arguments, so that the order has to be the same.
 * Some functions fail or change the list. Prints a sum for each method after every block.
 * Arguments: the seed, the count of operations, and the number of a method, to see what it did.
 */
@SuppressWarnings("unchecked")
class Functions {
    static long state;
    static long[] sums = new long[60];
    static int watch = -1;
    static int method;
    static int calls;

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
        String s = x instanceof Object[] ? x.getClass().getName() + Arrays.toString((Object[]) x) : String.valueOf(x);
        if (method == watch) System.out.println(" -> " + s);
        sums[method] = sums[method] * 31 + s.hashCode();
    }

    /** A function was called with these values. Sometimes it fails, or changes the list it works on. */
    static List<Integer> busy;
    static int failAt, changeAt;

    static void called(Object... xs) {
        calls++;
        add("call " + Arrays.toString(xs));
        if (calls == failAt) throw new IllegalStateException("call " + calls);
        if (calls == changeAt && busy != null) {
            if (random(2) == 0) busy.add(77);
            else if (!busy.isEmpty()) busy.remove(random(busy.size()));
        }
    }

    static class Own<E> extends AbstractList<E> {
        final ArrayList<E> in = new ArrayList<>();
        public int size() { return in.size(); }
        public E get(int i) { return in.get(i); }
        public E set(int i, E x) { return in.set(i, x); }
        public void add(int i, E x) { in.add(i, x); modCount++; }
        public E remove(int i) { modCount++; return in.remove(i); }
    }

    static class Chain<E> extends AbstractSequentialList<E> {
        final LinkedList<E> in = new LinkedList<>();
        public int size() { return in.size(); }
        public ListIterator<E> listIterator(int i) { return in.listIterator(i); }
    }

    static class Bag<E> extends AbstractCollection<E> {
        final ArrayList<E> in;
        Bag(Collection<E> c) { in = new ArrayList<>(c); }
        public int size() { return in.size(); }
        public Iterator<E> iterator() { return in.iterator(); }
    }

    static class Count implements Iterable<Integer> {
        final int to;
        Count(int to) { this.to = to; }
        public Iterator<Integer> iterator() {
            return new Iterator<>() {
                int i = 0;
                public boolean hasNext() { return i < to; }
                public Integer next() { return i++; }
            };
        }
    }

    static List<Integer> filled(List<Integer> l, int n) {
        for (int i = 0; i < n; i++) l.add(random(10) == 0 ? null : (Integer) random(300));
        return l;
    }

    static List<Integer> list() {
        int n = random(4) == 0 ? random(40) : random(6);
        busy = null;
        List<Integer> l = switch (random(16)) {
            case 0, 1, 2 -> busy = filled(new ArrayList<>(), n);
            case 3, 4 -> busy = filled(new LinkedList<>(), n);
            case 5 -> busy = filled(new Own<>(), n);
            case 6 -> busy = filled(new Chain<>(), n);
            case 7 -> Arrays.asList(filled(new ArrayList<>(), n).toArray(new Integer[0]));
            case 8 -> List.of(random(9));
            case 9 -> List.of(random(9), random(9));
            case 10 -> List.of(1, 2, random(9), 4);
            case 11 -> List.of();
            case 12 -> Collections.unmodifiableList(filled(random(2) == 0 ? new ArrayList<>() : new LinkedList<>(), n));
            case 13 -> Collections.emptyList();
            case 14 -> Collections.singletonList(random(9));
            default -> Collections.nCopies(random(4), random(9));
        };
        for (int i = random(3); i > 0; i--) {
            int k = random(6);
            if (k == 0) {
                int a = random(l.size() + 1);
                l = l.subList(a, a + random(l.size() - a + 1));
            } else if (k == 1) {
                l = l.reversed();
            }
        }
        return l;
    }

    static Comparator<Integer> order(int depth) {
        Function<Integer, String> name = x -> { called("name", x); return "" + x % 7; };
        Function<Integer, Integer> last = x -> { called("last", x); return x % 10; };
        return switch (random(depth > 2 ? 3 : 17)) {
            case 0 -> Comparator.naturalOrder();
            case 1 -> Comparator.reverseOrder();
            case 2 -> (a, b) -> { called("cmp", a, b); return a / 9 - b / 9; };
            case 3 -> Comparator.comparing(name);
            case 4 -> Comparator.comparing(last, order2(depth + 1));
            case 5 -> Comparator.comparingInt(x -> { called("int", x); return x % 5; });
            case 6 -> Comparator.comparingLong(x -> { called("long", x); return -x % 6; });
            case 7 -> Comparator.comparingDouble(x -> { called("double", x); return x % 4 / 2.0; });
            case 8 -> order(depth + 1).reversed();
            case 9 -> order(depth + 1).thenComparing(order2(depth + 1));
            case 10 -> order(depth + 1).thenComparing(name);
            case 11 -> order(depth + 1).thenComparing(last, order2(depth + 1));
            case 12 -> order(depth + 1).thenComparingInt(x -> { called("thenInt", x); return x % 3; });
            case 13 -> order(depth + 1).thenComparingLong(Integer::longValue);
            case 14 -> order(depth + 1).thenComparingDouble(x -> { called("thenDouble", x); return x % 8; });
            case 15 -> Comparator.nullsFirst(order(depth + 1));
            default -> Comparator.nullsLast(order(depth + 1));
        };
    }

    static Comparator<Object> order2(int depth) {
        Comparator<Integer> o = order(depth);
        return (a, b) -> { called("inner", a, b); return o.compare((Integer) a, (Integer) b); };
    }

    static void lists(int which) {
        List<Integer> l = list();
        add(l);
        switch (which) {
            case 0 -> l.forEach(x -> called("each", x));
            case 1 -> add(l.removeIf(x -> { called("test", x); return x == null || x % 3 == 0; }));
            case 2 -> add(l.removeIf(x -> { called("never", x); return false; }));
            case 3 -> l.replaceAll(x -> { called("new", x); return x == null ? 0 : x + 1; });
            case 4 -> add(l.toArray(n -> { called("array", n); return new Integer[random(3)]; }));
            case 5 -> {
                Iterator<Integer> it = l.iterator();
                for (int i = random(3); i > 0 && it.hasNext(); i--) add(it.next());
                try {
                    it.forEachRemaining(x -> called("rest", x));
                } finally {
                    add(it.hasNext());
                }
                if (random(3) == 0) it.remove();
            }
            case 6 -> {
                ListIterator<Integer> it = l.listIterator(random(l.size() + 1));
                if (random(2) == 0 && it.hasPrevious()) add(it.previous());
                it.forEachRemaining(x -> called("rest", x));
                add(it.nextIndex());
                if (random(3) == 0) it.set(5);
                if (it.hasPrevious()) add(it.previous());
            }
            case 7 -> l.sort(order(0));
            case 8 -> {
                Integer[] a = l.toArray(Integer[]::new);
                Arrays.sort(a, order(0));
                add(a);
            }
            case 9 -> add(Collections.max(l, order(0)));
            case 10 -> add(Collections.min(l, order(0)));
            case 11 -> add(Collections.binarySearch(l, 5, order(0)));
            case 12 -> {
                Bag<Integer> b = new Bag<>(l);
                add(b.removeIf(x -> { called("bag", x); return x != null && x > 100; }));
                b.forEach(x -> called("left", x));
                add(b.toArray(Integer[]::new));
            }
            case 13 -> {
                Collection<Integer> c = Collections.unmodifiableCollection(l);
                c.forEach(x -> called("fixed", x));
                add(c.toArray(Integer[]::new));
                c.removeIf(x -> true);
            }
            case 14 -> {
                l.forEach(null);
            }
            case 15 -> l.removeIf(null);
            case 16 -> l.replaceAll(null);
            case 17 -> l.iterator().forEachRemaining(null);
            case 18 -> l.toArray((IntFunction<Integer[]>) null);
        }
        add(l);
    }

    static <T> void prefix(T[] a, BinaryOperator<T> op) {
        if (random(2) == 0) Arrays.parallelPrefix(a, op);
        else Arrays.parallelPrefix(a, random(a.length + 1), random(a.length + 2), op);
        add(a);
    }

    static void arrays(int which) {
        int n = random(7);
        switch (which) {
            case 0 -> { Integer[] a = new Integer[n]; Arrays.setAll(a, i -> { called("i", i); return i * 3; }); add(a); }
            case 1 -> { int[] a = new int[n]; Arrays.setAll(a, i -> { called("i", i); return i * 5; }); add(Arrays.toString(a)); }
            case 2 -> { long[] a = new long[n]; Arrays.setAll(a, i -> { called("i", i); return i * 7L; }); add(Arrays.toString(a)); }
            case 3 -> { double[] a = new double[n]; Arrays.setAll(a, i -> { called("i", i); return i / 2.0; }); add(Arrays.toString(a)); }
            case 4 -> {
                String[] a = new String[n];
                Arrays.setAll(a, i -> "" + (char) ('a' + i));
                prefix(a, (x, y) -> { called(x, y); return x + y; });
            }
            case 5 -> {
                int[] a = new int[n];
                Arrays.setAll(a, i -> i + 1);
                IntBinaryOperator op = (x, y) -> { called(x, y); return x * y + 1; };
                if (random(2) == 0) Arrays.parallelPrefix(a, op);
                else Arrays.parallelPrefix(a, random(n + 1), random(n + 2), op);
                add(Arrays.toString(a));
            }
            case 6 -> {
                long[] a = new long[n];
                Arrays.setAll(a, i -> i + 1);
                LongBinaryOperator op = (x, y) -> { called(x, y); return x * y + 1; };
                if (random(2) == 0) Arrays.parallelPrefix(a, op);
                else Arrays.parallelPrefix(a, random(n + 1), random(n + 2), op);
                add(Arrays.toString(a));
            }
            case 7 -> {
                double[] a = new double[n];
                Arrays.setAll(a, i -> i + 1);
                DoubleBinaryOperator op = (x, y) -> { called(x, y); return x / y + 1; };
                if (random(2) == 0) Arrays.parallelPrefix(a, op);
                else Arrays.parallelPrefix(a, random(n + 1), random(n + 2), op);
                add(Arrays.toString(a));
            }
            case 8 -> {
                String s = random(2) == 0 ? null : "s";
                add(Objects.requireNonNullElseGet(s, random(5) == 0 ? null : () -> { called(); return random(3) == 0 ? null : "other"; }));
            }
            case 9 -> {
                String s = random(2) == 0 ? null : "s";
                add(Objects.requireNonNull(s, random(5) == 0 ? null : () -> { called(); return random(3) == 0 ? null : "message"; }));
            }
            case 10 -> {
                Iterable<Integer> c = new Count(n);
                c.forEach(x -> called("own", x));
                Iterator<Integer> it = c.iterator();
                it.forEachRemaining(x -> called("own rest", x));
                it.forEachRemaining(null);
            }
        }
    }

    static Predicate<Integer> test(String s) {
        return random(12) == 0 ? null : x -> { called(s, x); return (x & s.length()) == 0; };
    }

    static Function<Object, Object> f(String s) {
        return random(12) == 0 ? null : x -> { called(s, x); return s + x; };
    }

    static void functions(int which) {
        int v = random(16);
        switch (which) {
            case 0 -> add(f("a").andThen(f("b")).apply(v));
            case 1 -> add(f("a").compose(f("b")).apply(v));
            case 2 -> add(Function.<Integer>identity().apply(v) + UnaryOperator.<Integer>identity().apply(v));
            case 3 -> { BiFunction<Integer, Integer, Object> g = (a, b) -> { called(a, b); return a - b; }; add(g.andThen(f("c")).apply(v, 3)); }
            case 4 -> add(test("a").and(test("bcd")).test(v));
            case 5 -> add(test("a").or(test("bcd")).test(v));
            case 6 -> add(test("a").negate().test(v));
            case 7 -> add(Predicate.not(test("ab")).test(v));
            case 8 -> add(Predicate.isEqual(random(2) == 0 ? null : v).test(random(2) == 0 ? null : v));
            case 9 -> { Consumer<Integer> c = x -> called("c", x); c.andThen(random(9) == 0 ? null : x -> called("d", x)).accept(v); }
            case 10 -> { BiConsumer<Integer, Object> c = (x, y) -> called("c", x, y); c.andThen(random(9) == 0 ? null : (x, y) -> called("d", x, y)).accept(v, "o"); }
            case 11 -> {
                BiPredicate<Integer, Integer> p = (x, y) -> { called("p", x, y); return x > y; }, q = random(9) == 0 ? null : (x, y) -> { called("q", x, y); return x % 2 == 0; };
                add(p.and(q).test(v, 7));
                add(p.or(q).test(v, 7));
                add(p.negate().test(v, 7));
            }
            case 12 -> {
                IntPredicate p = x -> { called("p", x); return x > 7; }, q = random(9) == 0 ? null : x -> { called("q", x); return x % 2 == 0; };
                add(p.and(q).test(v));
                add(p.or(q).test(v));
                add(p.negate().test(v));
            }
            case 13 -> {
                LongPredicate p = x -> { called("p", x); return x > 7; }, q = random(9) == 0 ? null : x -> { called("q", x); return x % 2 == 0; };
                add(p.and(q).test(v));
                add(p.or(q).test(v));
                add(p.negate().test(v));
            }
            case 14 -> {
                DoublePredicate p = x -> { called("p", x); return x > 7; }, q = random(9) == 0 ? null : x -> { called("q", x); return x % 2 == 0; };
                add(p.and(q).test(v));
                add(p.or(q).test(v));
                add(p.negate().test(v));
            }
            case 15 -> {
                IntUnaryOperator g = x -> { called("g", x); return x * 3; }, h = random(9) == 0 ? null : x -> { called("h", x); return x - 5; };
                add(g.andThen(h).applyAsInt(v) + g.compose(h).applyAsInt(v) + IntUnaryOperator.identity().applyAsInt(v));
            }
            case 16 -> {
                LongUnaryOperator g = x -> { called("g", x); return x * 3; }, h = random(9) == 0 ? null : x -> { called("h", x); return x - 5; };
                add(g.andThen(h).applyAsLong(v) + g.compose(h).applyAsLong(v) + LongUnaryOperator.identity().applyAsLong(v));
            }
            case 17 -> {
                DoubleUnaryOperator g = x -> { called("g", x); return x * 3; }, h = random(9) == 0 ? null : x -> { called("h", x); return x - 5; };
                add(g.andThen(h).applyAsDouble(v) + g.compose(h).applyAsDouble(v) + DoubleUnaryOperator.identity().applyAsDouble(v));
            }
            case 18 -> {
                IntConsumer c = x -> called("c", x);
                c.andThen(random(9) == 0 ? null : x -> called("d", x)).accept(v);
                LongConsumer l = x -> called("c", x);
                l.andThen(random(9) == 0 ? null : x -> called("d", x)).accept(v);
                DoubleConsumer d = x -> called("c", x);
                d.andThen(random(9) == 0 ? null : x -> called("d", x)).accept(v);
            }
            case 19 -> {
                Comparator<Integer> c = order(1);
                add(random(9) == 0 ? BinaryOperator.minBy(null) : BinaryOperator.minBy(c).apply(v, 8));
                add(BinaryOperator.maxBy(c).apply(v, 8));
            }
        }
    }

    public static void main(String[] args) {
        state = Long.parseLong(args[0]);
        int count = Integer.parseInt(args[1]);
        if (args.length > 2) watch = Integer.parseInt(args[2]);
        for (int block = 0; block < 10; block++) {
            for (int i = 0; i < count / 10; i++) {
                method = random(50);
                calls = 0;
                failAt = random(12) == 0 ? 1 + random(6) : 0;
                changeAt = random(12) == 0 ? 1 + random(6) : 0;
                if (method == watch) System.out.println("operation " + i);
                try {
                    if (method < 19) lists(method);
                    else if (method < 30) arrays(method - 19);
                    else functions(method - 30);
                } catch (RuntimeException e) {
                    // Without debug information, the JDK does not know the names of variables.
                    String m = String.valueOf(e.getMessage());
                    add(e.getClass() + (m.startsWith("Cannot") ? "" : m));
                }
                if (busy != null) add(busy);
            }
            for (int i = 0; i < 50; i++) System.out.println(block + " " + i + " " + sums[i]);
        }
    }
}
