import java.util.*;
import java.util.function.*;
import java.util.stream.*;

/**
 * Random stream chains over collections, arrays, generators and strings. Every comparison, equality test, hash
 * question and call of a function counts with its arguments, so order and number of calls matter. Sometimes a
 * function fails or changes the source collection. Prints a sum for each end kind after every block. Arguments:
 * the seed, the count of operations, and the number of an end kind to watch; 100 shows all.
 */
@SuppressWarnings("unchecked")
class Streams {
    static long state;
    static final int END_COUNT = 24;
    static long[] sums = new long[END_COUNT + 8];
    static long[] failures = new long[END_COUNT + 8];
    static int watch = -1, method, nextKey, closeId;
    static int calls, failAt, changeAt;
    static boolean changeAdd, isInt, targetInt, parallelState, sourceInfinite;
    static Object changeValue;
    static Collection<Object> busy;
    static Stream<Object> ref;
    static IntStream ints;
    static StringBuilder plan = new StringBuilder();

    static long random() {
        long z = state += 0x9E3779B97F4A7C15L;
        z = (z ^ z >>> 30) * 0xBF58476D1CE4E5B9L;
        z = (z ^ z >>> 27) * 0x94D049BB133111EBL;
        return z ^ z >>> 31;
    }

    static int random(int n) {
        return (int) ((random() >>> 33) % n);
    }

    static boolean watching() {
        return method == watch || watch == 100;
    }

    static void planned(String s) {
        if (!watching()) return;
        if (plan.length() > 0) plan.append(" | ");
        plan.append(s);
    }

    static void add(Object x) {
        String s;
        if (x == null) s = "null";
        else if (x instanceof Object[]) s = Arrays.toString((Object[]) x);
        else if (x instanceof int[]) s = Arrays.toString((int[]) x);
        else if (x instanceof long[]) s = Arrays.toString((long[]) x);
        else if (x instanceof double[]) s = Arrays.toString((double[]) x);
        else s = String.valueOf(x);
        if (watching()) System.out.println(" -> " + s);
        sums[method] = sums[method] * 31 + s.hashCode();
    }

    static String fail(RuntimeException e) {
        // The messages for null and a wrong class name mention variables, classes and class loaders of the JDK.
        if (e instanceof NullPointerException || e instanceof ClassCastException || e instanceof ArrayStoreException)
            return e.getClass().getName();
        return e.toString();
    }

    /** A function was called with these values. Sometimes it fails, or changes the source collection. */
    static void called(Object... xs) {
        calls++;
        add("call " + Arrays.toString(xs));
        if (calls == failAt) throw new IllegalStateException("call " + calls);
        if (calls == changeAt && busy != null) {
            if (changeAdd) busy.add(changeValue);
            else if (!busy.isEmpty()) {
                Iterator<Object> it = busy.iterator();
                if (it.hasNext()) {
                    it.next();
                    it.remove();
                }
            }
        }
    }

    static class Key implements Comparable<Key> {
        final int key, id = nextKey++;

        Key(int key) {
            this.key = key;
        }

        public int compareTo(Key o) {
            add("n(" + this + "," + o + ")");
            return Integer.compare(key, o.key);
        }

        public boolean equals(Object o) {
            int other = o instanceof Key ? ((Key) o).id : -1;
            add("e(" + id + "," + other + ")");
            return o instanceof Key && ((Key) o).key == key;
        }

        public int hashCode() {
            add("h(" + id + ")");
            return key / 3 * 17 + 1000003;
        }

        public String toString() {
            return key + "#" + id;
        }
    }

    static Object element(int mode) {
        if (mode == 1) return new Key(random(9) - 2);
        if (mode == 2) return Integer.valueOf(random(15) - 4);
        int r = random(16);
        if (mode == 0 && r == 0) return null;
        if (mode == 3) {
            int t = random(3);
            if (t == 0) return Integer.valueOf(random(15) - 4);
            if (t == 1) return "s" + random(7);
            return new Key(random(9) - 2);
        }
        if (r < 6) return Integer.valueOf(random(15) - 4);
        if (r < 11) return "s" + random(7);
        return new Key(random(9) - 2);
    }

    static int n() {
        return random(5) == 0 ? random(20) : random(6);
    }

    static void fill(Collection<Object> c, int n, int mode) {
        for (int i = 0; i < n; i++) c.add(element(mode));
    }

    static int intValue() {
        return random(15) - 6;
    }

    static int[] intArray(int n) {
        int[] a = new int[n];
        for (int i = 0; i < n; i++) a[i] = intValue();
        return a;
    }

    static int score(Object x) {
        if (x == null) return -1;
        if (x instanceof Integer) return ((Integer) x).intValue();
        if (x instanceof Key) return ((Key) x).key;
        if (x instanceof String) return ((String) x).length();
        return String.valueOf(x).length();
    }

    static int orderKey(Object x) {
        if (x == null) return 0;
        if (x instanceof Key) return ((Key) x).key;
        if (x instanceof Integer) return ((Integer) x).intValue();
        if (x instanceof String) {
            String s = (String) x;
            return s.length() * 37 + (s.length() > 0 ? s.charAt(0) : 0);
        }
        return score(x);
    }

    static Predicate<Object> pred(final String tag, final int mode) {
        return x -> {
            called(tag, x);
            int c = calls, s = score(x);
            if (mode == 0) return (s + c) % 2 == 0;
            if (mode == 1) return s > 0;
            if (mode == 2) return (s + c) % 3 == 0;
            return c % 2 == 0;
        };
    }

