package java.util.stream;

// Where the elements of a stream come from. What all streams of a chain share is also here.
abstract class Source {
    // SIZED and so on, see Pipe.
    int flags;
    boolean parallel;
    Runnable closer;

    // Called when a terminal operation starts, before any function of it runs.
    void snapshot() { }
    // Only asked if the flags have SIZED.
    long size() {
        return -1;
    }
    // Sends one element, if there is one.
    abstract boolean one(Sink to);
    // Sends the rest.
    void all(Sink to) {
        while (one(to)) { }
    }

    // A step of a stream is a function for numbers, too, and an iterator of numbers would take it for that.
    static void each(Iterator<?> it, Consumer<?> to) {
        Consumer<Object> f = (Consumer<Object>) to;
        ((Iterator<Object>) it).forEachRemaining(it instanceof PrimitiveIterator && to instanceof Sink ? x -> f.accept(x) : f);
    }

    static void check(int from, int to, int size) {
        if (from > to) throw new ArrayIndexOutOfBoundsException("origin(" + from + ") > fence(" + to + ")");
        if (from < 0 || to > size) throw new ArrayIndexOutOfBoundsException(from < 0 ? from : to);
    }

    // Any collection, by its iterator, which is made when the terminal operation starts.
    static class Walk extends Source {
        final Collection<?> c;
        Iterator<?> it;
        long n;

        Walk(Collection<?> c) {
            this(c, true);
        }
        Walk(Collection<?> c, boolean sized) {
            this.c = c;
            if (sized) flags = Pipe.SIZED;
            else it = c.iterator();
            if (c instanceof Set) {
                flags |= Pipe.DISTINCT;
                if (c instanceof SortedSet && ((SortedSet<?>) c).comparator() == null) flags |= Pipe.SORTED;
            }
        }
        void snapshot() {
            if ((flags & Pipe.SIZED) == 0) return;
            it = c.iterator();
            n = c.size();
        }
        long size() {
            return n;
        }
        boolean one(Sink to) {
            if (!it.hasNext()) return false;
            to.accept(it.next());
            return true;
        }
        void all(Sink to) {
            each(it, to);
        }
    }
    // The one element of an immutable list.
    static class Single extends Source {
        final Object x;
        boolean done;

        Single(Object x) {
            this.x = x;
            flags = Pipe.SIZED | Pipe.DISTINCT;
        }
        long size() {
            return 1;
        }
        boolean one(Sink s) {
            if (done) return false;
            done = true;
            s.accept(x);
            return true;
        }
        void all(Sink s) {
            if (done) return;
            done = true;
            s.accept(x);
        }
    }
    // A list kept in an array: reads all positions up to the first size, and looks for changes after each.
    static abstract class Indexed extends Source {
        Object[] data;
        int at, to, expected;

        Indexed() {
            flags = Pipe.SIZED;
        }
        abstract Object[] array();
        abstract int start();
        abstract int end();
        abstract int changes();
        void snapshot() {
            data = array();
            at = start();
            to = end();
            expected = changes();
        }
        long size() {
            return to - at;
        }
        boolean one(Sink s) {
            if (at >= to) return false;
            s.accept(data[at++]);
            if (changes() != expected) Fail.changed();
            return true;
        }
        void all(Sink s) {
            Object[] a = data;
            int i = at, n = to;
            at = n;
            while (i < n) s.accept(a[i++]);
            if (changes() != expected) Fail.changed();
        }
    }
    // A list that is fast at any place.
    static class Places extends Source {
        final List<?> list;
        // One that can tell about changes.
        final AbstractList<?> known;
        int at, to, expected;

        Places(List<?> list) {
            this.list = list;
            known = list instanceof AbstractList ? (AbstractList<?>) list : null;
            flags = Pipe.SIZED;
        }
        void snapshot() {
            to = list.size();
            if (known != null) expected = known.modCount;
        }
        long size() {
            return to - at;
        }
        boolean one(Sink s) {
            if (at >= to) return false;
            s.accept(next());
            changed();
            return true;
        }
        void all(Sink s) {
            while (at < to) s.accept(next());
            changed();
        }
        private Object next() {
            try {
                return list.get(at++);
            } catch (IndexOutOfBoundsException e) {
                throw new ConcurrentModificationException();
            }
        }
        private void changed() {
            if (known != null && known.modCount != expected) Fail.changed();
        }
    }
    static class Array extends Source {
        final Object[] a;
        int at;
        final int to;

