/**
 * Random values through Optional, OptionalInt, OptionalLong, OptionalDouble, PrimitiveIterator and the three summary
 * statistics classes. Prints a sum for each method, and the failures with their messages. Arguments: the seed and
 * the count.
 */
import java.util.*;
import java.util.function.*;

class Values {
    static long state;
    static long[] sums = new long[160];
    static long[] side = new long[4];

    static long random() {
        long z = state += 0x9E3779B97F4A7C15L;
        z = (z ^ z >>> 30) * 0xBF58476D1CE4E5B9L;
        z = (z ^ z >>> 27) * 0x94D049BB133111EBL;
        return z ^ z >>> 31;
    }

    static int random(int n) {
        return (int) ((random() >>> 33) % n);
    }

    static long whole() {
        long r = random();
        switch (random(5)) {
            case 0: return r % 100;
            case 1: return (int) r;
            case 2: return 1L << random(64);
            case 3: return Long.MIN_VALUE + random(3);
            default: return r >> random(64);
        }
    }

    static final double[] SPECIAL = {
        0.0, -0.0, 1.0, -1.0, 0.1, 0.2, 0.3, 1e16, -1e16, 1e-300, Double.MIN_VALUE, -Double.MIN_VALUE,
        Double.MIN_NORMAL, -Double.MIN_NORMAL, Double.MAX_VALUE, -Double.MAX_VALUE, Double.POSITIVE_INFINITY,
        Double.NEGATIVE_INFINITY, Double.NaN, Math.PI, 1e308, -1e308, 3.0, 0.5, 5e-7, -5e-7, 123.456789,
        0.0000005, 0.9999995, 0.1234565, 1e20, 1e-20
    };

    static double real() {
        long r = random();
        switch (random(8)) {
            case 0: return SPECIAL[random(SPECIAL.length)];
            case 1: return Double.longBitsToDouble(r);
            case 2: return (random(2001) - 1000) * 0.1 + random(10) * 1e16;
            case 3: return (r % 2000001) / 1000.0;
            case 4: return r % 2000001 - 1000000;
            case 5: return (r >> 11) * 0x1p-53 * 100;
            case 6: return (random(21) - 10) * 1e15;
            default: return r % 21 - 10;
        }
    }

    static void add(int method, long x) {
        sums[method] = sums[method] * 31 + x;
    }

    static void add(int method, boolean x) {
        add(method, x ? 1L : 0L);
    }

    static void add(int method, double x) {
        add(method, Double.doubleToLongBits(x));
    }

    static void add(int method, String s) {
        add(method, s == null ? -1L : (long) s.length() << 32 ^ s.hashCode());
    }

    static String error(Throwable t) {
        return t.toString();
    }

    static void show(String name, Runnable r) {
        try {
            r.run();
            System.out.println(name + ": ok");
        } catch (Throwable t) {
            System.out.println(name + ": " + error(t));
        }
    }

    static class Val {
        final int x;

        Val(int x) {
            this.x = x;
        }

        public boolean equals(Object o) {
            return o instanceof Val && ((Val) o).x == x;
        }

        public int hashCode() {
            return x * 31 + 7;
        }

        public String toString() {
            return "V" + x;
        }
    }

    static Object value() {
        switch (random(10)) {
            case 0: return null;
            case 1: return Integer.valueOf(random(21) - 10);
            case 2: return Long.valueOf(whole());
            case 3: return Double.valueOf(real());
            case 4: return random(2) == 0 ? "" : "s" + random(100);
            case 5: return Boolean.valueOf(random(2) == 0);
            case 6: return Character.valueOf((char) ('a' + random(26)));
            case 7: return new Val(random(11));
            case 8: return Short.valueOf((short) (random(200) - 100));
            default: return Byte.valueOf((byte) (random(200) - 100));
        }
    }

    static int small() {
        switch (random(8)) {
            case 0: return Integer.MIN_VALUE;
            case 1: return Integer.MAX_VALUE;
            case 2: return 0;
            case 3: return -1;
            default: return random(2001) - 1000;
        }
    }

    static long big() {
        switch (random(8)) {
            case 0: return Long.MIN_VALUE;
            case 1: return Long.MAX_VALUE;
            case 2: return 0L;
            case 3: return -1L;
            default: return whole();
        }
    }

    static Function<Object, Object> function() {
        switch (random(9)) {
            case 0: return x -> null;
            case 1: return x -> x;
            case 2: return x -> { throw new IllegalStateException("function"); };
            case 3: return x -> Integer.valueOf(x == null ? 0 : x.hashCode());
            case 4: return x -> String.valueOf(x);
            case 5: return x -> x instanceof Number ? Double.valueOf(((Number) x).doubleValue()) : x;
            case 6: return x -> random(2) == 0 ? null : new Val(random(5));
            case 7: return x -> Optional.ofNullable(x);
            default: return x -> Boolean.valueOf(x != null);
        }
    }