    static Function<Object, Object> mapFn(final String tag, final int mode) {
        return x -> {
            called(tag, x);
            int c = calls, s = score(x);
            if (mode == 0) return x;
            if (mode == 1) return Integer.valueOf(s + c);
            if (mode == 2) return "m" + s + ":" + c;
            if (mode == 3) return (s + c) % 3 == 0 ? null : x;
            return new Key((s + c) % 7);
        };
    }

    static UnaryOperator<Object> unary(final String tag, final int mode) {
        final Function<Object, Object> f = mapFn(tag, mode);
        return x -> f.apply(x);
    }

    static ToIntFunction<Object> toIntFn(final String tag, final int mode) {
        return x -> {
            called(tag, x);
            int s = score(x);
            if (mode == 0) return s + calls;
            if (mode == 1) return s * 2 - calls;
            return (s + calls) % 5;
        };
    }

    static Consumer<Object> consumer(final String tag) {
        return x -> called(tag, x);
    }

    static IntConsumer intConsumer(final String tag) {
        return x -> called(tag, Integer.valueOf(x));
    }

    static IntPredicate intPred(final String tag, final int mode) {
        return x -> {
            called(tag, Integer.valueOf(x));
            int c = calls;
            if (mode == 0) return (x + c) % 2 == 0;
            if (mode == 1) return x > 0;
            if (mode == 2) return (x + c) % 3 == 0;
            return c % 2 == 0;
        };
    }

    static IntUnaryOperator intOp(final String tag, final int mode) {
        return x -> {
            called(tag, Integer.valueOf(x));
            int c = calls;
            if (mode == 0) return x + c;
            if (mode == 1) return (x * 3 - c) % 11;
            if (mode == 2) return -x;
            return (x ^ c) % 7;
        };
    }

    static IntFunction<Object> toObj(final String tag, final int mode) {
        return x -> {
            called(tag, Integer.valueOf(x));
            int c = calls;
            if (mode == 0) return Integer.valueOf(x + c);
            if (mode == 1) return "v" + x + ":" + c;
            if (mode == 2) return new Key(x);
            if (mode == 3) return (x + c) % 4 == 0 ? null : Integer.valueOf(x);
            return Integer.valueOf(c);
        };
    }

    static Supplier<Object> supplier(final String tag, final int mode) {
        return () -> {
            called(tag);
            int c = calls;
            if (mode == 0) return Integer.valueOf(c % 7);
            if (mode == 1) return "g" + (c % 4);
            if (mode == 2) return new Key(c % 5);
            return c % 5 == 0 ? null : Integer.valueOf(c % 9);
        };
    }

    static IntSupplier intSupplier(final String tag) {
        return () -> {
            called(tag);
            return (calls * 7) % 13 - 6;
        };
    }

    static BinaryOperator<Object> binary(final String tag, final int mode) {
        return (a, b) -> {
            called(tag, a, b);
            int c = calls, s = score(a) + score(b);
            if (mode == 0) return b;
            if (mode == 1) return Integer.valueOf(s + c);
            if (mode == 2) return "r" + s + ":" + c;
            if (mode == 3) return (s + c) % 5 == 0 ? null : a;
            return c % 2 == 0 ? a : b;
        };
    }

    static IntBinaryOperator intBinary(final String tag, final int mode) {
        return (a, b) -> {
            called(tag, Integer.valueOf(a), Integer.valueOf(b));
            int c = calls;
            if (mode == 0) return a + b;
            if (mode == 1) return a > b ? a : b;
            if (mode == 2) return a - b;
            return (a ^ b) + c;
        };
    }

    static Comparator<Object> comparator(final String tag, final int mode) {
        return (a, b) -> {
            called(tag, a, b);
            if (mode == 3) return 0;
            if (mode == 0) {
                if (a == null && b == null) return 0;
                if (a == null) return -1;
                if (b == null) return 1;
                int c = Integer.compare(orderKey(a), orderKey(b));
                return c != 0 ? c : String.valueOf(a).compareTo(String.valueOf(b));
            }
            if (mode == 1) {
                if (a == null && b == null) return 0;
                if (a == null) return 1;
                if (b == null) return -1;
                int c = Integer.compare(orderKey(a), orderKey(b));
                return c != 0 ? -c : String.valueOf(b).compareTo(String.valueOf(a));
            }
            int sa = a == null ? -1 : score(a), sb = b == null ? -1 : score(b);
            return Integer.compare(sa, sb);
        };
    }

    static Predicate<Object> maybePred(String tag) {
        return random(25) == 0 ? null : pred(tag, random(4));
    }

    static Function<Object, Object> maybeMapFn(String tag) {
        return random(25) == 0 ? null : mapFn(tag, random(5));
    }

    static ToIntFunction<Object> maybeToInt(String tag) {
        return random(25) == 0 ? null : toIntFn(tag, random(3));
    }

    static Consumer<Object> maybeConsumer(String tag) {
        return random(25) == 0 ? null : consumer(tag);
    }

    static IntPredicate maybeIntPred(String tag) {
        return random(25) == 0 ? null : intPred(tag, random(4));
    }

    static IntUnaryOperator maybeIntOp(String tag) {
        return random(25) == 0 ? null : intOp(tag, random(4));
    }

    static IntFunction<Object> maybeToObj(String tag) {
        return random(25) == 0 ? null : toObj(tag, random(5));
    }

