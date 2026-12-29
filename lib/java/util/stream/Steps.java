package java.util.stream;

// The steps between the source and the end. A step for all kinds of streams has a function for each kind, of
// which one is there.
class Steps {
    static class Filter extends Sink {
        Predicate<Object> o;
        IntPredicate i;
        LongPredicate l;
        DoublePredicate d;

        Filter with(Predicate<?> f) {
            o = (Predicate<Object>) Objects.requireNonNull(f);
            return this;
        }
        void begin(long n) {
            down.begin(-1);
        }
        public void accept(Object x) {
            if (o.test(x)) down.accept(x);
        }
        public void accept(int x) {
            if (i.test(x)) down.accept(x);
        }
        public void accept(long x) {
            if (l.test(x)) down.accept(x);
        }
        public void accept(double x) {
            if (d.test(x)) down.accept(x);
        }
    }
    // takeWhile and dropWhile.
    static class While extends Filter {
        final boolean take;
        // Did an element fail?
        boolean failed;

        While(boolean take) {
            this.take = take;
        }
        boolean cancelled() {
            return take && failed || down.cancelled();
        }
        public void accept(Object x) {
            if (!failed && !o.test(x)) failed = true;
            if (failed != take) down.accept(x);
        }
        public void accept(int x) {
            if (!failed && !i.test(x)) failed = true;
            if (failed != take) down.accept(x);
        }
        public void accept(long x) {
            if (!failed && !l.test(x)) failed = true;
            if (failed != take) down.accept(x);
        }
        public void accept(double x) {
            if (!failed && !d.test(x)) failed = true;
            if (failed != take) down.accept(x);
        }
    }
    static class Peek extends Sink {
        Consumer<Object> o;
        IntConsumer i;
        LongConsumer l;
        DoubleConsumer d;

        public void accept(Object x) {
            o.accept(x);
            down.accept(x);
        }
        public void accept(int x) {
            i.accept(x);
            down.accept(x);
        }
        public void accept(long x) {
            l.accept(x);
            down.accept(x);
        }
        public void accept(double x) {
            d.accept(x);
            down.accept(x);
        }
    }
    // One class for each kind that comes out.
    static class ToObject extends Sink {
        Function<Object, Object> o;
        IntFunction<Object> i;
        LongFunction<Object> l;
        DoubleFunction<Object> d;

        public void accept(Object x) {
            down.accept(o.apply(x));
        }
        public void accept(int x) {
            down.accept(i.apply(x));
        }
        public void accept(long x) {
            down.accept(l.apply(x));
        }
        public void accept(double x) {
            down.accept(d.apply(x));
        }
    }
    static class ToInt extends Sink {
        ToIntFunction<Object> o;
        IntUnaryOperator i;
        LongToIntFunction l;
        DoubleToIntFunction d;

        public void accept(Object x) {
            down.accept(o.applyAsInt(x));
        }
        public void accept(int x) {
            down.accept(i.applyAsInt(x));
        }
        public void accept(long x) {
            down.accept(l.applyAsInt(x));
        }
        public void accept(double x) {
            down.accept(d.applyAsInt(x));
        }
    }
    static class ToLong extends Sink {
        ToLongFunction<Object> o;
        IntToLongFunction i;
        LongUnaryOperator l;
        DoubleToLongFunction d;

        public void accept(Object x) {
            down.accept(o.applyAsLong(x));
        }
        public void accept(int x) {
            down.accept(i.applyAsLong(x));
        }
        public void accept(long x) {
            down.accept(l.applyAsLong(x));
        }
        public void accept(double x) {
            down.accept(d.applyAsLong(x));
        }
    }
    static class ToDouble extends Sink {
        ToDoubleFunction<Object> o;
        IntToDoubleFunction i;
        LongToDoubleFunction l;
        DoubleUnaryOperator d;

        public void accept(Object x) {
            down.accept(o.applyAsDouble(x));
        }
        public void accept(int x) {
            down.accept(i.applyAsDouble(x));
        }
        public void accept(long x) {
            down.accept(l.applyAsDouble(x));
        }
        public void accept(double x) {
            down.accept(d.applyAsDouble(x));
        }
    }
    // flatMap: runs the stream that the function gives, whatever its kind.
    static class Flat extends Sink {
        Function<Object, Object> o;
        IntFunction<Object> i;
        LongFunction<Object> l;
        DoubleFunction<Object> d;

        Flat() { }
        Flat(Function<?, ?> f) {
            o = (Function<Object, Object>) Objects.requireNonNull(f);
        }
        void begin(long n) {
            down.begin(-1);
        }
        private void send(Object stream) {
            if (stream == null) return;
            Pipe<?, ?> p = (Pipe<?, ?>) stream;
            try {
                p.use();
                p.pass(down, shorts ? Pipe.SHORT : 0);
            } catch (Throwable t) {
                try {
                    p.close();
                } catch (Throwable u) {
                    t.addSuppressed(u);
                }
                throw t;
            }
            p.close();
        }
        public void accept(Object x) {
            send(o.apply(x));
        }
        public void accept(int x) {
            send(i.apply(x));
        }
        public void accept(long x) {
            send(l.apply(x));
        }
        public void accept(double x) {
            send(d.apply(x));
        }
    }
    // mapMulti: the function gives any number of elements to the next step.
    static class Multi extends Sink {
        BiConsumer<Object, Object> o;
        IntStream.IntMapMultiConsumer i;
        LongStream.LongMapMultiConsumer l;
        DoubleStream.DoubleMapMultiConsumer d;