    static Function<Object, Optional<Object>> optionalFunction() {
        switch (random(8)) {
            case 0: return x -> Optional.empty();
            case 1: return x -> Optional.ofNullable(value());
            case 2: return x -> null;
            case 3: return x -> { throw new IllegalArgumentException("flatMap"); };
            case 4: return x -> Optional.of(x == null ? "none" : x);
            case 5: return x -> Optional.ofNullable(x == null ? null : Integer.valueOf(x.hashCode()));
            case 6: return x -> { throw new IllegalStateException("flatMap2"); };
            default: return x -> Optional.ofNullable(value());
        }
    }

    static Predicate<Object> predicate() {
        switch (random(8)) {
            case 0: return x -> true;
            case 1: return x -> false;
            case 2: return null;
            case 3: return x -> x == null;
            case 4: return x -> x != null && x.hashCode() % 2 == 0;
            case 5: return x -> { throw new IllegalStateException("predicate"); };
            case 6: return x -> x instanceof Number;
            default: return x -> x instanceof String;
        }
    }

    static Supplier<Object> supplier() {
        switch (random(8)) {
            case 0: return () -> null;
            case 1: return () -> value();
            case 2: return () -> { throw new IllegalStateException("supplier"); };
            case 3: return () -> new Val(random(10));
            case 4: return () -> Integer.valueOf(random(20));
            default: return () -> value();
        }
    }

    static Supplier<Optional<Object>> optionalSupplier() {
        switch (random(8)) {
            case 0: return () -> Optional.empty();
            case 1: return () -> Optional.ofNullable(value());
            case 2: return () -> null;
            case 3: return () -> { throw new IllegalStateException("or supplier"); };
            case 4: return () -> Optional.of(new Val(random(10)));
            default: return () -> Optional.ofNullable(value());
        }
    }

    static Supplier<RuntimeException> exceptionSupplier() {
        switch (random(7)) {
            case 0: return () -> new IllegalStateException("thrown");
            case 1: return () -> null;
            case 2: return () -> { throw new IllegalArgumentException("inside"); };
            case 3: return () -> new RuntimeException();
            case 4: return () -> new NoSuchElementException("none");
            default: return () -> new IllegalStateException("again");
        }
    }

    static Consumer<Object> consumer() {
        switch (random(7)) {
            case 0: return x -> side[0] += x == null ? 1 : x.hashCode();
            case 1: return x -> side[1]++;
            case 2: return x -> { throw new IllegalStateException("consumer"); };
            case 3: return x -> side[2] += String.valueOf(x).length();
            case 4: return null;
            case 5: return x -> { throw new IllegalArgumentException("accept"); };
            default: return x -> side[3] ^= x == null ? 0 : x.hashCode();
        }
    }

    static Runnable runnable() {
        switch (random(6)) {
            case 0: return () -> side[1] += 3;
            case 1: return () -> { throw new IllegalStateException("runnable"); };
            case 2: return () -> side[2]--;
            case 3: return null;
            case 4: return () -> { throw new UnsupportedOperationException("run"); };
            default: return () -> side[3] ^= 17;
        }
    }

    static Optional<Object> optional() {
        switch (random(4)) {
            case 0: return Optional.empty();
            case 1: return Optional.ofNullable(value());
            case 2:
                try {
                    return Optional.of(value());
                } catch (Throwable t) {
                    add(14, error(t));
                    return Optional.empty();
                }
            default: return random(2) == 0 ? Optional.of(new Val(random(6))) : Optional.of("fixed");
        }
    }

    static void optionalRandom() {
        Optional<Object> o = optional();
        try {
            add(1, String.valueOf(o.get()));
        } catch (Throwable t) {
            add(1, error(t));
        }
        add(2, o.isPresent());
        add(2, o.isEmpty());
        try {
            o.ifPresent(consumer());
            add(3, side[0]);
        } catch (Throwable t) {
            add(3, error(t));
        }
        try {
            o.ifPresentOrElse(consumer(), runnable());
            add(4, side[0] + side[1] * 3 + side[2] * 7);
        } catch (Throwable t) {
            add(4, error(t));
        }
        try {
            add(5, String.valueOf(o.filter(predicate())));
        } catch (Throwable t) {
            add(5, error(t));
        }
        try {
            add(6, String.valueOf(o.map(function())));
        } catch (Throwable t) {
            add(6, error(t));
        }
        try {
            add(7, String.valueOf(o.flatMap(optionalFunction())));
        } catch (Throwable t) {
            add(7, error(t));
        }
        try {
            add(8, String.valueOf(o.or(optionalSupplier())));
        } catch (Throwable t) {
            add(8, error(t));
        }
        try {
            add(9, String.valueOf(o.orElse(value())));
            add(9, String.valueOf(o.orElseGet(supplier())));
        } catch (Throwable t) {
            add(9, error(t));
        }
        try {
            add(10, String.valueOf(o.orElseThrow()));
        } catch (Throwable t) {
            add(10, error(t));
        }
        try {
            add(10, String.valueOf(o.orElseThrow(exceptionSupplier())));
        } catch (Throwable t) {
            add(10, error(t));
        }
        Optional<Object> other = optional();
        add(11, o.equals(other));
        add(11, o.equals(null));
        add(11, o.equals(value()));
        add(12, o.hashCode());
        add(13, o.toString());
    }