    static IntConsumer maybeIntConsumer(String tag) {
        return random(25) == 0 ? null : intConsumer(tag);
    }

    static Comparator<Object> maybeCmp(String tag) {
        return random(25) == 0 ? null : comparator(tag, random(4));
    }

    static BinaryOperator<Object> maybeBinary(String tag) {
        return random(25) == 0 ? null : binary(tag, random(5));
    }

    static IntBinaryOperator maybeIntBinary(String tag) {
        return random(25) == 0 ? null : intBinary(tag, random(4));
    }

    static Runnable closer(final int id, final boolean fail) {
        return () -> {
            called("close", Integer.valueOf(id));
            if (fail) throw new IllegalStateException("close " + id);
        };
    }

    static long limitArg() {
        int r = random(20);
        if (r == 0) return -1 - random(3);
        return random(7);
    }

    static long skipArg() {
        int r = random(12);
        if (r == 0) return 0;
        if (r == 11) return -1 - random(3);
        return random(6);
    }

    static Object identity() {
        switch (random(4)) {
            case 0: return Integer.valueOf(random(5) - 2);
            case 1: return "";
            case 2: return new Key(random(5));
            default: return null;
        }
    }

    static String randomString() {
        int n = random(8);
        String s = "";
        for (int i = 0; i < n; i++) {
            int r = random(8);
            if (r == 0) s = s + (char) 0xE9;
            else if (r == 1) s = s + "\u4e2d";
            else if (r == 2) s = s + (char) 0xD83D + (char) 0xDE00;
            else s = s + (char) ('a' + random(5));
        }
        return s;
    }

    static String linesText() {
        int n = random(5);
        String s = "";
        for (int i = 0; i < n; i++) {
            int len = random(4);
            for (int j = 0; j < len; j++) s = s + (char) ('a' + random(4));
            if (i + 1 < n || random(2) == 0) {
                int sep = random(4);
                s = s + (sep == 0 ? "\n" : sep == 1 ? "\r\n" : sep == 2 ? "\r" : "\u2028");
            }
        }
        return s;
    }

    static HashMap<Object, Object> hashMap(int n) {
        HashMap<Object, Object> m = new HashMap<Object, Object>();
        for (int i = 0; i < n; i++) m.put(element(0), element(0));
        return m;
    }

    static TreeMap<Object, Object> treeMap(int n) {
        TreeMap<Object, Object> m = new TreeMap<Object, Object>();
        for (int i = 0; i < n; i++) m.put(element(1), element(0));
        return m;
    }

    // ----- Sources -----------------------------------------------------------------------------------

    static void buildSource(boolean wantInt) {
        isInt = wantInt;
        targetInt = wantInt;
        sourceInfinite = false;
        busy = null;
        parallelState = false;
        closeId = 0;
        if (!isInt) buildRefSource();
        else buildIntSource();
    }