        Multi() { }
        Multi(BiConsumer<?, ?> f) {
            o = (BiConsumer<Object, Object>) Objects.requireNonNull(f);
        }
        void begin(long n) {
            down.begin(-1);
        }
        public void accept(Object x) {
            o.accept(x, down);
        }
        public void accept(int x) {
            i.accept(x, down);
        }
        public void accept(long x) {
            l.accept(x, down);
        }
        public void accept(double x) {
            d.accept(x, down);
        }
    }
    // Leaves out the first `skip` elements and those after the next `most`; -1 is no end.
    static class Slice extends Sink {
        long skip, most;

        Slice(long skip, long most) {
            this.skip = skip;
            this.most = most;
        }
        static Slice limit(long n) {
            if (n < 0) Fail.argument(Long.toString(n));
            return new Slice(0, n);
        }
        static Slice skip(long n) {
            if (n < 0) Fail.argument(Long.toString(n));
            return new Slice(n, -1);
        }
        void begin(long n) {
            down.begin(n < 0 ? -1 : count(n));
        }
        boolean cancelled() {
            return most == 0 || down.cancelled();
        }
        long count(long n) {
            if (n < 0) return -1;
            n = Math.max(0, n - skip);
            return most < 0 ? n : Math.min(n, most);
        }
        private boolean takes() {
            if (skip > 0) {
                skip--;
                return false;
            }
            if (most == 0) return false;
            if (most > 0) most--;
            return true;
        }
        public void accept(Object x) {
            if (takes()) down.accept(x);
        }
        public void accept(int x) {
            if (takes()) down.accept(x);
        }
        public void accept(long x) {
            if (takes()) down.accept(x);
        }
        public void accept(double x) {
            if (takes()) down.accept(x);
        }
    }
    static class Distinct extends Sink {
        HashSet<Object> seen;

        void begin(long n) {
            seen = new HashSet<Object>();
            down.begin(-1);
        }
        void end() {
            seen = null;
            down.end();
        }
        public void accept(Object x) {
            if (seen.add(x)) down.accept(x);
        }
        public void accept(int x) {
            if (seen.add(Integer.valueOf(x))) down.accept(x);
        }
        public void accept(long x) {
            if (seen.add(Long.valueOf(x))) down.accept(x);
        }
        public void accept(double x) {
            if (seen.add(Double.valueOf(x))) down.accept(x);
        }
    }
    // The same for sorted elements, of which equal ones are neighbours.
    static class Neighbours extends Sink {
        boolean some;
        Object last;

        void begin(long n) {
            some = false;
            down.begin(-1);
        }
        public void accept(Object x) {
            if (some && (x == null || last == null ? x == last : x.equals(last))) return;
            some = true;
            last = x;
            down.accept(x);
        }
    }
    static int places(long n) {
        if (n >= Integer.MAX_VALUE - 8) Fail.argument("Stream size exceeds max array size");
        return (int) n;
    }
    static class Sorted extends Sink {
        final Comparator<Object> order;
        final boolean sized;
        ArrayList<Object> all;
        Object[] array;
        int size;

        Sorted(Comparator<Object> order, boolean sized) {
            this.order = order;
            this.sized = sized;
        }
        void begin(long n) {
            if (sized) {
                all = null;
                array = new Object[places(n)];
                size = 0;
            } else {
                array = null;
                all = new ArrayList<Object>();
            }
        }
        // It needs all elements, whatever comes after it.
        boolean cancelled() {
            return false;
        }
        public void accept(Object x) {
            if (array != null) array[size++] = x;
            else all.add(x);
        }
        void end() {
            Object[] a;
            int n;
            if (array != null) {
                a = array;
                n = size;
                array = null;
                Arrays.sort(a, 0, n, order);
            } else {
                ArrayList<Object> all = this.all;
                this.all = null;
                n = all.size();
                all.sort(order);
                a = all.elementData;
            }
            down.begin(n);
            for (int i = 0; i < n && !(shorts && down.cancelled()); i++) down.accept(a[i]);
            down.end();
        }
    }
    // Numbers in order, all as `long`. The bits of a `double` are turned so that they have its order.
    static class SortedNumbers extends Sink {
        static final int INT = 0, LONG = 1, DOUBLE = 2;
        final int kind;
        final boolean sized;
        long[] all;
        int size;

        SortedNumbers(int kind, boolean sized) {
            this.sized = sized;
            this.kind = kind;
        }
        void begin(long n) {
            all = new long[sized ? places(n) : 16];
        }
        boolean cancelled() {
            return false;
        }
        public void accept(long x) {
            if (!sized && size == all.length) all = Arrays.copyOf(all, size * 2);
            all[size++] = x;
        }
        public void accept(int x) {
            accept((long) x);
        }
        public void accept(double x) {
            accept(turned(Double.doubleToLongBits(x)));
        }
        private static long turned(long bits) {
            return bits ^ bits >> 63 & Long.MAX_VALUE;
        }
        void end() {
            Arrays.sort(all, 0, size);
            down.begin(size);
            for (int i = 0; i < size && !(shorts && down.cancelled()); i++) {
                long x = all[i];
                if (kind == INT) down.accept((int) x);
                else if (kind == LONG) down.accept(x);
                else down.accept(Double.longBitsToDouble(turned(x)));
            }
            all = null;
            down.end();
        }
    }
}
