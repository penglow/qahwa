package java.util.stream;

// What takes the elements at the end of a stream.
class Ends {
    abstract static class End extends Sink {
        void begin(long n) { }
        void end() { }
        boolean cancelled() {
            return false;
        }
    }
    static class Each extends End {
        Consumer<Object> o;
        IntConsumer i;
        LongConsumer l;
        DoubleConsumer d;

        public void accept(Object x) {
            o.accept(x);
        }
        public void accept(int x) {
            i.accept(x);
        }
        public void accept(long x) {
            l.accept(x);
        }
        public void accept(double x) {
            d.accept(x);
        }
    }
    // The number of elements, and the sum of whole numbers.
    static class Total extends End {
        long count, sum;

        public void accept(Object x) {
            count++;
        }
        public void accept(int x) {
            count++;
            sum += x;
        }
        public void accept(long x) {
            count++;
            sum += x;
        }
        public void accept(double x) {
            count++;
        }
    }
    // The number of elements and the compensated sum of doubles.
    static class DoubleTotal extends End {
        final Kahan sum = new Kahan();
        long count;

        public void accept(double x) {
            count++;
            sum.add(x);
        }
        double total() {
            return sum.total();
        }
    }
    static class Reduce extends End {
        final BiFunction<Object, Object, Object> f;
        boolean some;
        Object x;

        Reduce(BiFunction<Object, Object, Object> f) {
            this.f = Objects.requireNonNull(f);
        }
        public void accept(Object y) {
            x = some ? f.apply(x, y) : y;
            some = true;
        }
    }
    static class ReduceInt extends End {
        final IntBinaryOperator f;
        boolean some;
        int x;

        ReduceInt(IntBinaryOperator f) {
            this.f = Objects.requireNonNull(f);
        }
        public void accept(int y) {
            x = some ? f.applyAsInt(x, y) : y;
            some = true;
        }
    }
    static class ReduceLong extends End {
        final LongBinaryOperator f;
        boolean some;
        long x;

        ReduceLong(LongBinaryOperator f) {
            this.f = Objects.requireNonNull(f);
        }
        public void accept(long y) {
            x = some ? f.applyAsLong(x, y) : y;
            some = true;
        }
    }
    static class ReduceDouble extends End {
        final DoubleBinaryOperator f;
        boolean some;
        double x;

        ReduceDouble(DoubleBinaryOperator f) {
            this.f = Objects.requireNonNull(f);
        }
        public void accept(double y) {
            x = some ? f.applyAsDouble(x, y) : y;
            some = true;
        }
    }
    // collect: puts every element into the same container.
    static class Collect extends End {
        final Supplier<Object> supplier;
        Object box;
        BiConsumer<Object, Object> o;
        ObjIntConsumer<Object> i;
        ObjLongConsumer<Object> l;
        ObjDoubleConsumer<Object> d;

        Collect(Supplier<?> supplier) {
            this.supplier = (Supplier<Object>) supplier;
        }
        void begin(long n) {
            box = supplier.get();
        }
        public void accept(Object x) {
            o.accept(box, x);
        }
        public void accept(int x) {
            i.accept(box, x);
        }
        public void accept(long x) {
            l.accept(box, x);
        }
        public void accept(double x) {
            d.accept(box, x);
        }
    }
    // Looks for an element for which the test says `what`.
    static class Match extends End {
        final boolean what;
        boolean found;
        Predicate<Object> o;
        IntPredicate i;
        LongPredicate l;
        DoublePredicate d;

        Match(boolean what) {
            this.what = what;
        }
        boolean cancelled() {
            return found;
        }
        public void accept(Object x) {
            if (!found && o.test(x) == what) found = true;
        }
        public void accept(int x) {
            if (!found && i.test(x) == what) found = true;
        }
        public void accept(long x) {
            if (!found && l.test(x) == what) found = true;
        }
        public void accept(double x) {
            if (!found && d.test(x) == what) found = true;
        }
    }
    // The first element. A number is kept in a box.
    static class Find extends End {
        boolean found;
        Object x;

        boolean cancelled() {
            return found;
        }
        public void accept(Object x) {
            if (!found) this.x = x;
            found = true;
        }
        public void accept(int x) {
            if (!found) accept(Integer.valueOf(x));
        }
        public void accept(long x) {
            if (!found) accept(Long.valueOf(x));
        }
        public void accept(double x) {
            if (!found) accept(Double.valueOf(x));
        }
    }
    // An array of the right size from the start if the size is known. A source can be wrong about it.
    abstract static class Fill extends End {
        // Below 0 if nobody knows.
        int known;
        int size;

        Fill(long known) {
            this.known = known < 0 || known >= Integer.MAX_VALUE - 8 ? -1 : (int) known;
        }
        void begin(long n) {
            // A size too large for a fixed array reaches the growing buffer only
            // after earlier steps (such as sorting) have checked their own sizes.
            if (n >= Integer.MAX_VALUE - 8) throw new OutOfMemoryError("Java heap space");
            if (known >= 0 && n != known) throw new IllegalStateException("Begin size " + n + " is not equal to fixed size " + known);
        }
        void end() {
            if (known >= 0 && size < known) throw new IllegalStateException("End size " + size + " is less than fixed size " + known);
        }
        void full() {
            if (known >= 0) throw new IllegalStateException("Accept exceeded fixed size of " + known);
        }
    }
    static class ToArray extends Fill {
        final IntFunction<?> maker;
        Object[] array;

        ToArray(IntFunction<?> maker, long known) {
            super(known);
            this.maker = maker;
            array = this.known < 0 ? new Object[16] : (Object[]) maker.apply(this.known);
        }
        void begin(long n) {
            if (known >= 0) known = array.length;
            super.begin(n);
        }
        public void accept(Object x) {
            if (size == array.length) {
                full();
                array = Copy.part(array, 0, size, size * 2);
            }
            array[size++] = x;
        }
        Object[] all() {
            if (known >= 0) return array;
            Object[] all = (Object[]) maker.apply(size);
            if (all == null) Fail.nothing("Cannot read the array length because \"array\" is null");
            if (all.length < size) throw new IndexOutOfBoundsException("does not fit");
            System.arraycopy(array, 0, all, 0, size);
            return all;
        }
    }
    static class ToInts extends Fill {
        int[] a;

        ToInts(long n) {
            super(n);
            a = new int[known < 0 ? 16 : known];
        }
        public void accept(int x) {
            if (size == a.length) {
                full();
                a = Arrays.copyOf(a, size * 2);
            }
            a[size++] = x;
        }
        int[] all() {
            return size == a.length ? a : Arrays.copyOf(a, size);
        }
    }
    static class ToLongs extends Fill {
        long[] a;

        ToLongs(long n) {
            super(n);
            a = new long[known < 0 ? 16 : known];
        }
        public void accept(long x) {
            if (size == a.length) {
                full();
                a = Arrays.copyOf(a, size * 2);
            }
            a[size++] = x;
        }
        long[] all() {
            return size == a.length ? a : Arrays.copyOf(a, size);
        }
    }
    static class ToDoubles extends Fill {
        double[] a;

        ToDoubles(long n) {
            super(n);
            a = new double[known < 0 ? 16 : known];
        }
        public void accept(double x) {
            if (size == a.length) {
                full();
                a = Arrays.copyOf(a, size * 2);
            }
            a[size++] = x;
        }
        double[] all() {
            return size == a.length ? a : Arrays.copyOf(a, size);
        }
    }
}