    static void buildRefSource() {
        int which = random(29);
        switch (which) {
            case 0: {
                ArrayList<Object> l = new ArrayList<Object>();
                fill(l, n(), 0);
                busy = l;
                ref = l.stream();
                planned("ArrayList");
                break;
            }
            case 1: {
                Object[] a = new Object[n()];
                for (int i = 0; i < a.length; i++) a[i] = element(3);
                List<Object> l = List.of(a);
                busy = l;
                ref = l.stream();
                planned("List.of");
                break;
            }
            case 2: {
                Object[] a = new Object[n()];
                for (int i = 0; i < a.length; i++) a[i] = element(0);
                List<Object> l = Arrays.asList(a);
                busy = l;
                ref = l.stream();
                planned("Arrays.asList");
                break;
            }
            case 3: {
                Set<Object> s = new HashSet<Object>();
                fill(s, n(), 0);
                busy = s;
                ref = s.stream();
                planned("HashSet");
                break;
            }
            case 4: {
                Set<Object> s = new LinkedHashSet<Object>();
                fill(s, n(), 0);
                busy = s;
                ref = s.stream();
                planned("LinkedHashSet");
                break;
            }
            case 5: {
                TreeSet<Object> s = new TreeSet<Object>();
                fill(s, n(), 1);
                busy = s;
                ref = s.stream();
                planned("TreeSet");
                break;
            }
            case 6: {
                TreeSet<Object> s = new TreeSet<Object>(comparator("tree", random(4)));
                fill(s, n(), 0);
                busy = s;
                ref = s.stream();
                planned("TreeSet(cmp)");
                break;
            }
            case 7: {
                LinkedList<Object> l = new LinkedList<Object>();
                fill(l, n(), 0);
                busy = l;
                ref = l.stream();
                planned("LinkedList");
                break;
            }
            case 8: {
                ArrayDeque<Object> d = new ArrayDeque<Object>();
                fill(d, n(), 3);
                busy = d;
                ref = d.stream();
                planned("ArrayDeque");
                break;
            }
            case 9: {
                PriorityQueue<Object> q = new PriorityQueue<Object>();
                fill(q, n(), 1);
                busy = q;
                ref = q.stream();
                planned("PriorityQueue");
                break;
            }
            case 10: {
                Vector<Object> v = new Vector<Object>();
                fill(v, n(), 0);
                busy = v;
                ref = v.stream();
                planned("Vector");
                break;
            }
            case 11: {
                HashMap<Object, Object> m = hashMap(n());
                Set<Object> ks = m.keySet();
                busy = ks;
                ref = ks.stream();
                planned("HashMap.keySet");
                break;
            }
            case 12: {
                HashMap<Object, Object> m = hashMap(n());
                Collection<Object> vs = m.values();
                busy = vs;
                ref = vs.stream();
                planned("HashMap.values");
                break;
            }
            case 13: {
                HashMap<Object, Object> m = hashMap(n());
                Set<Map.Entry<Object, Object>> es = m.entrySet();
                busy = (Collection<Object>) (Object) es;
                ref = (Stream<Object>) (Object) es.stream();
                planned("HashMap.entrySet");
                break;
            }
            case 14: {
                TreeMap<Object, Object> m = treeMap(n());
                Set<Object> ks = m.keySet();
                busy = ks;
                ref = ks.stream();
                planned("TreeMap.keySet");
                break;
            }
            case 15: {
                TreeMap<Object, Object> m = treeMap(n());
                Collection<Object> vs = m.values();
                busy = vs;
                ref = vs.stream();
                planned("TreeMap.values");
                break;
            }
            case 16: {
                ArrayList<Object> base = new ArrayList<Object>();
                fill(base, random(10), 0);
                int from = random(base.size() + 1);
                int to = from + random(base.size() - from + 1);
                List<Object> sl = base.subList(from, to);
                busy = sl;
                ref = sl.stream();
                planned("subList");
                break;
            }
            case 17: {
                ArrayList<Object> base = new ArrayList<Object>();
                fill(base, n(), 0);
                List<Object> ul = Collections.unmodifiableList(base);
                busy = ul;
                ref = ul.stream();
                planned("unmodifiableList");
                break;
            }
            case 18: {
                List<Object> l = Collections.nCopies(random(6), element(0));
                busy = l;
                ref = l.stream();
                planned("nCopies");
                break;
            }
            case 19: {
                Object[] a = new Object[random(6)];
                for (int i = 0; i < a.length; i++) a[i] = element(0);
                ref = Stream.of(a);
                planned("Stream.of");
                break;
            }
            case 20: {
                ref = Stream.empty();
                planned("Stream.empty");
                break;
            }
            case 21: {
                ref = Stream.ofNullable(element(0));
                planned("ofNullable");
                break;
            }
            case 22: {
                ref = Stream.iterate(element(3), unary("iter", random(4)));
                sourceInfinite = true;
                planned("iterate2");
                break;
            }
            case 23: {
                ref = Stream.iterate(element(3), pred("has", random(4)), unary("next", random(4)));
                sourceInfinite = true;
                planned("iterate3");
                break;
            }
            case 24: {
                ref = Stream.generate(supplier("gen", random(4)));
                sourceInfinite = true;
                planned("generate");
                break;
            }
            case 25: {
                Stream<Object> a = (Stream<Object>) finiteStream(false, 1);
                Stream<Object> b = (Stream<Object>) finiteStream(false, 1);
                ref = Stream.concat(a, b);
                planned("concat");
                break;
            }
            case 26: {
                Stream.Builder<Object> b = Stream.builder();
                for (int i = random(5); i > 0; i--) b.add(element(0));
                ref = b.build();
                planned("builder");
                break;
            }
            case 27: {
                Object[] a = new Object[n()];
                for (int i = 0; i < a.length; i++) a[i] = element(0);
                int from = random(a.length + 1);
                int to = from + random(a.length - from + 1);
                ref = Arrays.stream(a, from, to);
                planned("Arrays.stream range");
                break;
            }
            default: {
                ref = (Stream<Object>) (Object) linesText().lines();
                planned("lines");
                break;
            }
        }
    }

    static void buildIntSource() {
        int which = random(10);
        switch (which) {
            case 0: {
                int a = random(11) - 5;
                ints = IntStream.range(a, a + random(9) - 2);
                planned("range");
                break;
            }
            case 1: {
                int a = random(11) - 5;
                ints = IntStream.rangeClosed(a, a + random(9) - 2);
                planned("rangeClosed");
                break;
            }
            case 2: {
                int[] a = intArray(random(5));
                ints = a.length == 1 ? IntStream.of(a[0]) : IntStream.of(a);
                planned("IntStream.of");
                break;
            }
            case 3: {
                IntStream.Builder b = IntStream.builder();
                for (int i = random(5); i > 0; i--) b.add(intValue());
                ints = b.build();
                planned("IntStream.builder");
                break;
            }
            case 4: {
                ints = randomString().chars();
                planned("String.chars");
                break;
            }
            case 5: {
                int[] a = intArray(n());
                int from = random(a.length + 1);
                int to = from + random(a.length - from + 1);
                ints = Arrays.stream(a, from, to);
                planned("Arrays.stream(int) range");
                break;
            }
            case 6: {
                ints = IntStream.iterate(intValue(), intOp("iiter", random(4)));
                sourceInfinite = true;
                planned("IntStream.iterate2");
                break;
            }
            case 7: {
                ints = IntStream.iterate(intValue(), intPred("ihas", random(4)), intOp("inext", random(4)));
                sourceInfinite = true;
                planned("IntStream.iterate3");
                break;
            }
            case 8: {
                ints = IntStream.generate(intSupplier("igen"));
                sourceInfinite = true;
                planned("IntStream.generate");
                break;
            }
            default: {
                IntStream a = (IntStream) finiteStream(true, 1);
                IntStream b = (IntStream) finiteStream(true, 1);
                ints = IntStream.concat(a, b);
                planned("IntStream.concat");
                break;
            }
        }
    }