        Array(Object[] a, int from, int to) {
            this.a = a;
            at = from;
            this.to = to;
            flags = Pipe.SIZED;
            check(from, to, a.length);
        }
        long size() {
            return to - at;
        }
        boolean one(Sink s) {
            if (at >= to) return false;
            s.accept(a[at++]);
            return true;
        }
        void all(Sink s) {
            Object[] a = this.a;
            int i = at;
            int n = to;
            at = n;
            while (i < n) s.accept(a[i++]);
        }
    }
    static class IntArray extends Source {
        final int[] a;
        int at;
        final int to;

        IntArray(int[] a, int from, int to) {
            this.a = a;
            at = from;
            this.to = to;
            flags = Pipe.SIZED;
            check(from, to, a.length);
        }
        long size() {
            return to - at;
        }
        boolean one(Sink s) {
            if (at >= to) return false;
            s.accept(a[at++]);
            return true;
        }
    }
    static class LongArray extends Source {
        final long[] a;
        int at;
        final int to;

        LongArray(long[] a, int from, int to) {
            this.a = a;
            at = from;
            this.to = to;
            flags = Pipe.SIZED;
            check(from, to, a.length);
        }
        long size() {
            return to - at;
        }
        boolean one(Sink s) {
            if (at >= to) return false;
            s.accept(a[at++]);
            return true;
        }
    }
    static class DoubleArray extends Source {
        final double[] a;
        int at;
        final int to;

        DoubleArray(double[] a, int from, int to) {
            this.a = a;
            at = from;
            this.to = to;
            flags = Pipe.SIZED;
            check(from, to, a.length);
        }
        long size() {
            return to - at;
        }
        boolean one(Sink s) {
            if (at >= to) return false;
            s.accept(a[at++]);
            return true;
        }
    }
    // The numbers from `at` to before `to`.
    static class Range extends Source {
        int at;
        final int to;
        // The end of rangeClosed, which may be the largest number there is.
        boolean last;

        Range(int from, int to, boolean last) {
            at = from;
            this.to = to;
            this.last = last && from <= to;
            flags = Pipe.SIZED | Pipe.SORTED | Pipe.DISTINCT;
        }
        long size() {
            return Math.max(0, (long) to - at) + (last ? 1 : 0);
        }
        boolean one(Sink s) {
            if (at < to) {
                s.accept(at++);
                return true;
            }
            if (!last) return false;
            last = false;
            s.accept(at);
            return true;
        }
        void all(Sink s) {
            int i = at;
            int n = to;
            if (i < n) at = n;
            while (i < n) s.accept(i++);
            if (last) one(s);
        }
    }
    // The same for `long`, where a range can have more numbers than a `long` counts.
    static class LongRange extends Source {
        long at;
        final long to;
        boolean last;

        LongRange(long from, long to, boolean last) {
            at = from;
            this.to = to;
            this.last = last && from <= to;
            long n = to - from + (this.last ? 1 : 0);
            flags = Pipe.SORTED | Pipe.DISTINCT;
            if (to <= from && !this.last || n > 0) flags |= Pipe.SIZED;
        }
        long size() {
            return Math.max(0, to - at) + (last ? 1 : 0);
        }
        boolean one(Sink s) {
            if (at < to) {
                s.accept(at++);
                return true;
            }
            if (!last) return false;
            last = false;
            s.accept(at);
            return true;
        }
        void all(Sink s) {
            long i = at;
            long n = to;
            if (i < n) at = n;
            while (i < n) s.accept(i++);
            if (last) one(s);
        }
    }
    static class Characters extends Source {
        final CharSequence text;
        Chars data;
        int at, to;

        Characters(CharSequence text) {
            this.text = text;
            flags = Pipe.SIZED;
        }
        void snapshot() {
            to = text.length();
            if (text instanceof StringBuilder) data = ((StringBuilder) text).value;
        }
        long size() {
            return to - at;
        }
        boolean one(Sink s) {
            if (at >= to) return false;
            s.accept(data == null ? (int) text.charAt(at++) : (int) Mem.get(data, at++));
            return true;
        }
    }
    static class Lines extends Source {
        final String text;
        int at;

        Lines(String text) {
            this.text = text;
        }
        boolean one(Sink s) {
            int from = at, n = text.length();
            if (from >= n) return false;
            int to = from;
            char c = 0;
            while (to < n && (c = text.charAt(to)) != '\n' && c != '\r') to++;
            at = to + (c == '\r' && to + 1 < n && text.charAt(to + 1) == '\n' ? 2 : 1);
            s.accept(text.substring(from, to));
            return true;
        }
    }
    // `iterate`: the first element, then what the function makes of the last one, as long as `more` says so.
    static class Iterate<T> extends Source {
        T x;
        boolean started, done;
        final UnaryOperator<T> next;
        final Predicate<? super T> more;

