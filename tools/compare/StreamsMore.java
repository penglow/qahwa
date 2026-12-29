import java.util.*;
import java.util.function.*;
import java.util.stream.*;

/**
 * Random operations on LongStream, DoubleStream and Collectors. Every call of a function counts with its
 * arguments; functions sometimes fail or change the source. Prints a sum for each kind after every block.
 * Arguments: the seed, the count of operations, and a kind to watch (0 LongStream, 1 DoubleStream, 2 Collectors,
 * 100 all).
 */
@SuppressWarnings({ "unchecked", "rawtypes" })
class StreamsMore {
    static long state;
    static long[] sums = new long[8];
    static long[] failures = new long[8];
    static int watch = -1, method, nextKey, closeId, calls, failAt, changeAt;
    static boolean changeAdd, parallelState, sourceInfinite;
    static Object changeValue;
    static Collection<Object> busy;
    static long[] busyLongs;
    static double[] busyDoubles;
    static LongStream longs;
    static DoubleStream doubles;
    static Stream<Object> ref;
    static StringBuilder plan = new StringBuilder();

    static final int STEPS = 15, ENDS = 20;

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

    static String join(List<String> parts) {
        StringBuilder b = new StringBuilder("[");
        for (int i = 0; i < parts.size(); i++) {
            if (i > 0) b.append(", ");
            b.append(parts.get(i));
        }
        return b.append(']').toString();
    }

    static String mapJoin(List<String> parts, boolean sort) {
        if (sort) Collections.sort(parts);
        StringBuilder b = new StringBuilder("{");
        for (int i = 0; i < parts.size(); i++) {
            if (i > 0) b.append(", ");
            b.append(parts.get(i));
        }
        return b.append('}').toString();
    }

    // Sets and maps of ImmutableCollections have a different order in each run; their text is sorted here.
    static String text(Object x) {
        if (x == null) return "null";
        if (x instanceof Object[]) {
            Object[] a = (Object[]) x;
            List<String> parts = new ArrayList<String>();
            for (int i = 0; i < a.length; i++) parts.add(text(a[i]));
            return join(parts);
        }
        if (x instanceof int[]) return Arrays.toString((int[]) x);
        if (x instanceof long[]) return Arrays.toString((long[]) x);
        if (x instanceof double[]) return Arrays.toString((double[]) x);
        String name = x.getClass().getName();
        boolean fixed = name.startsWith("java.util.ImmutableCollections");
        if (x instanceof Map) {
            List<String> parts = new ArrayList<String>();
            for (Object o : ((Map) x).entrySet()) {
                Map.Entry e = (Map.Entry) o;
                parts.add(text(e.getKey()) + "=" + text(e.getValue()));
            }
            return mapJoin(parts, fixed);
        }
        if (x instanceof Set) {
            List<String> parts = new ArrayList<String>();
            for (Object e : (Set) x) parts.add(text(e));
            return join(fixed ? sortParts(parts) : parts);
        }
        if (x instanceof Collection) {
            List<String> parts = new ArrayList<String>();
            for (Object e : (Collection) x) parts.add(text(e));
            return join(parts);
        }
        return String.valueOf(x);
    }

    static List<String> sortParts(List<String> parts) {
        Collections.sort(parts);
        return parts;
    }

    static void add(Object x) {
        String s = text(x);
        if (watching()) System.out.println(" -> " + s);
        sums[method] = sums[method] * 31 + s.hashCode();
    }

    static String fail(RuntimeException e) {
        if (e instanceof NullPointerException) return e.getClass().getName();
        // The rest names the loaders of the classes.
        if (e instanceof ClassCastException) return e.getMessage().substring(0, e.getMessage().indexOf('('));
        return e.toString();
    }

    static void called(Object... xs) {
        calls++;
        add("call " + text(xs));
        if (calls == failAt) throw new IllegalStateException("call " + calls);
        if (calls == changeAt) {
            if (busy != null) {
                if (changeAdd) busy.add(changeValue);
                else if (!busy.isEmpty()) {
                    Iterator<Object> it = busy.iterator();
                    if (it.hasNext()) {
                        it.next();
                        it.remove();
                    }
                }
            } else if (busyLongs != null && busyLongs.length > 0) {
                busyLongs[calls % busyLongs.length] = (calls * 17L) % 19 - 9;
            } else if (busyDoubles != null && busyDoubles.length > 0) {
                busyDoubles[calls % busyDoubles.length] = (calls % 7) / 2.0;
            }
        }
    }

    static class MKey implements Comparable<MKey> {
        final int key, id = nextKey++;

        MKey(int key) {
            this.key = key;
        }

        public int compareTo(MKey o) {
            add("n(" + this + "," + o + ")");
            return Integer.compare(key, o.key);
        }

        public boolean equals(Object o) {
            int other = o instanceof MKey ? ((MKey) o).id : -1;
            add("e(" + id + "," + other + ")");
            return o instanceof MKey && ((MKey) o).key == key;
        }

        public int hashCode() {
            add("h(" + id + ")");
            return key * 31 + 7;
        }

        public String toString() {
            return "k" + key + "#" + id;
        }
    }