    static Object finiteStream(boolean wantInt, int depth) {
        if (wantInt) {
            IntStream s;
            int src = random(3);
            if (src == 0) s = IntStream.of(intArray(random(4)));
            else if (src == 1) {
                int a = random(9) - 4;
                s = IntStream.range(a, a + random(5));
            } else s = IntStream.empty();
            if (depth > 0 && random(4) == 0) {
                IntStream a = (IntStream) finiteStream(true, depth - 1);
                IntStream b = (IntStream) finiteStream(true, depth - 1);
                s = IntStream.concat(a, b);
            }
            for (int i = random(3); i > 0; i--) {
                int st = random(7);
                if (st == 0) s = s.filter(intPred("cpred", random(4)));
                else if (st == 1) s = s.map(intOp("cmap", random(4)));
                else if (st == 2) s = s.limit(random(4));
                else if (st == 3) s = s.skip(random(3));
                else if (st == 4) s = s.sorted();
                else if (st == 5) s = s.distinct();
                else s = s.peek(intConsumer("cpeek"));
            }
            return s;
        }
        Stream<Object> s;
        int src = random(4);
        if (src == 0) {
            Object[] a = new Object[random(4)];
            for (int i = 0; i < a.length; i++) a[i] = element(0);
            s = Stream.of(a);
        } else if (src == 1) s = Stream.empty();
        else if (src == 2) s = Stream.ofNullable(element(0));
        else s = Stream.of(element(0));
        if (depth > 0 && random(4) == 0) {
            Stream<Object> a = (Stream<Object>) finiteStream(false, depth - 1);
            Stream<Object> b = (Stream<Object>) finiteStream(false, depth - 1);
            s = Stream.concat(a, b);
        }
        for (int i = random(3); i > 0; i--) {
            int st = random(8);
            if (st == 0) s = s.filter(pred("cpred", random(4)));
            else if (st == 1) s = s.map(mapFn("cmap", random(5)));
            else if (st == 2) s = s.limit(random(4));
            else if (st == 3) s = s.skip(random(3));
            else if (st == 4) s = s.sorted();
            else if (st == 5) s = s.distinct();
            else if (st == 6) s = s.peek(consumer("cpeek"));
            else s = s.sorted(comparator("ccmp", random(4)));
        }
        return s;
    }

    // ----- Steps -------------------------------------------------------------------------------------

    static final int[] REF_ALL = { 0, 1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 12, 13, 14, 15, 16 };
    static final int[] REF_SAFE = { 1, 7, 8, 9, 12, 13, 14, 15, 16 };
    static final int[] REF_KEEP = { 0, 1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 13, 14, 15, 16 };
    static final int[] REF_SAFE_KEEP = { 1, 7, 8, 9, 13, 14, 15, 16 };
    static final int[] INT_ALL = { 0, 1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 12, 13, 14, 15, 16 };
    static final int[] INT_SAFE = { 1, 6, 7, 8, 11, 12, 13, 14, 15, 16 };
    static final int[] INT_KEEP = { 0, 1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 13, 14, 15, 16 };
    static final int[] INT_SAFE_KEEP = { 1, 6, 7, 8, 13, 14, 15, 16 };

    static int chooseStep(boolean safe, boolean keep) {
        int[] a;
        if (!isInt) a = safe ? (keep ? REF_SAFE_KEEP : REF_SAFE) : (keep ? REF_KEEP : REF_ALL);
        else a = safe ? (keep ? INT_SAFE_KEEP : INT_SAFE) : (keep ? INT_KEEP : INT_ALL);
        return a[random(a.length)];
    }

    static int limitCode() {
        return isInt ? 7 : 8;
    }

    static int convertCode() {
        return isInt ? 12 : 12;
    }

    static void buildSteps() {
        int count = random(7);
        if (sourceInfinite && count == 0) count = 1;
        boolean limited = !sourceInfinite;
        for (int i = 0; i < count; i++) {
            boolean last = i == count - 1;
            boolean needLimit = sourceInfinite && !limited;
            boolean needConvert = isInt != targetInt;
            int code;
            if (last && needLimit) code = limitCode();
            else if (last && needConvert) code = convertCode();
            else if (!last && needLimit && i == count - 2) code = limitCode();
            else code = chooseStep(needLimit, last);
            if (code == limitCode()) limited = true;
            applyStep(code);
        }
    }

    static void applyStep(int code) {
        if (!isInt) applyRefStep(code);
        else applyIntStep(code);
    }