    static void optionalIntRandom() {
        int x = small();
        OptionalInt o = random(3) == 0 ? OptionalInt.empty() : OptionalInt.of(x);
        try {
            add(20, o.getAsInt());
        } catch (Throwable t) {
            add(20, error(t));
        }
        add(21, o.isPresent());
        add(21, o.isEmpty());
        try {
            o.ifPresent(v -> side[0] += v);
            add(22, side[0]);
        } catch (Throwable t) {
            add(22, error(t));
        }
        try {
            if (random(2) == 0) o.ifPresent(v -> { throw new IllegalStateException("int accept"); });
            add(23, side[0]);
        } catch (Throwable t) {
            add(23, error(t));
        }
        try {
            if (random(2) == 0) o.ifPresentOrElse(v -> side[0] += v, () -> side[1] += 5);
            else o.ifPresentOrElse(v -> { throw new IllegalArgumentException("int then"); }, () -> { throw new IllegalStateException("int else"); });
            add(24, side[0] + side[1] * 3);
        } catch (Throwable t) {
            add(24, error(t));
        }
        add(25, o.orElse(small()));
        try {
            add(25, o.orElseGet(random(4) == 0 ? null : () -> random(5) == 0 ? (throwInt()) : small()));
        } catch (Throwable t) {
            add(25, error(t));
        }
        try {
            add(26, o.orElseThrow());
        } catch (Throwable t) {
            add(26, error(t));
        }
        try {
            add(26, o.orElseThrow(random(4) == 0 ? null : () -> new IllegalStateException("int throw")));
        } catch (Throwable t) {
            add(26, error(t));
        }
        add(27, o.equals(random(2) == 0 ? OptionalInt.empty() : OptionalInt.of(x)));
        add(27, o.equals(Integer.valueOf(x)));
        add(27, o.equals(null));
        add(28, o.hashCode());
        add(29, o.toString());
    }

    static int throwInt() {
        throw new IllegalStateException("int supplier");
    }

    static void optionalLongRandom() {
        long x = big();
        OptionalLong o = random(3) == 0 ? OptionalLong.empty() : OptionalLong.of(x);
        try {
            add(35, o.getAsLong());
        } catch (Throwable t) {
            add(35, error(t));
        }
        add(36, o.isPresent());
        add(36, o.isEmpty());
        try {
            o.ifPresent(v -> side[0] += v);
            add(37, side[0]);
        } catch (Throwable t) {
            add(37, error(t));
        }
        try {
            if (random(2) == 0) o.ifPresent(v -> { throw new IllegalStateException("long accept"); });
            add(38, side[0]);
        } catch (Throwable t) {
            add(38, error(t));
        }
        try {
            if (random(2) == 0) o.ifPresentOrElse(v -> side[0] += v, () -> side[1] += 5);
            else o.ifPresentOrElse(v -> { throw new IllegalArgumentException("long then"); }, () -> { throw new IllegalStateException("long else"); });
            add(39, side[0] + side[1] * 3);
        } catch (Throwable t) {
            add(39, error(t));
        }
        add(40, o.orElse(big()));
        try {
            add(40, o.orElseGet(random(4) == 0 ? null : () -> random(5) == 0 ? throwLong() : big()));
        } catch (Throwable t) {
            add(40, error(t));
        }
        try {
            add(41, o.orElseThrow());
        } catch (Throwable t) {
            add(41, error(t));
        }
        try {
            add(41, o.orElseThrow(random(4) == 0 ? null : () -> new IllegalStateException("long throw")));
        } catch (Throwable t) {
            add(41, error(t));
        }
        add(42, o.equals(random(2) == 0 ? OptionalLong.empty() : OptionalLong.of(x)));
        add(42, o.equals(Long.valueOf(x)));
        add(42, o.equals(null));
        add(43, o.hashCode());
        add(44, o.toString());
    }

    static long throwLong() {
        throw new IllegalStateException("long supplier");
    }