        Iterate(T first, Predicate<? super T> more, UnaryOperator<T> next) {
            x = first;
            this.more = more;
            this.next = next;
        }
        boolean one(Sink s) {
            if (done) return false;
            if (started) x = next.apply(x);
            started = true;
            if (more != null && !more.test(x)) {
                x = null;
                done = true;
                return false;
            }
            s.accept(x);
            return true;
        }
    }
    static class Generate extends Source {
        final Supplier<?> next;

        Generate(Supplier<?> next) {
            this.next = next;
        }
        boolean one(Sink s) {
            s.accept(next.get());
            return true;
        }
    }
    // Values from a function (a random generator), with a known number unless `left` is negative.
    static class Counted extends Source {
        IntSupplier i;
        LongSupplier l;
        DoubleSupplier d;
        long left;

        Counted(IntSupplier i, long n) {
            this.i = i;
            start(n);
        }
        Counted(LongSupplier l, long n) {
            this.l = l;
            start(n);
        }
        Counted(DoubleSupplier d, long n) {
            this.d = d;
            start(n);
        }
        private void start(long n) {
            left = n;
            if (n >= 0) flags = Pipe.SIZED;
        }
        long size() {
            return left;
        }
        boolean one(Sink s) {
            if (left == 0) return false;
            if (left > 0) left--;
            if (i != null) s.accept(i.getAsInt());
            else if (l != null) s.accept(l.getAsLong());
            else s.accept(d.getAsDouble());
            return true;
        }
    }
    static long checkSize(long n) {
        if (n < 0) Fail.argument("size must be non-negative");
        return n;
    }
    static IntStream ints(IntSupplier next, long n) {
        return new Ints(new Counted(next, n));
    }
    static LongStream longs(LongSupplier next, long n) {
        return new Longs(new Counted(next, n));
    }
    static DoubleStream doubles(DoubleSupplier next, long n) {
        return new Doubles(new Counted(next, n));
    }
    static IntStream ints(RandomGenerator r, int origin, int bound, long n) {
        if (origin >= bound) Fail.argument("bound must be greater than origin");
        return ints(() -> r.nextInt(origin, bound), n);
    }
    static LongStream longs(RandomGenerator r, long origin, long bound, long n) {
        if (origin >= bound) Fail.argument("bound must be greater than origin");
        return longs(() -> r.nextLong(origin, bound), n);
    }
    static DoubleStream doubles(RandomGenerator r, double origin, double bound, long n) {
        if (!(origin < bound) || origin == Double.NEGATIVE_INFINITY || origin == Double.POSITIVE_INFINITY
            || bound == Double.NEGATIVE_INFINITY || bound == Double.POSITIVE_INFINITY) {
            Fail.argument("bound must be greater than origin");
        }
        return doubles(() -> r.nextDouble(origin, bound), n);
    }
    // One stream after the other.
    static class Both extends Source {
        final Pipe<?, ?> a, b;
        Pull first, second;

        Both(Object x, Object y) {
            a = (Pipe<?, ?>) Objects.requireNonNull(x);
            b = (Pipe<?, ?>) Objects.requireNonNull(y);
            a.take();
            b.take();
            flags = a.flags & b.flags & Pipe.SIZED;
            parallel = a.source.parallel || b.source.parallel;
            closer = Pipe.both(() -> a.close(), () -> b.close());
            snapshot(false);
        }
        void snapshot() {
            snapshot(true);
        }
        // The JDK asks all sources but a spliterator already here.
        private void snapshot(boolean later) {
            if (a.source instanceof StreamSupport.FromSpliterator == later) a.source.snapshot();
            if (b.source instanceof StreamSupport.FromSpliterator == later) b.source.snapshot();
        }
        long size() {
            long x = a.size(), y = b.size();
            if (x < 0 || y < 0) return -1;
            long n = x + y;
            return n < 0 ? -1 : n;
        }
        boolean one(Sink s) {
            if (first == null) {
                first = new Pull(a, false);
                second = new Pull(b, false);
            }
            return first.one(s) || second.one(s);
        }
        void all(Sink s) {
            if (first != null) {
                super.all(s);
                return;
            }
            a.pass(s, 0);
            b.pass(s, 0);
        }
    }
}