    static void applyRefStep(int code) {
        switch (code) {
            case 0: {
                planned("filter");
                ref = ref.filter(maybePred("filter"));
                break;
            }
            case 1: {
                planned("map");
                ref = ref.map(maybeMapFn("map"));
                break;
            }
            case 2: {
                planned("flatMap");
                if (random(30) == 0) {
                    ref = ref.flatMap(null);
                } else {
                    final Recipe[] recipes = recipes(false, 4);
                    ref = ref.flatMap(x -> {
                        called("flat", x);
                        int at = (calls + score(x)) & 0x7fffffff;
                        return innerRef(recipes[at % recipes.length], x);
                    });
                }
                break;
            }
            case 3: {
                planned("mapMulti");
                if (random(30) == 0) {
                    ref = ref.mapMulti(null);
                } else {
                    ref = ref.mapMulti((x, out) -> {
                        called("multi", x);
                        int n = calls % 4;
                        for (int i = 0; i < n; i++) out.accept(multiValue(x, i));
                    });
                }
                break;
            }
            case 4: {
                planned("distinct");
                ref = ref.distinct();
                break;
            }
            case 5: {
                planned("sorted");
                ref = ref.sorted();
                break;
            }
            case 6: {
                planned("sorted(cmp)");
                ref = ref.sorted(maybeCmp("sort"));
                break;
            }
            case 7: {
                planned("peek");
                ref = ref.peek(maybeConsumer("peek"));
                break;
            }
            case 8: {
                long k = limitArg();
                planned("limit " + k);
                ref = ref.limit(k);
                break;
            }
            case 9: {
                long k = skipArg();
                planned("skip " + k);
                ref = ref.skip(k);
                break;
            }
            case 10: {
                planned("takeWhile");
                ref = ref.takeWhile(maybePred("take"));
                break;
            }
            case 11: {
                planned("dropWhile");
                ref = ref.dropWhile(maybePred("drop"));
                break;
            }
            case 12: {
                planned("mapToInt");
                ToIntFunction<Object> f = random(30) == 0 ? null : toIntFn("toInt", random(3));
                IntStream swapped = ref.mapToInt(f);
                ints = swapped;
                isInt = true;
                ref = null;
                break;
            }
            case 13: {
                planned("parallel");
                ref = ref.parallel();
                parallelState = true;
                add("par " + ref.isParallel());
                break;
            }
            case 14: {
                planned("sequential");
                ref = ref.sequential();
                parallelState = false;
                add("par " + ref.isParallel());
                break;
            }
            case 15: {
                planned("unordered");
                ref = ref.unordered();
                add("par " + ref.isParallel());
                break;
            }
            default: {
                planned("onClose");
                Runnable h = random(30) == 0 ? null : closer(closeId++, random(10) == 0);
                ref = ref.onClose(h);
                break;
            }
        }
    }

    static void applyIntStep(int code) {
        switch (code) {
            case 0: {
                planned("filter");
                ints = ints.filter(maybeIntPred("filter"));
                break;
            }
            case 1: {
                planned("map");
                ints = ints.map(maybeIntOp("map"));
                break;
            }
            case 2: {
                planned("flatMap");
                if (random(30) == 0) {
                    ints = ints.flatMap(null);
                } else {
                    final Recipe[] rs = recipes(true, 4);
                    ints = ints.flatMap(x -> {
                        called("flat", Integer.valueOf(x));
                        int at = (calls + x) & 0x7fffffff;
                        return innerInt(rs[at % rs.length], x);
                    });
                }
                break;
            }
            case 3: {
                planned("mapMulti");
                if (random(30) == 0) {
                    ints = ints.mapMulti(null);
                } else {
                    ints = ints.mapMulti((x, out) -> {
                        called("multi", Integer.valueOf(x));
                        int n = calls % 4;
                        for (int i = 0; i < n; i++) out.accept((score(Integer.valueOf(x)) + i * 5 + calls) % 13 - 4);
                    });
                }
                break;
            }
            case 4: {
                planned("distinct");
                ints = ints.distinct();
                break;
            }
            case 5: {
                planned("sorted");
                ints = ints.sorted();
                break;
            }
            case 6: {
                planned("peek");
                ints = ints.peek(maybeIntConsumer("peek"));
                break;
            }
            case 7: {
                long k = limitArg();
                planned("limit " + k);
                ints = ints.limit(k);
                break;
            }
            case 8: {
                long k = skipArg();
                planned("skip " + k);
                ints = ints.skip(k);
                break;
            }
            case 9: {
                planned("takeWhile");
                ints = ints.takeWhile(maybeIntPred("take"));
                break;
            }
            case 10: {
                planned("dropWhile");
                ints = ints.dropWhile(maybeIntPred("drop"));
                break;
            }
            case 11: {
                planned("mapToObj");
                IntFunction<Object> f = random(30) == 0 ? null : toObj("toObj", random(5));
                Stream<Object> swapped = ints.mapToObj(f);
                ref = swapped;
                isInt = false;
                ints = null;
                break;
            }
            case 12: {
                planned("boxed");
                Stream<Object> swapped = (Stream<Object>) (Object) ints.boxed();
                ref = swapped;
                isInt = false;
                ints = null;
                break;
            }
            case 13: {
                planned("parallel");
                ints = ints.parallel();
                parallelState = true;
                add("par " + ints.isParallel());
                break;
            }
            case 14: {
                planned("sequential");
                ints = ints.sequential();
                parallelState = false;
                add("par " + ints.isParallel());
                break;
            }
            case 15: {
                planned("unordered");
                ints = ints.unordered();
                add("par " + ints.isParallel());
                break;
            }
            default: {
                planned("onClose");
                Runnable h = random(30) == 0 ? null : closer(closeId++, random(10) == 0);
                ints = ints.onClose(h);
                break;
            }
        }
    }

    // ----- Inner streams of flatMap ------------------------------------------------------------------

    static class Recipe {
        boolean nullStream;
        Object[] vals;
        int[] ivals;
        int len, stepsLen;
        int[] steps = new int[2];
        int[] args = new int[2];
        int[] modes = new int[2];
    }

    static Recipe[] recipes(boolean wantInt, int count) {
        Recipe[] all = new Recipe[count];
        for (int i = 0; i < count; i++) {
            Recipe r = new Recipe();
            all[i] = r;
            r.nullStream = random(6) == 0;
            if (r.nullStream) continue;
            r.len = random(4);
            if (wantInt) {
                r.ivals = new int[r.len];
                for (int j = 0; j < r.len; j++) r.ivals[j] = intValue();
            } else {
                r.vals = new Object[r.len];
                for (int j = 0; j < r.len; j++) r.vals[j] = element(0);
            }
            r.stepsLen = random(3);
            for (int j = 0; j < r.stepsLen; j++) {
                r.steps[j] = random(7);
                r.args[j] = random(4);
                r.modes[j] = random(5);
            }
        }
        return all;
    }