    static void optionalDoubleRandom() {
        double x = real();
        OptionalDouble o = random(3) == 0 ? OptionalDouble.empty() : OptionalDouble.of(x);
        try {
            add(50, o.getAsDouble());
        } catch (Throwable t) {
            add(50, error(t));
        }
        add(51, o.isPresent());
        add(51, o.isEmpty());
        try {
            o.ifPresent(v -> side[0] += Double.doubleToLongBits(v));
            add(52, side[0]);
        } catch (Throwable t) {
            add(52, error(t));
        }
        try {
            if (random(2) == 0) o.ifPresent(v -> { throw new IllegalStateException("double accept"); });
            add(53, side[0]);
        } catch (Throwable t) {
            add(53, error(t));
        }
        try {
            if (random(2) == 0) o.ifPresentOrElse(v -> side[0] += Double.doubleToLongBits(v), () -> side[1] += 5);
            else o.ifPresentOrElse(v -> { throw new IllegalArgumentException("double then"); }, () -> { throw new IllegalStateException("double else"); });
            add(54, side[0] + side[1] * 3);
        } catch (Throwable t) {
            add(54, error(t));
        }
        add(55, o.orElse(real()));
        try {
            add(55, o.orElseGet(random(4) == 0 ? null : () -> random(5) == 0 ? throwDouble() : real()));
        } catch (Throwable t) {
            add(55, error(t));
        }
        try {
            add(56, o.orElseThrow());
        } catch (Throwable t) {
            add(56, error(t));
        }
        try {
            add(56, o.orElseThrow(random(4) == 0 ? null : () -> new IllegalStateException("double throw")));
        } catch (Throwable t) {
            add(56, error(t));
        }
        add(57, o.equals(random(2) == 0 ? OptionalDouble.empty() : OptionalDouble.of(x)));
        add(57, o.equals(Double.valueOf(x)));
        add(57, o.equals(null));
        add(58, o.hashCode());
        add(59, o.toString());
    }

    static double throwDouble() {
        throw new IllegalStateException("double supplier");
    }

    static class Ints implements PrimitiveIterator.OfInt {
        final int[] a;
        int i;

        Ints(int[] a) {
            this.a = a;
        }

        public boolean hasNext() {
            return i < a.length;
        }

        public int nextInt() {
            if (i >= a.length) throw new NoSuchElementException();
            return a[i++];
        }
    }

    static class Longs implements PrimitiveIterator.OfLong {
        final long[] a;
        int i;

        Longs(long[] a) {
            this.a = a;
        }

        public boolean hasNext() {
            return i < a.length;
        }

        public long nextLong() {
            if (i >= a.length) throw new NoSuchElementException();
            return a[i++];
        }
    }

    static class Doubles implements PrimitiveIterator.OfDouble {
        final double[] a;
        int i;

        Doubles(double[] a) {
            this.a = a;
        }

        public boolean hasNext() {
            return i < a.length;
        }

        public double nextDouble() {
            if (i >= a.length) throw new NoSuchElementException();
            return a[i++];
        }
    }

    static class BothInt implements Consumer<Integer>, IntConsumer {
        long c;

        public void accept(Integer v) {
            c = c * 10 + 1;
        }

        public void accept(int v) {
            c = c * 10 + 2 + v;
        }
    }

    static class BothLong implements Consumer<Long>, LongConsumer {
        long c;

        public void accept(Long v) {
            c = c * 10 + 1;
        }

        public void accept(long v) {
            c = c * 10 + 2 + v;
        }
    }

    static class BothDouble implements Consumer<Double>, DoubleConsumer {
        long c;

        public void accept(Double v) {
            c = c * 10 + 1;
        }

        public void accept(double v) {
            c = c * 10 + 2 + Double.doubleToLongBits(v);
        }
    }

    static void iteratorIntRandom() {
        int[] a = new int[random(8)];
        for (int i = 0; i < a.length; i++) a[i] = small();
        Ints it = new Ints(a);
        if (a.length > 0 && random(2) == 0) add(65, it.nextInt());
        if (random(2) == 0 && a.length > 1) {
            try {
                add(65, it.next().intValue());
            } catch (Throwable t) {
                add(65, error(t));
            }
        }
        try {
            if (random(3) == 0) it.forEachRemaining((IntConsumer) v -> { throw new IllegalStateException("pi int"); });
            else if (random(2) == 0) it.forEachRemaining((IntConsumer) v -> side[0] += v);
            else it.forEachRemaining((Consumer<Integer>) v -> side[1] += v.intValue());
            add(66, side[0] + side[1] * 3);
        } catch (Throwable t) {
            add(66, error(t));
        }
        try {
            add(67, String.valueOf(it.hasNext()));
            add(67, String.valueOf(it.nextInt()));
        } catch (Throwable t) {
            add(67, error(t));
        }
        try {
            it.remove();
            add(68, "ok");
        } catch (Throwable t) {
            add(68, error(t));
        }
        BothInt b = new BothInt();
        it = new Ints(a);
        it.forEachRemaining((Consumer<Integer>) b);
        add(69, b.c);
        try {
            it = new Ints(a);
            it.forEachRemaining((IntConsumer) null);
        } catch (Throwable t) {
            add(69, error(t));
        }
        if (random(4) == 0) add(69, whole());
    }