    static int score(Object x) {
        if (x == null) return -1;
        if (x instanceof Integer) return ((Integer) x).intValue();
        if (x instanceof MKey) return ((MKey) x).key;
        if (x instanceof String) return ((String) x).length();
        if (x instanceof Boolean) return ((Boolean) x).booleanValue() ? 1 : 0;
        return String.valueOf(x).length();
    }

    static int mod3(int x) {
        return ((x % 3) + 3) % 3;
    }

    // ----- Long and Double functions ----------------------------------------------------------------

    static LongPredicate longPred(final String tag, final int mode) {
        return x -> {
            called(tag, Long.valueOf(x));
            int c = calls;
            if (mode == 0) return (x + c) % 2 == 0;
            if (mode == 1) return x > 0;
            if (mode == 2) return (x + c) % 3 == 0;
            return c % 2 == 0;
        };
    }

    static LongUnaryOperator longOp(final String tag, final int mode) {
        return x -> {
            called(tag, Long.valueOf(x));
            int c = calls;
            if (mode == 0) return x + c;
            if (mode == 1) return x * 3 - c;
            if (mode == 2) return -x;
            return x ^ c;
        };
    }

    static LongConsumer longConsumer(final String tag) {
        return x -> called(tag, Long.valueOf(x));
    }

    static LongBinaryOperator longBinary(final String tag, final int mode) {
        return (a, b) -> {
            called(tag, Long.valueOf(a), Long.valueOf(b));
            int c = calls;
            if (mode == 0) return a + b;
            if (mode == 1) return a > b ? a : b;
            if (mode == 2) return a - b;
            return (a ^ b) + c;
        };
    }

    static LongSupplier longSupplier(final String tag) {
        return () -> {
            called(tag);
            return (calls * 7L) % 13 - 6;
        };
    }

    static DoublePredicate doublePred(final String tag, final int mode) {
        return x -> {
            called(tag, Double.valueOf(x));
            int c = calls;
            if (mode == 0) return (Double.doubleToLongBits(x) + c) % 2 == 0;
            if (mode == 1) return x > 0;
            if (mode == 2) return (Double.doubleToLongBits(x) + c) % 3 == 0;
            return c % 2 == 0;
        };
    }

    static DoubleUnaryOperator doubleOp(final String tag, final int mode) {
        return x -> {
            called(tag, Double.valueOf(x));
            int c = calls;
            if (mode == 0) return x + c;
            if (mode == 1) return x * 2.0 - c;
            if (mode == 2) return -x;
            return x / 2.0;
        };
    }

    static DoubleConsumer doubleConsumer(final String tag) {
        return x -> called(tag, Double.valueOf(x));
    }

    static DoubleBinaryOperator doubleBinary(final String tag, final int mode) {
        return (a, b) -> {
            called(tag, Double.valueOf(a), Double.valueOf(b));
            int c = calls;
            if (mode == 0) return a + b;
            if (mode == 1) return Math.max(a, b);
            if (mode == 2) return a - b;
            return a * 2.0 + b + c;
        };
    }

    static DoubleSupplier doubleSupplier(final String tag) {
        return () -> {
            called(tag);
            return (calls % 7) / 2.0 - 1.0;
        };
    }

    static LongPredicate maybeLongPred(String tag) {
        return random(25) == 0 ? null : longPred(tag, random(4));
    }

    static LongUnaryOperator maybeLongOp(String tag) {
        return random(25) == 0 ? null : longOp(tag, random(4));
    }

    static LongConsumer maybeLongConsumer(String tag) {
        return random(25) == 0 ? null : longConsumer(tag);
    }

    static LongBinaryOperator maybeLongBinary(String tag) {
        return random(25) == 0 ? null : longBinary(tag, random(4));
    }

    static DoublePredicate maybeDoublePred(String tag) {
        return random(25) == 0 ? null : doublePred(tag, random(4));
    }

    static DoubleUnaryOperator maybeDoubleOp(String tag) {
        return random(25) == 0 ? null : doubleOp(tag, random(4));
    }

    static DoubleConsumer maybeDoubleConsumer(String tag) {
        return random(25) == 0 ? null : doubleConsumer(tag);
    }

    static DoubleBinaryOperator maybeDoubleBinary(String tag) {
        return random(25) == 0 ? null : doubleBinary(tag, random(4));
    }

    static long longValue() {
        int r = random(20);
        if (r == 0) return Long.MIN_VALUE;
        if (r == 1) return Long.MAX_VALUE;
        if (r == 2) return 0L;
        if (r == 3) return 1000000000000L + random(9);
        return random(17) - 8;
    }

    static double doubleValue() {
        int r = random(20);
        if (r == 0) return Double.NaN;
        if (r == 1) return Double.POSITIVE_INFINITY;
        if (r == 2) return Double.NEGATIVE_INFINITY;
        if (r == 3) return -0.0;
        if (r == 4) return 0.0;
        if (r == 5) return 1e16;
        if (r == 6) return 1.0 / 3.0;
        return (random(25) - 12) / 4.0;
    }

    static long[] longArray(int n) {
        long[] a = new long[n];
        for (int i = 0; i < n; i++) a[i] = longValue();
        return a;
    }