    static Object multiValue(Object x, int i) {
        if (i == 0 && calls % 3 == 0) return x;
        if ((i + calls) % 5 == 0) return null;
        return Integer.valueOf(score(x) + i + calls);
    }

    static Stream<Object> innerRef(Recipe r, Object x) {
        if (r.nullStream) return null;
        Object[] a = r.vals == null ? new Object[0] : r.vals.clone();
        if (a.length > 0 && calls % 2 == 0) a[0] = x;
        Stream<Object> s = a.length == 0 ? Stream.empty() : Stream.of(a);
        for (int j = 0; j < r.stepsLen; j++) {
            int st = r.steps[j];
            if (st == 0) s = s.filter(pred("ipred", r.modes[j]));
            else if (st == 1) s = s.map(mapFn("imap", r.modes[j]));
            else if (st == 2) s = s.limit(r.args[j]);
            else if (st == 3) s = s.skip(r.args[j]);
            else if (st == 4) s = s.sorted();
            else if (st == 5) s = s.distinct();
            else s = s.peek(consumer("ipeek"));
        }
        return s;
    }

    static IntStream innerInt(Recipe r, int x) {
        if (r.nullStream) return null;
        int[] a = r.ivals == null ? new int[0] : r.ivals.clone();
        if (a.length > 0 && calls % 2 == 0) a[0] = x;
        IntStream s = a.length == 0 ? IntStream.empty() : IntStream.of(a);
        for (int j = 0; j < r.stepsLen; j++) {
            int st = r.steps[j];
            if (st == 0) s = s.filter(intPred("ipred", r.modes[j]));
            else if (st == 1) s = s.map(intOp("imap", r.modes[j]));
            else if (st == 2) s = s.limit(r.args[j]);
            else if (st == 3) s = s.skip(r.args[j]);
            else if (st == 4) s = s.sorted();
            else if (st == 5) s = s.distinct();
            else s = s.peek(intConsumer("ipeek"));
        }
        return s;
    }

    // ----- Ends --------------------------------------------------------------------------------------

    static void walkIterator(Iterator<?> it) {
        int n = 1 + random(10);
        for (int i = 0; i < n; i++) {
            if (random(2) == 0) add(Boolean.valueOf(it.hasNext()));
            else add(it.next());
            if (random(4) == 0) break;
        }
        if (random(8) == 0) add(Boolean.valueOf(it.hasNext()));
    }

    static void sequentialize() {
        if (isInt) ints = ints.sequential();
        else ref = ref.sequential();
        parallelState = false;
    }

    static void runEnd(int e) {
        planned("end" + e);
        if (watching()) System.out.println("chain " + plan);
        if (!isInt) runRefEnd(e);
        else runIntEnd(e);
    }

    static void runRefEnd(int e) {
        switch (e) {
            case 0: {
                ref.forEach(maybeConsumer("each"));
                break;
            }
            case 1: {
                ref.forEachOrdered(maybeConsumer("ordered"));
                break;
            }
            case 2: {
                add(ref.toList());
                break;
            }
            case 3: {
                add(ref.toArray());
                break;
            }
            case 4: {
                IntFunction<Object[]> maker;
                if (random(40) == 0) {
                    maker = null;
                } else {
                    final int mode = random(5) == 0 ? 1 + random(2) : 0;
                    maker = n -> {
                        called("maker", Integer.valueOf(n));
                        return new Object[n + mode];
                    };
                }
                add(ref.toArray(maker));
                break;
            }
            case 5: {
                add(ref.reduce(maybeBinary("red")));
                break;
            }
            case 6: {
                add(ref.reduce(identity(), maybeBinary("red2")));
                break;
            }
            case 7: {
                Object id = Integer.valueOf(random(5) - 2);
                BiFunction<Object, Object, Object> acc = (a, x) -> {
                    called("r3acc", a, x);
                    return Integer.valueOf(score(a) + score(x) + calls);
                };
                BinaryOperator<Object> comb = (a, b) -> {
                    called("r3comb", a, b);
                    return Integer.valueOf(score(a) + score(b));
                };
                Object r = ref.reduce(id, acc, comb);
                add(r);
                break;
            }
            case 8: {
                Supplier<Object> sup = random(30) == 0 ? null : () -> {
                    called("sup");
                    return new ArrayList<Object>();
                };
                BiConsumer<Object, Object> acc = random(30) == 0 ? null : (a, x) -> {
                    called("acc", a, x);
                    ((ArrayList<Object>) a).add(x);
                };
                BiConsumer<Object, Object> comb = random(30) == 0 ? null : (a, b) -> {
                    called("comb", a, b);
                    ((ArrayList<Object>) a).addAll((ArrayList<Object>) b);
                };
                add(ref.collect(sup, acc, comb));
                break;
            }
            case 9: {
                Supplier<Object> sup = () -> {
                    called("csup");
                    return new ArrayList<Object>();
                };
                BiConsumer<Object, Object> acc = (a, x) -> {
                    called("cacc", a, x);
                    ((ArrayList<Object>) a).add(x);
                };
                BinaryOperator<Object> comb = (a, b) -> {
                    called("ccomb", a, b);
                    ((ArrayList<Object>) a).addAll((ArrayList<Object>) b);
                    return a;
                };
                Collector<Object, Object, Object> c;
                if (random(2) == 0) {
                    Function<Object, Object> fin = a -> {
                        called("cfin", a);
                        return "fin:" + a;
                    };
                    c = Collector.<Object, Object, Object>of(sup, acc, comb, fin);
                } else {
                    c = Collector.<Object, Object>of(sup, acc, comb);
                }
                add(ref.collect(c));
                break;
            }
            case 10: {
                add(ref.min(maybeCmp("min")));
                break;
            }
            case 11: {
                add(ref.max(maybeCmp("max")));
                break;
            }
            case 12: {
                add(ref.count());
                break;
            }
            case 13: {
                add(ref.anyMatch(maybePred("any")));
                break;
            }
            case 14: {
                add(ref.allMatch(maybePred("all")));
                break;
            }
            case 15: {
                add(ref.noneMatch(maybePred("none")));
                break;
            }
            case 16: {
                add(ref.findFirst());
                break;
            }
            case 17: {
                add(ref.findAny());
                break;
            }
            case 18: {
                walkIterator(ref.iterator());
                break;
            }
            case 22: {
                ref.close();
                ref.close();
                add("closed");
                break;
            }
            case 23: {
                int how = random(3);
                add(ref.count());
                if (how == 0) add(ref.count());
                else if (how == 1) {
                    ref = ref.map(x -> x);
                    add("mapped");
                } else {
                    Iterator<Object> it = ref.iterator();
                    add("iter");
                }
                break;
            }
        }
    }