    static void iteratorLongRandom() {
        long[] a = new long[random(8)];
        for (int i = 0; i < a.length; i++) a[i] = big();
        Longs it = new Longs(a);
        if (a.length > 0 && random(2) == 0) add(70, it.nextLong());
        if (random(2) == 0 && a.length > 1) {
            try {
                add(70, it.next().longValue());
            } catch (Throwable t) {
                add(70, error(t));
            }
        }
        try {
            if (random(3) == 0) it.forEachRemaining((LongConsumer) v -> { throw new IllegalStateException("pi long"); });
            else if (random(2) == 0) it.forEachRemaining((LongConsumer) v -> side[0] += v);
            else it.forEachRemaining((Consumer<Long>) v -> side[1] += v.longValue());
            add(71, side[0] + side[1] * 3);
        } catch (Throwable t) {
            add(71, error(t));
        }
        try {
            add(72, String.valueOf(it.hasNext()));
            add(72, String.valueOf(it.nextLong()));
        } catch (Throwable t) {
            add(72, error(t));
        }
        try {
            it.remove();
            add(73, "ok");
        } catch (Throwable t) {
            add(73, error(t));
        }
        BothLong b = new BothLong();
        it = new Longs(a);
        it.forEachRemaining((Consumer<Long>) b);
        add(74, b.c);
        try {
            it = new Longs(a);
            it.forEachRemaining((LongConsumer) null);
        } catch (Throwable t) {
            add(74, error(t));
        }
        if (random(4) == 0) add(74, whole());
    }

    static void iteratorDoubleRandom() {
        double[] a = new double[random(8)];
        for (int i = 0; i < a.length; i++) a[i] = real();
        Doubles it = new Doubles(a);
        if (a.length > 0 && random(2) == 0) add(75, it.nextDouble());
        if (random(2) == 0 && a.length > 1) {
            try {
                add(75, it.next().doubleValue());
            } catch (Throwable t) {
                add(75, error(t));
            }
        }
        try {
            if (random(3) == 0) it.forEachRemaining((DoubleConsumer) v -> { throw new IllegalStateException("pi double"); });
            else if (random(2) == 0) it.forEachRemaining((DoubleConsumer) v -> side[0] += Double.doubleToLongBits(v));
            else it.forEachRemaining((Consumer<Double>) v -> side[1] += Double.doubleToLongBits(v.doubleValue()));
            add(76, side[0] + side[1] * 3);
        } catch (Throwable t) {
            add(76, error(t));
        }
        try {
            add(77, String.valueOf(it.hasNext()));
            add(77, String.valueOf(it.nextDouble()));
        } catch (Throwable t) {
            add(77, error(t));
        }
        try {
            it.remove();
            add(78, "ok");
        } catch (Throwable t) {
            add(78, error(t));
        }
        BothDouble b = new BothDouble();
        it = new Doubles(a);
        it.forEachRemaining((Consumer<Double>) b);
        add(79, b.c);
        try {
            it = new Doubles(a);
            it.forEachRemaining((DoubleConsumer) null);
        } catch (Throwable t) {
            add(79, error(t));
        }
        if (random(4) == 0) add(79, whole());
    }

    static void statsIntRandom() {
        IntSummaryStatistics a = new IntSummaryStatistics();
        int n = random(10);
        for (int i = 0; i < n; i++) a.accept(small());
        IntSummaryStatistics b = new IntSummaryStatistics();
        for (int i = random(6); i > 0; i--) b.accept(small());
        if (random(3) == 0) {
            IntConsumer c = b;
            c.accept(small());
        }
        a.combine(b);
        add(90, a.getCount());
        add(90, a.getSum());
        add(90, a.getMin());
        add(90, a.getMax());
        add(90, a.getAverage());
        add(91, a.toString());
        long count = random(5) - 1;
        int min = small(), max = small();
        long sum = whole();
        try {
            IntSummaryStatistics c = new IntSummaryStatistics(count, min, max, sum);
            add(92, c.getCount());
            add(92, c.getSum());
            add(92, c.getMin());
            add(92, c.getMax());
            add(92, c.getAverage());
            add(92, c.toString());
        } catch (Throwable t) {
            add(92, error(t));
        }
        if (random(10) == 0) {
            try {
                a.combine(null);
            } catch (Throwable t) {
                add(93, error(t));
            }
        }
    }