    static double[] doubleArray(int n) {
        double[] a = new double[n];
        for (int i = 0; i < n; i++) a[i] = doubleValue();
        return a;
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

    // ----- LongStream and DoubleStream chains -------------------------------------------------------

    static final int[] SAFE_STEPS = { 1, 6, 7, 8, 9, 11, 12, 13, 14 };

    static void buildLongSource() {
        int which = random(10);
        switch (which) {
            case 0: {
                long[] a = longArray(random(5));
                if (a.length == 1) longs = LongStream.of(a[0]);
                else longs = LongStream.of(a);
                planned("LongStream.of");
                break;
            }
            case 1: {
                long a = random(11) - 5;
                longs = LongStream.range(a, a + random(9) - 2);
                planned("LongStream.range");
                break;
            }
            case 2: {
                long a = random(11) - 5;
                longs = LongStream.rangeClosed(a, a + random(9) - 2);
                planned("LongStream.rangeClosed");
                break;
            }
            case 3: {
                longs = LongStream.iterate(longValue(), longOp("liter", random(4)));
                sourceInfinite = true;
                planned("LongStream.iterate2");
                break;
            }
            case 4: {
                longs = LongStream.iterate(longValue(), longPred("lhas", random(4)), longOp("lnext", random(4)));
                sourceInfinite = true;
                planned("LongStream.iterate3");
                break;
            }
            case 5: {
                longs = LongStream.generate(longSupplier("lgen"));
                sourceInfinite = true;
                planned("LongStream.generate");
                break;
            }
            case 6: {
                longs = LongStream.concat(finiteLong(1), finiteLong(1));
                planned("LongStream.concat");
                break;
            }
            case 7: {
                LongStream.Builder b = LongStream.builder();
                for (int i = random(5); i > 0; i--) b.add(longValue());
                longs = b.build();
                planned("LongStream.builder");
                break;
            }
            case 8: {
                long[] a = longArray(random(5) == 0 ? random(15) : random(6));
                busyLongs = a;
                longs = Arrays.stream(a);
                planned("Arrays.stream(long)");
                break;
            }
            default: {
                long[] a = longArray(random(7));
                busyLongs = a;
                int from = random(a.length + 1);
                int to = from + random(a.length - from + 1);
                longs = Arrays.stream(a, from, to);
                planned("Arrays.stream(long) range");
                break;
            }
        }
    }

    static void buildDoubleSource() {
        int which = random(8);
        switch (which) {
            case 0: {
                double[] a = doubleArray(random(5));
                if (a.length == 1) doubles = DoubleStream.of(a[0]);
                else doubles = DoubleStream.of(a);
                planned("DoubleStream.of");
                break;
            }
            case 1: {
                doubles = DoubleStream.iterate(doubleValue(), doubleOp("diter", random(4)));
                sourceInfinite = true;
                planned("DoubleStream.iterate2");
                break;
            }
            case 2: {
                doubles = DoubleStream.iterate(doubleValue(), doublePred("dhas", random(4)), doubleOp("dnext", random(4)));
                sourceInfinite = true;
                planned("DoubleStream.iterate3");
                break;
            }
            case 3: {
                doubles = DoubleStream.generate(doubleSupplier("dgen"));
                sourceInfinite = true;
                planned("DoubleStream.generate");
                break;
            }
            case 4: {
                doubles = DoubleStream.concat(finiteDouble(1), finiteDouble(1));
                planned("DoubleStream.concat");
                break;
            }
            case 5: {
                DoubleStream.Builder b = DoubleStream.builder();
                for (int i = random(5); i > 0; i--) b.add(doubleValue());
                doubles = b.build();
                planned("DoubleStream.builder");
                break;
            }
            case 6: {
                double[] a = doubleArray(random(5) == 0 ? random(15) : random(6));
                busyDoubles = a;
                doubles = Arrays.stream(a);
                planned("Arrays.stream(double)");
                break;
            }
            default: {
                double[] a = doubleArray(random(7));
                busyDoubles = a;
                int from = random(a.length + 1);
                int to = from + random(a.length - from + 1);
                doubles = Arrays.stream(a, from, to);
                planned("Arrays.stream(double) range");
                break;
            }
        }
    }

    static LongStream finiteLong(int depth) {
        LongStream s;
        int src = random(3);
        if (src == 0) s = LongStream.of(longArray(random(4)));
        else if (src == 1) {
            long a = random(9) - 4;
            s = LongStream.range(a, a + random(5));
        } else s = LongStream.empty();
        if (depth > 0 && random(4) == 0) s = LongStream.concat(finiteLong(depth - 1), finiteLong(depth - 1));
        for (int i = random(3); i > 0; i--) {
            int st = random(9);
            if (st == 0) s = s.filter(longPred("cpred", random(4)));
            else if (st == 1) s = s.map(longOp("cmap", random(4)));
            else if (st == 2) s = s.limit(random(4));
            else if (st == 3) s = s.skip(random(3));
            else if (st == 4) s = s.sorted();
            else if (st == 5) s = s.distinct();
            else if (st == 6) s = s.peek(longConsumer("cpeek"));
            else if (st == 7) s = s.flatMap(x -> LongStream.of(x, x + 1));
            else s = s.mapMulti((x, out) -> {
                out.accept(x);
                out.accept(x - 1);
            });
        }
        return s;
    }

    static DoubleStream finiteDouble(int depth) {
        DoubleStream s;
        int src = random(3);
        if (src == 0) s = DoubleStream.of(doubleArray(random(4)));
        else if (src == 1) {
            double a = random(9) - 4;
            s = DoubleStream.iterate(a, x -> x + 1.0).limit(random(5));
        } else s = DoubleStream.empty();
        if (depth > 0 && random(4) == 0) s = DoubleStream.concat(finiteDouble(depth - 1), finiteDouble(depth - 1));
        for (int i = random(3); i > 0; i--) {
            int st = random(9);
            if (st == 0) s = s.filter(doublePred("cpred", random(4)));
            else if (st == 1) s = s.map(doubleOp("cmap", random(4)));
            else if (st == 2) s = s.limit(random(4));
            else if (st == 3) s = s.skip(random(3));
            else if (st == 4) s = s.sorted();
            else if (st == 5) s = s.distinct();
            else if (st == 6) s = s.peek(doubleConsumer("cpeek"));
            else if (st == 7) s = s.flatMap(x -> DoubleStream.of(x, x + 0.5));
            else s = s.mapMulti((x, out) -> {
                out.accept(x);
                out.accept(x - 0.5);
            });
        }
        return s;
    }

    static int chooseStepCount(boolean infinite) {
        int n = random(7);
        if (infinite && n == 0) n = 1;
        return n;
    }

    static void longStep(int code) {
        switch (code) {
            case 0: planned("filter"); longs = longs.filter(maybeLongPred("lfilter")); break;
            case 1: planned("map"); longs = longs.map(maybeLongOp("lmap")); break;
            case 2: planned("flatMap");
                if (random(30) == 0) longs = longs.flatMap(null);
                else longs = longs.flatMap(x -> {
                    called("lflat", Long.valueOf(x));
                    int k = calls % 4;
                    if (k == 0) return null;
                    if (k == 1) return LongStream.empty();
                    return LongStream.of(x, x + k);
                });
                break;
            case 3: planned("mapMulti");
                if (random(30) == 0) longs = longs.mapMulti(null);
                else longs = longs.mapMulti((x, out) -> {
                    called("lmulti", Long.valueOf(x));
                    for (int i = 0; i < calls % 4; i++) out.accept(x + i);
                });
                break;
            case 4: planned("distinct"); longs = longs.distinct(); break;
            case 5: planned("sorted"); longs = longs.sorted(); break;
            case 6: planned("peek"); longs = longs.peek(maybeLongConsumer("lpeek")); break;
            case 7: { long k = limitArg(); planned("limit " + k); longs = longs.limit(k); break; }
            case 8: { long k = skipArg(); planned("skip " + k); longs = longs.skip(k); break; }
            case 9: planned("takeWhile"); longs = longs.takeWhile(maybeLongPred("ltake")); break;
            case 10: planned("dropWhile"); longs = longs.dropWhile(maybeLongPred("ldrop")); break;
            case 11: planned("parallel"); longs = longs.parallel(); parallelState = true; add("par " + longs.isParallel()); break;
            case 12: planned("sequential"); longs = longs.sequential(); parallelState = false; add("par " + longs.isParallel()); break;
            case 13: planned("unordered"); longs = longs.unordered(); add("par " + longs.isParallel()); break;
            default: planned("onClose");
                Runnable h = random(30) == 0 ? null : closer(closeId++, random(10) == 0);
                longs = longs.onClose(h);
                break;
        }
    }

    static void doubleStep(int code) {
        switch (code) {
            case 0: planned("filter"); doubles = doubles.filter(maybeDoublePred("dfilter")); break;
            case 1: planned("map"); doubles = doubles.map(maybeDoubleOp("dmap")); break;
            case 2: planned("flatMap");
                if (random(30) == 0) doubles = doubles.flatMap(null);
                else doubles = doubles.flatMap(x -> {
                    called("dflat", Double.valueOf(x));
                    int k = calls % 4;
                    if (k == 0) return null;
                    if (k == 1) return DoubleStream.empty();
                    return DoubleStream.of(x, x + k);
                });
                break;
            case 3: planned("mapMulti");
                if (random(30) == 0) doubles = doubles.mapMulti(null);
                else doubles = doubles.mapMulti((x, out) -> {
                    called("dmulti", Double.valueOf(x));
                    for (int i = 0; i < calls % 4; i++) out.accept(x + i);
                });
                break;
            case 4: planned("distinct"); doubles = doubles.distinct(); break;
            case 5: planned("sorted"); doubles = doubles.sorted(); break;
            case 6: planned("peek"); doubles = doubles.peek(maybeDoubleConsumer("dpeek")); break;
            case 7: { long k = limitArg(); planned("limit " + k); doubles = doubles.limit(k); break; }
            case 8: { long k = skipArg(); planned("skip " + k); doubles = doubles.skip(k); break; }
            case 9: planned("takeWhile"); doubles = doubles.takeWhile(maybeDoublePred("dtake")); break;
            case 10: planned("dropWhile"); doubles = doubles.dropWhile(maybeDoublePred("ddrop")); break;
            case 11: planned("parallel"); doubles = doubles.parallel(); parallelState = true; add("par " + doubles.isParallel()); break;
            case 12: planned("sequential"); doubles = doubles.sequential(); parallelState = false; add("par " + doubles.isParallel()); break;
            case 13: planned("unordered"); doubles = doubles.unordered(); add("par " + doubles.isParallel()); break;
            default: planned("onClose");
                Runnable h = random(30) == 0 ? null : closer(closeId++, random(10) == 0);
                doubles = doubles.onClose(h);
                break;
        }
    }

    static void buildLongSteps() {
        int count = chooseStepCount(sourceInfinite);
        boolean limited = !sourceInfinite;
        for (int i = 0; i < count; i++) {
            boolean last = i == count - 1;
            int code;
            if (sourceInfinite && !limited && last) code = 7;
            else if (sourceInfinite && !limited) code = SAFE_STEPS[random(SAFE_STEPS.length)];
            else code = random(STEPS);
            if (code == 7) limited = true;
            longStep(code);
        }
    }

    static void buildDoubleSteps() {
        int count = chooseStepCount(sourceInfinite);
        boolean limited = !sourceInfinite;
        for (int i = 0; i < count; i++) {
            boolean last = i == count - 1;
            int code;
            if (sourceInfinite && !limited && last) code = 7;
            else if (sourceInfinite && !limited) code = SAFE_STEPS[random(SAFE_STEPS.length)];
            else code = random(STEPS);
            if (code == 7) limited = true;
            doubleStep(code);
        }
    }

    static void walkIterator(Iterator<?> it) {
        int n = 1 + random(10);
        for (int i = 0; i < n; i++) {
            if (random(2) == 0) add(Boolean.valueOf(it.hasNext()));
            else add(it.next());
            if (random(4) == 0) break;
        }
        if (random(8) == 0) add(Boolean.valueOf(it.hasNext()));
    }

    static void runLongEnd(int e) {
        switch (e) {
            case 0: longs.forEach(maybeLongConsumer("leach")); break;
            case 1: longs.forEachOrdered(maybeLongConsumer("lordered")); break;
            case 2: add(longs.toArray()); break;
            case 3: add(longs.reduce(maybeLongBinary("lred"))); break;
            case 4: add(longs.reduce(longValue(), maybeLongBinary("lred2"))); break;
            case 5: {
                Supplier<Object> sup = random(30) == 0 ? null : () -> { called("sup"); return new ArrayList<Object>(); };
                ObjLongConsumer<Object> acc = random(30) == 0 ? null : (a, x) -> { called("acc", a, Long.valueOf(x)); ((ArrayList<Object>) a).add(Long.valueOf(x)); };
                BiConsumer<Object, Object> comb = random(30) == 0 ? null : (a, b) -> { called("comb", a, b); ((ArrayList<Object>) a).addAll((ArrayList<Object>) b); };
                add(longs.collect(sup, acc, comb));
                break;
            }
            case 6: add(longs.sum()); break;
            case 7: add(longs.min()); break;
            case 8: add(longs.max()); break;
            case 9: add(longs.count()); break;
            case 10: add(longs.average()); break;
            case 11: add(longs.summaryStatistics()); break;
            case 12: add(longs.anyMatch(maybeLongPred("lany"))); break;
            case 13: add(longs.allMatch(maybeLongPred("lall"))); break;
            case 14: add(longs.noneMatch(maybeLongPred("lnone"))); break;
            case 15: add(longs.findFirst()); break;
            case 16: add(longs.findAny()); break;
            case 17: walkIterator(longs.iterator()); break;
            case 18: longs.close(); longs.close(); add("closed"); break;
            default: {
                int how = random(3);
                add(longs.count());
                if (how == 0) add(longs.count());
                else if (how == 1) { longs = longs.map(x -> x); add("mapped"); }
                else { Iterator<Long> it = longs.iterator(); add("iter"); }
                break;
            }
        }
    }

    static void runDoubleEnd(int e) {
        switch (e) {
            case 0: doubles.forEach(maybeDoubleConsumer("deach")); break;
            case 1: doubles.forEachOrdered(maybeDoubleConsumer("dordered")); break;
            case 2: add(doubles.toArray()); break;
            case 3: add(doubles.reduce(maybeDoubleBinary("dred"))); break;
            case 4: add(doubles.reduce(doubleValue(), maybeDoubleBinary("dred2"))); break;
            case 5: {
                Supplier<Object> sup = random(30) == 0 ? null : () -> { called("sup"); return new ArrayList<Object>(); };
                ObjDoubleConsumer<Object> acc = random(30) == 0 ? null : (a, x) -> { called("acc", a, Double.valueOf(x)); ((ArrayList<Object>) a).add(Double.valueOf(x)); };
                BiConsumer<Object, Object> comb = random(30) == 0 ? null : (a, b) -> { called("comb", a, b); ((ArrayList<Object>) a).addAll((ArrayList<Object>) b); };
                add(doubles.collect(sup, acc, comb));
                break;
            }
            case 6: add(doubles.sum()); break;
            case 7: add(doubles.min()); break;
            case 8: add(doubles.max()); break;
            case 9: add(doubles.count()); break;
            case 10: add(doubles.average()); break;
            case 11: add(doubles.summaryStatistics()); break;
            case 12: add(doubles.anyMatch(maybeDoublePred("dany"))); break;
            case 13: add(doubles.allMatch(maybeDoublePred("dall"))); break;
            case 14: add(doubles.noneMatch(maybeDoublePred("dnone"))); break;
            case 15: add(doubles.findFirst()); break;
            case 16: add(doubles.findAny()); break;
            case 17: walkIterator(doubles.iterator()); break;
            case 18: doubles.close(); doubles.close(); add("closed"); break;
            default: {
                int how = random(3);
                add(doubles.count());
                if (how == 0) add(doubles.count());
                else if (how == 1) { doubles = doubles.map(x -> x); add("mapped"); }
                else { Iterator<Double> it = doubles.iterator(); add("iter"); }
                break;
            }
        }
    }

    // ----- Collectors -------------------------------------------------------------------------------

    static Object collElement() {
        int r = random(20);
        if (r == 0) return null;
        if (r < 11) return "s" + random(5);
        if (r < 16) return Integer.valueOf(random(5));
        if (r < 19) return new MKey(random(3));
        return Boolean.valueOf(random(2) == 0);
    }

    static Predicate<Object> testFn(final String tag, final int mode) {
        return x -> {
            called(tag, x);
            int c = calls, s = score(x);
            if (mode == 0) return (s + c) % 2 == 0;
            if (mode == 1) return s > 0;
            if (mode == 2) return (s + c) % 3 == 0;
            return c % 2 == 0;
        };
    }

    static Predicate<Object> maybeTest(String tag) {
        return random(25) == 0 ? null : testFn(tag, random(4));
    }

    static Function<Object, Object> keyFn(final String tag, final int mode) {
        return x -> {
            called(tag, x);
            int s = score(x), c = calls;
            if (mode == 0) return "g" + mod3(s);
            if (mode == 1) return Integer.valueOf(mod3(s + c));
            if (mode == 2) return new MKey(mod3(s));
            if (mode == 3) return mod3(s) == 0 ? "zero" : "other";
            return s > 0 ? "pos" : "nonpos";
        };
    }

    static Function<Object, Object> valueFn(final String tag, final int mode) {
        return x -> {
            called(tag, x);
            int s = score(x), c = calls;
            if (mode == 0) return Integer.valueOf(s + c);
            if (mode == 1) return "v" + s;
            if (mode == 2) return (s + c) % 4 == 0 ? null : Integer.valueOf(s);
            if (mode == 3) return new MKey(mod3(s));
            return x;
        };
    }

    static Function<Object, Object> maybeValue(String tag) {
        return random(25) == 0 ? null : valueFn(tag, random(5));
    }

    static ToIntFunction<Object> intFn(final String tag, final int mode) {
        return x -> {
            called(tag, x);
            int s = score(x);
            if (mode == 0) return s + calls;
            if (mode == 1) return s * 2 - calls;
            return calls;
        };
    }

    static ToLongFunction<Object> longFn(final String tag, final int mode) {
        return x -> {
            called(tag, x);
            int s = score(x);
            if (mode == 0) return (long) s * 100000L + calls;
            if (mode == 1) return s - calls;
            return calls * 7L;
        };
    }

    static ToDoubleFunction<Object> doubleFn(final String tag, final int mode) {
        return x -> {
            called(tag, x);
            int s = score(x), c = calls;
            if (mode == 0) return (s + c) / 4.0;
            if (mode == 1) return s * 0.5 - c;
            if (mode == 2) return s == 3 ? Double.NaN : (s + 1) / 2.0;
            if (mode == 3) return c % 5 == 0 ? Double.POSITIVE_INFINITY : s / 2.0;
            return -0.0;
        };
    }

    static Comparator<Object> cmpFn(final String tag, final int mode) {
        return (a, b) -> {
            called(tag, a, b);
            if (mode == 3) return 0;
            int sa = a == null ? -1 : score(a) + (a instanceof String ? ((String) a).length() * 10 : 0);
            int sb = b == null ? -1 : score(b) + (b instanceof String ? ((String) b).length() * 10 : 0);
            int c = Integer.compare(sa, sb);
            if (mode == 0) return c;
            if (mode == 1) return -c;
            if (a == null && b == null) return 0;
            if (a == null) return -1;
            if (b == null) return 1;
            return c != 0 ? c : String.valueOf(a).compareTo(String.valueOf(b));
        };
    }

    static Comparator<Object> maybeCmp(String tag) {
        return random(25) == 0 ? null : cmpFn(tag, random(4));
    }

    static BinaryOperator<Object> mergeFn(final String tag, final int mode) {
        return (a, b) -> {
            called(tag, a, b);
            int s = score(a) + score(b), c = calls;
            if (mode == 0) return b;
            if (mode == 1) return Integer.valueOf(s + c);
            if (mode == 2) return (s + c) % 5 == 0 ? null : a;
            return "m" + s + ":" + c;
        };
    }

    static BinaryOperator<Object> maybeMerge(String tag) {
        return random(25) == 0 ? null : mergeFn(tag, random(4));
    }

    static BiFunction<Object, Object, Object> mergerFn(final String tag) {
        return (a, b) -> {
            called(tag, a, b);
            int s = score(a) + score(b);
            if (s % 3 == 0) return "t:" + text(a) + ":" + text(b);
            if (s % 3 == 1) return Integer.valueOf(s + calls);
            return (s + calls) % 5 == 0 ? null : a;
        };
    }

    static Function<Object, Object> finisherFn(final String tag) {
        return a -> {
            called(tag, a);
            if (calls % 4 == 0) return "f:" + text(a);
            if (calls % 4 == 1) return Integer.valueOf(score(a));
            if (calls % 4 == 2) return null;
            return a;
        };
    }

    static Function<Object, Object> flatMapper(final String tag) {
        return x -> {
            called(tag, x);
            int k = calls % 4;
            if (k == 0) return null;
            if (k == 1) return Stream.empty();
            if (k == 2) return Stream.ofNullable(x);
            return Stream.of(Integer.valueOf(score(x)), "f" + calls);
        };
    }

    static Supplier<Object> collSupplier(final String tag, final int mode) {
        return () -> {
            called(tag);
            if (mode == 0) return new ArrayList<Object>();
            if (mode == 1) return new LinkedList<Object>();
            if (mode == 2) return new HashSet<Object>();
            if (mode == 3) return new LinkedHashSet<Object>();
            if (mode == 4) return new TreeSet<Object>();
            return new ArrayDeque<Object>();
        };
    }

    static Supplier<Object> mapSupplier(final String tag, final int mode) {
        return () -> {
            called(tag);
            if (mode == 0) return new HashMap<Object, Object>();
            if (mode == 1) return new LinkedHashMap<Object, Object>();
            return new TreeMap<Object, Object>();
        };
    }

    static String smallText() {
        switch (random(6)) {
            case 0: return "";
            case 1: return ",";
            case 2: return "-";
            case 3: return "|";
            case 4: return "(";
            default: return ")";
        }
    }

    static Collector makeCollector(int depth) {
        if (depth > 0) {
            int w = random(12);
            if (w < 2) {
                planned("mapping");
                return Collectors.mapping((Function) valueFn("mapk", random(5)), (Collector) makeCollector(depth - 1));
            }
            if (w < 3) {
                planned("flatMapping");
                return Collectors.flatMapping((Function) flatMapper("flatm"), (Collector) makeCollector(depth - 1));
            }
            if (w < 5) {
                planned("filtering");
                return Collectors.filtering((Predicate) testFn("filt", random(4)), (Collector) makeCollector(depth - 1));
            }
            if (w < 6) {
                planned("collectingAndThen");
                return Collectors.collectingAndThen((Collector) makeCollector(depth - 1), (Function) finisherFn("fin"));
            }
            if (w < 7) {
                planned("teeing");
                Collector a = makeCollector(depth - 1), b = makeCollector(depth - 1);
                return Collectors.teeing((Collector) a, (Collector) b, (BiFunction) mergerFn("tee"));
            }
            if (w < 9) {
                int g = random(3);
                if (g == 0) {
                    planned("groupingBy");
                    return Collectors.groupingBy((Function) keyFn("group", random(5)));
                }
                if (g == 1) {
                    planned("groupingBy");
                    return Collectors.groupingBy((Function) keyFn("group", random(5)), (Collector) makeCollector(depth - 1));
                }
                planned("groupingBy");
                return Collectors.groupingBy((Function) keyFn("group", random(5)), (Supplier) mapSupplier("msup", random(3)),
                    (Collector) makeCollector(depth - 1));
            }
            if (w < 10) {
                planned("partitioningBy");
                if (random(2) == 0) return Collectors.partitioningBy((Predicate) testFn("part", random(4)));
                return Collectors.partitioningBy((Predicate) testFn("part", random(4)), (Collector) makeCollector(depth - 1));
            }
        }
        int c = random(28);
        switch (c) {
            case 0: planned("toList"); return Collectors.toList();
            case 1: planned("toSet"); return Collectors.toSet();
            case 2: planned("toCollection"); return Collectors.toCollection((Supplier) collSupplier("sup", random(6)));
            case 3: planned("toUnmodifiableList"); return Collectors.toUnmodifiableList();
            case 4: planned("toUnmodifiableSet"); return Collectors.toUnmodifiableSet();
            case 5:
                planned("toMap2");
                return Collectors.toMap((Function) keyFn("k", random(5)), (Function) valueFn("v", random(5)));
            case 6:
                planned("toMap3");
                return Collectors.toMap((Function) keyFn("k", random(5)), (Function) valueFn("v", random(5)),
                    (BinaryOperator) mergeFn("m", random(4)));
            case 7:
                planned("toMap4");
                return Collectors.toMap((Function) keyFn("k", random(5)), (Function) valueFn("v", random(5)),
                    (BinaryOperator) mergeFn("m", random(4)), (Supplier) mapSupplier("msup", random(3)));
            case 8:
                planned("toUnmodifiableMap2");
                return Collectors.toUnmodifiableMap((Function) keyFn("k", random(5)), (Function) valueFn("v", random(5)));
            case 9:
                planned("toUnmodifiableMap3");
                return Collectors.toUnmodifiableMap((Function) keyFn("k", random(5)), (Function) valueFn("v", random(5)),
                    (BinaryOperator) mergeFn("m", random(4)));
            case 10: planned("joining"); return Collectors.joining();
            case 11: planned("joining1"); return Collectors.joining((CharSequence) smallText());
            case 12: planned("joining3");
                return Collectors.joining((CharSequence) smallText(), (CharSequence) smallText(), (CharSequence) smallText());
            case 13: planned("counting"); return Collectors.counting();
            case 14: planned("minBy"); return Collectors.minBy((Comparator) cmpFn("cmp", random(4)));
            case 15: planned("maxBy"); return Collectors.maxBy((Comparator) cmpFn("cmp", random(4)));
            case 16: planned("summingInt"); return Collectors.summingInt((ToIntFunction) intFn("si", random(3)));
            case 17: planned("summingLong"); return Collectors.summingLong((ToLongFunction) longFn("sl", random(3)));
            case 18: planned("summingDouble"); return Collectors.summingDouble((ToDoubleFunction) doubleFn("sd", random(5)));
            case 19: planned("averagingInt"); return Collectors.averagingInt((ToIntFunction) intFn("ai", random(3)));
            case 20: planned("averagingLong"); return Collectors.averagingLong((ToLongFunction) longFn("al", random(3)));
            case 21: planned("averagingDouble"); return Collectors.averagingDouble((ToDoubleFunction) doubleFn("ad", random(5)));
            case 22: planned("summarizingInt"); return Collectors.summarizingInt((ToIntFunction) intFn("smi", random(3)));
            case 23: planned("summarizingLong"); return Collectors.summarizingLong((ToLongFunction) longFn("sml", random(3)));
            case 24: planned("summarizingDouble"); return Collectors.summarizingDouble((ToDoubleFunction) doubleFn("smd", random(5)));
            case 25:
                planned("reducing1");
                return Collectors.reducing((BinaryOperator) mergeFn("red", random(4)));
            case 26:
                planned("reducing2");
                return Collectors.reducing((Object) Integer.valueOf(random(5) - 2), (BinaryOperator) mergeFn("red", random(4)));
            default:
                planned("reducing3");
                return Collectors.reducing((Object) (random(2) == 0 ? "" : Integer.valueOf(random(3))),
                    (Function) valueFn("rmap", random(5)), (BinaryOperator) mergeFn("red", random(4)));
        }
    }

    static final int[] COLL_STEPS = { 0, 1, 2, 3, 4, 5, 6 };

    static void buildCollectorSource() {
        ArrayList<Object> l = new ArrayList<Object>();
        for (int i = random(5) == 0 ? random(18) : random(7); i > 0; i--) l.add(collElement());
        busy = l;
        ref = l.stream();
        planned("ArrayList");
        int count = random(4);
        for (int i = 0; i < count; i++) {
            int st = COLL_STEPS[random(COLL_STEPS.length)];
            if (st == 0) { planned("filter"); ref = ref.filter(maybeTest("cfilter")); }
            else if (st == 1) { planned("map"); ref = ref.map(maybeValue("cmap")); }
            else if (st == 2) { planned("peek"); ref = ref.peek(x -> called("cpeek", x)); }
            else if (st == 3) { long k = random(5); planned("limit " + k); ref = ref.limit(k); }
            else if (st == 4) { long k = random(4); planned("skip " + k); ref = ref.skip(k); }
            else if (st == 5) { planned("distinct"); ref = ref.distinct(); }
            else { planned("sorted(cmp)"); ref = ref.sorted(cmpFn("csort", random(4))); }
        }
    }

    // ----- Operations --------------------------------------------------------------------------------

    static void reset() {
        calls = 0;
        failAt = random(12) == 0 ? 1 + random(6) : 0;
        changeAt = random(12) == 0 ? 1 + random(6) : 0;
        changeAdd = random(2) == 0;
        changeValue = random(2) == 0 ? Integer.valueOf(100 + random(9)) : new MKey(20 + random(5));
        busy = null;
        busyLongs = null;
        busyDoubles = null;
        parallelState = false;
        sourceInfinite = false;
        closeId = 0;
        plan.setLength(0);
    }

    static void operation(int index) {
        method = random(3);
        reset();
        if (watching()) System.out.println("operation " + index + " " + method);
        try {
            if (method == 0) {
                buildLongSource();
                buildLongSteps();
                if (parallelState) { longs = longs.sequential(); parallelState = false; }
                lastEnd = random(ENDS);
                planned("end" + lastEnd);
                if (watching()) System.out.println("chain " + plan);
                runLongEnd(lastEnd);
            } else if (method == 1) {
                buildDoubleSource();
                buildDoubleSteps();
                if (parallelState) { doubles = doubles.sequential(); parallelState = false; }
                lastEnd = random(ENDS);
                planned("end" + lastEnd);
                if (watching()) System.out.println("chain " + plan);
                runDoubleEnd(lastEnd);
            } else {
                buildCollectorSource();
                if (parallelState) { ref = ref.sequential(); parallelState = false; }
                Collector c = makeCollector(random(3));
                if (watching()) System.out.println("chain " + plan);
                Object result = ref.collect(c);
                add(result);
            }
        } catch (RuntimeException e) {
            failures[method]++;
            add(fail(e));
        }
        if (busy != null) add(busy);
        else if (busyLongs != null) add(busyLongs);
        else if (busyDoubles != null) add(busyDoubles);
    }

    static int lastEnd;

    public static void main(String[] args) {
        state = Long.parseLong(args[0]);
        int count = Integer.parseInt(args[1]);
        if (args.length > 2) watch = Integer.parseInt(args[2]);
        int block = Math.max(1, count / 10);
        for (int i = 1; i <= count; i++) {
            operation(i);
            if (i % block == 0 || i == count) {
                System.out.println("after " + i);
                for (int j = 0; j < 3; j++) System.out.println(j + " " + sums[j] + " " + failures[j]);
            }
        }
    }
}