    static void runIntEnd(int e) {
        switch (e) {
            case 0: {
                ints.forEach(maybeIntConsumer("each"));
                break;
            }
            case 1: {
                ints.forEachOrdered(maybeIntConsumer("ordered"));
                break;
            }
            case 3: {
                add(ints.toArray());
                break;
            }
            case 5: {
                add(ints.reduce(maybeIntBinary("red")));
                break;
            }
            case 6: {
                add(ints.reduce(intValue(), maybeIntBinary("red2")));
                break;
            }
            case 8: {
                Supplier<Object> sup = random(30) == 0 ? null : () -> {
                    called("sup");
                    return new ArrayList<Object>();
                };
                ObjIntConsumer<Object> acc = random(30) == 0 ? null : (a, x) -> {
                    called("acc", a, Integer.valueOf(x));
                    ((ArrayList<Object>) a).add(Integer.valueOf(x));
                };
                BiConsumer<Object, Object> comb = random(30) == 0 ? null : (a, b) -> {
                    called("comb", a, b);
                    ((ArrayList<Object>) a).addAll((ArrayList<Object>) b);
                };
                add(ints.collect(sup, acc, comb));
                break;
            }
            case 10: {
                add(ints.min());
                break;
            }
            case 11: {
                add(ints.max());
                break;
            }
            case 12: {
                add(ints.count());
                break;
            }
            case 13: {
                add(ints.anyMatch(maybeIntPred("any")));
                break;
            }
            case 14: {
                add(ints.allMatch(maybeIntPred("all")));
                break;
            }
            case 15: {
                add(ints.noneMatch(maybeIntPred("none")));
                break;
            }
            case 16: {
                add(ints.findFirst());
                break;
            }
            case 17: {
                add(ints.findAny());
                break;
            }
            case 18: {
                walkIterator(ints.iterator());
                break;
            }
            case 19: {
                add(ints.sum());
                break;
            }
            case 20: {
                add(ints.average());
                break;
            }
            case 21: {
                add(ints.summaryStatistics());
                break;
            }
            case 22: {
                ints.close();
                ints.close();
                add("closed");
                break;
            }
            case 23: {
                int how = random(3);
                add(ints.count());
                if (how == 0) add(ints.count());
                else if (how == 1) {
                    ints = ints.map(x -> x);
                    add("mapped");
                } else {
                    Iterator<Integer> it = ints.iterator();
                    add("iter");
                }
                break;
            }
        }
    }

    static int targetKind(int e) {
        if (e == 2 || e == 4 || e == 7 || e == 9) return 0;
        if (e == 19 || e == 20 || e == 21) return 1;
        return random(2);
    }

    static void operation(int index) {
        method = random(END_COUNT);
        calls = 0;
        failAt = random(12) == 0 ? 1 + random(6) : 0;
        changeAt = random(12) == 0 ? 1 + random(6) : 0;
        changeAdd = random(2) == 0;
        changeValue = random(2) == 0 ? Integer.valueOf(100 + random(9)) : new Key(20 + random(5));
        plan.setLength(0);
        if (watching()) System.out.println("operation " + index + " " + method);
        try {
            int target = targetKind(method);
            buildSource(target == 1);
            buildSteps();
            if (parallelState) sequentialize();
            runEnd(method);
        } catch (RuntimeException e) {
            failures[method]++;
            add(fail(e));
        }
        if (busy != null) add(busy);
    }

    public static void main(String[] args) {
        state = Long.parseLong(args[0]);
        int count = Integer.parseInt(args[1]);
        if (args.length > 2) watch = Integer.parseInt(args[2]);
        int block = Math.max(1, count / 10);
        for (int i = 1; i <= count; i++) {
            operation(i);
            if (i % block == 0 || i == count) {
                System.out.println("after " + i);
                for (int j = 0; j < END_COUNT; j++) System.out.println(j + " " + sums[j] + " " + failures[j]);
            }
        }
    }
}