    static void statsLongRandom() {
        LongSummaryStatistics a = new LongSummaryStatistics();
        int n = random(10);
        for (int i = 0; i < n; i++) {
            if (random(4) == 0) {
                IntConsumer c = a;
                c.accept(small());
            } else a.accept(big());
        }
        LongSummaryStatistics b = new LongSummaryStatistics();
        for (int i = random(6); i > 0; i--) b.accept(big());
        a.combine(b);
        add(105, a.getCount());
        add(105, a.getSum());
        add(105, a.getMin());
        add(105, a.getMax());
        add(105, a.getAverage());
        add(106, a.toString());
        long count = random(5) - 1;
        long min = big(), max = big(), sum = big();
        try {
            LongSummaryStatistics c = new LongSummaryStatistics(count, min, max, sum);
            add(107, c.getCount());
            add(107, c.getSum());
            add(107, c.getMin());
            add(107, c.getMax());
            add(107, c.getAverage());
            add(107, c.toString());
        } catch (Throwable t) {
            add(107, error(t));
        }
        if (random(10) == 0) {
            try {
                a.combine(null);
            } catch (Throwable t) {
                add(108, error(t));
            }
        }
    }

    static void statsDoubleRandom() {
        DoubleSummaryStatistics a = new DoubleSummaryStatistics();
        int n = random(10);
        for (int i = 0; i < n; i++) a.accept(real());
        DoubleSummaryStatistics b = new DoubleSummaryStatistics();
        for (int i = random(6); i > 0; i--) b.accept(real());
        a.combine(b);
        add(120, a.getCount());
        add(120, a.getSum());
        add(120, a.getMin());
        add(120, a.getMax());
        add(120, a.getAverage());
        add(121, a.toString());
        long count = random(5) - 1;
        double min = real(), max = real(), sum = real();
        try {
            DoubleSummaryStatistics c = new DoubleSummaryStatistics(count, min, max, sum);
            add(122, c.getCount());
            add(122, c.getSum());
            add(122, c.getMin());
            add(122, c.getMax());
            add(122, c.getAverage());
            add(122, c.toString());
        } catch (Throwable t) {
            add(122, error(t));
        }
        if (random(10) == 0) {
            try {
                a.combine(null);
            } catch (Throwable t) {
                add(123, error(t));
            }
        }
        if (random(10) == 0) {
            DoubleSummaryStatistics c = new DoubleSummaryStatistics();
            for (int i = 0; i < 5; i++) c.accept(real());
            c.combine(c);
            add(124, c.getSum());
            add(124, c.toString());
        }
    }

    static void failures() {
        show("optional get", () -> Optional.empty().get());
        show("optional orElseThrow", () -> Optional.empty().orElseThrow());
        show("optional orElseThrow supplier", () -> Optional.empty().orElseThrow(() -> new IllegalStateException("gone")));
        show("optional orElseThrow null supplier", () -> Optional.empty().orElseThrow(null));
        show("optional orElseThrow null result", () -> Optional.empty().orElseThrow(() -> null));
        show("optional of null", () -> Optional.of(null));
        show("optional map null", () -> Optional.of(1).map(null));
        show("optional map empty null", () -> Optional.empty().map(null));
        show("optional map result null", () -> Optional.of(1).map(x -> null));
        show("optional flatMap null", () -> Optional.of(1).flatMap(null));
        show("optional flatMap result null", () -> Optional.of(1).flatMap(x -> null));
        show("optional flatMap empty null", () -> Optional.empty().flatMap(null));
        show("optional filter null", () -> Optional.of(1).filter(null));
        show("optional filter empty null", () -> Optional.empty().filter(null));
        show("optional or null", () -> Optional.empty().or(null));
        show("optional or present null", () -> Optional.of(1).or(null));
        show("optional or result null", () -> Optional.empty().or(() -> null));
        show("optional or present result null", () -> Optional.of(1).or(() -> null));
        show("optional orElseGet null", () -> Optional.empty().orElseGet(null));
        show("optional orElseGet present null", () -> Optional.of(1).orElseGet(null));
        show("optional orElseGet throws", () -> Optional.empty().orElseGet(() -> { throw new IllegalStateException("og"); }));
        show("optional ifPresent null", () -> Optional.of(1).ifPresent(null));
        show("optional ifPresent empty null", () -> Optional.empty().ifPresent(null));
        show("optional ifPresentOrElse then null", () -> Optional.of(1).ifPresentOrElse(null, () -> { }));
        show("optional ifPresentOrElse else null", () -> Optional.empty().ifPresentOrElse(x -> { }, null));
        show("optional ifPresentOrElse empty then null", () -> Optional.empty().ifPresentOrElse(null, () -> { }));
        show("optional ifPresentOrElse present else null", () -> Optional.of(1).ifPresentOrElse(x -> { }, null));
        show("optional map throws", () -> Optional.of(1).map(x -> { throw new IllegalStateException("map"); }));
        show("optional filter throws", () -> Optional.of(1).filter(x -> { throw new IllegalStateException("filter"); }));
        show("optional flatMap throws", () -> Optional.of(1).flatMap(x -> { throw new IllegalStateException("flat"); }));
        show("optional or throws", () -> Optional.empty().or(() -> { throw new IllegalStateException("or"); }));
        show("optional ifPresent throws", () -> Optional.of(1).ifPresent(x -> { throw new IllegalStateException("ifp"); }));
        show("optional ifPresentOrElse then throws", () -> Optional.of(1).ifPresentOrElse(x -> { throw new IllegalStateException("then"); }, () -> { }));
        show("optional ifPresentOrElse else throws", () -> Optional.empty().ifPresentOrElse(x -> { }, () -> { throw new IllegalStateException("else"); }));
        show("optional identity", () -> System.out.println((Optional.ofNullable(null) == Optional.empty()) + " " + (Optional.empty() == Optional.empty()) + " " + (Optional.of("x").filter(x -> true) == Optional.of("x"))));
        show("optional int get", () -> OptionalInt.empty().getAsInt());
        show("optional int orElseThrow", () -> OptionalInt.empty().orElseThrow());
        show("optional int orElseThrow supplier", () -> OptionalInt.empty().orElseThrow(() -> new IllegalStateException("no int")));
        show("optional int orElseThrow null", () -> OptionalInt.empty().orElseThrow(null));
        show("optional int orElseThrow null result", () -> OptionalInt.empty().orElseThrow(() -> null));
        show("optional int orElseGet null", () -> OptionalInt.empty().orElseGet(null));
        show("optional int orElseGet present null", () -> OptionalInt.of(1).orElseGet(null));
        show("optional int ifPresent null", () -> OptionalInt.of(1).ifPresent(null));
        show("optional int ifPresent empty null", () -> OptionalInt.empty().ifPresent(null));
        show("optional int ifPresentOrElse then null", () -> OptionalInt.of(1).ifPresentOrElse(null, () -> { }));
        show("optional int ifPresentOrElse else null", () -> OptionalInt.empty().ifPresentOrElse(x -> { }, null));
        show("optional int ifPresentOrElse empty then null", () -> OptionalInt.empty().ifPresentOrElse(null, () -> { }));
        show("optional long get", () -> OptionalLong.empty().getAsLong());
        show("optional long orElseThrow", () -> OptionalLong.empty().orElseThrow());
        show("optional long orElseThrow supplier", () -> OptionalLong.empty().orElseThrow(() -> new IllegalStateException("no long")));
        show("optional long orElseThrow null", () -> OptionalLong.empty().orElseThrow(null));
        show("optional long orElseThrow null result", () -> OptionalLong.empty().orElseThrow(() -> null));
        show("optional long orElseGet null", () -> OptionalLong.empty().orElseGet(null));
        show("optional long ifPresent null", () -> OptionalLong.of(1L).ifPresent(null));
        show("optional long ifPresent empty null", () -> OptionalLong.empty().ifPresent(null));
        show("optional long ifPresentOrElse then null", () -> OptionalLong.of(1L).ifPresentOrElse(null, () -> { }));
        show("optional long ifPresentOrElse else null", () -> OptionalLong.empty().ifPresentOrElse(x -> { }, null));
        show("optional double get", () -> OptionalDouble.empty().getAsDouble());
        show("optional double orElseThrow", () -> OptionalDouble.empty().orElseThrow());
        show("optional double orElseThrow supplier", () -> OptionalDouble.empty().orElseThrow(() -> new IllegalStateException("no double")));
        show("optional double orElseThrow null", () -> OptionalDouble.empty().orElseThrow(null));
        show("optional double orElseThrow null result", () -> OptionalDouble.empty().orElseThrow(() -> null));
        show("optional double orElseGet null", () -> OptionalDouble.empty().orElseGet(null));
        show("optional double ifPresent null", () -> OptionalDouble.of(1.0).ifPresent(null));
        show("optional double ifPresent empty null", () -> OptionalDouble.empty().ifPresent(null));
        show("optional double ifPresentOrElse then null", () -> OptionalDouble.of(1.0).ifPresentOrElse(null, () -> { }));
        show("optional double ifPresentOrElse else null", () -> OptionalDouble.empty().ifPresentOrElse(x -> { }, null));
        show("int stats negative count", () -> new IntSummaryStatistics(-1, 0, 0, 0));
        show("int stats negative count max", () -> new IntSummaryStatistics(Long.MIN_VALUE, 2, 1, 0));
        show("int stats min greater", () -> new IntSummaryStatistics(1, 2, 1, 0));
        show("long stats negative count", () -> new LongSummaryStatistics(-1, 0, 0, 0));
        show("long stats min greater", () -> new LongSummaryStatistics(1, 2, 1, 0));
        show("double stats negative count", () -> new DoubleSummaryStatistics(-1, 0, 0, 0));
        show("double stats min greater", () -> new DoubleSummaryStatistics(1, 2, 1, 0));
        show("double stats min greater nan", () -> new DoubleSummaryStatistics(1, 2, 1, Double.NaN));
        show("double stats some nan", () -> new DoubleSummaryStatistics(1, Double.NaN, 1, 1));
        show("double stats some nan 2", () -> new DoubleSummaryStatistics(1, 1, Double.NaN, 1));
        show("double stats some nan 3", () -> new DoubleSummaryStatistics(1, 1, 1, Double.NaN));
        show("double stats all nan", () -> System.out.println(new DoubleSummaryStatistics(1, Double.NaN, Double.NaN, Double.NaN)));
        show("int stats combine null", () -> new IntSummaryStatistics().combine(null));
        show("long stats combine null", () -> new LongSummaryStatistics().combine(null));
        show("double stats combine null", () -> new DoubleSummaryStatistics().combine(null));
        show("int stats zero ignored", () -> System.out.println(new IntSummaryStatistics(0, 5, 2, 7)));
        show("long stats zero ignored", () -> System.out.println(new LongSummaryStatistics(0, 5, 2, 7)));
        show("double stats zero ignored", () -> System.out.println(new DoubleSummaryStatistics(0, 5, 2, 7)));
        show("int stats special", () -> {
            IntSummaryStatistics s = new IntSummaryStatistics();
            s.accept(Integer.MAX_VALUE);
            s.accept(1);
            s.accept(-5);
            System.out.println(s + " " + s.getAverage());
        });
        show("long stats special", () -> {
            LongSummaryStatistics s = new LongSummaryStatistics();
            s.accept(Long.MIN_VALUE);
            s.accept(-1L);
            IntConsumer c = s;
            c.accept(7);
            System.out.println(s + " " + s.getAverage());
        });
        show("double stats special", () -> {
            double[] v = { 0.1, 0.2, 0.3, 1e16, 1.0, -1e16, Double.POSITIVE_INFINITY };
            for (double x : v) {
                DoubleSummaryStatistics s = new DoubleSummaryStatistics();
                s.accept(x);
                System.out.println(s);
            }
            DoubleSummaryStatistics s = new DoubleSummaryStatistics();
            for (double x : v) s.accept(x);
            DoubleSummaryStatistics t = new DoubleSummaryStatistics();
            t.accept(-0.0);
            t.accept(Double.NaN);
            s.combine(t);
            System.out.println(s + " " + s.getAverage());
        });
        BothInt bi = new BothInt();
        new Ints(new int[] { 1, 2, 3 }).forEachRemaining((Consumer<Integer>) bi);
        BothLong bl = new BothLong();
        new Longs(new long[] { 1, 2, 3 }).forEachRemaining((Consumer<Long>) bl);
        BothDouble bd = new BothDouble();
        new Doubles(new double[] { 1.5, 2.5 }).forEachRemaining((Consumer<Double>) bd);
        System.out.println("both " + bi.c + " " + bl.c + " " + bd.c);
        show("primitive iterator int next", () -> new Ints(new int[0]).next());
        show("primitive iterator int nextInt", () -> new Ints(new int[0]).nextInt());
        show("primitive iterator int null int", () -> new Ints(new int[0]).forEachRemaining((IntConsumer) null));
        show("primitive iterator int null consumer", () -> new Ints(new int[0]).forEachRemaining((Consumer<Integer>) null));
        show("primitive iterator int remove", () -> new Ints(new int[0]).remove());
        show("primitive iterator long next", () -> new Longs(new long[0]).next());
        show("primitive iterator long null", () -> new Longs(new long[0]).forEachRemaining((LongConsumer) null));
        show("primitive iterator long null consumer", () -> new Longs(new long[0]).forEachRemaining((Consumer<Long>) null));
        show("primitive iterator double next", () -> new Doubles(new double[0]).next());
        show("primitive iterator double null", () -> new Doubles(new double[0]).forEachRemaining((DoubleConsumer) null));
        show("primitive iterator double null consumer", () -> new Doubles(new double[0]).forEachRemaining((Consumer<Double>) null));
    }

    public static void main(String[] args) {
        state = Long.parseLong(args[0]);
        int count = Integer.parseInt(args[1]);
        failures();
        for (int i = 1; i <= count; i++) {
            switch (random(10)) {
                case 0: optionalRandom(); break;
                case 1: optionalIntRandom(); break;
                case 2: optionalLongRandom(); break;
                case 3: optionalDoubleRandom(); break;
                case 4: iteratorIntRandom(); break;
                case 5: iteratorLongRandom(); break;
                case 6: iteratorDoubleRandom(); break;
                case 7: statsIntRandom(); break;
                case 8: statsLongRandom(); break;
                default: statsDoubleRandom(); break;
            }
            if (i % 50000 == 0 || i == count) {
                System.out.println("after " + i);
                for (int j = 0; j < sums.length; j++) System.out.println(j + " " + sums[j]);
            }
        }
    }
}
