package java.util.stream;

// A collector out of its functions. Without a finisher the container is the result.
final class CollectorImpl<T, A, R> implements Collector<T, A, R> {
    private final Supplier<A> supplier;
    private final BiConsumer<A, T> accumulator;
    private final BinaryOperator<A> combiner;
    private final Function<A, R> finisher;
    private final Traits traits;

    CollectorImpl(Supplier<A> supplier, BiConsumer<A, T> accumulator, BinaryOperator<A> combiner, Function<A, R> finisher, Characteristics... more) {
        this.supplier = Objects.requireNonNull(supplier);
        this.accumulator = Objects.requireNonNull(accumulator);
        this.combiner = Objects.requireNonNull(combiner);
        this.finisher = finisher;
        int bits = finisher == null ? 4 : 0;
        if (more == null) Fail.nothing(null);
        for (Characteristics c : more) {
            if (c == null) Fail.nothing("Cannot invoke \"Object.getClass()\" because \"e\" is null");
            bits |= 1 << c.ordinal();
        }
        traits = new Traits(bits);
    }
    public Supplier<A> supplier() {
        return supplier;
    }
    public BiConsumer<A, T> accumulator() {
        return accumulator;
    }
    public BinaryOperator<A> combiner() {
        return combiner;
    }
    public Function<A, R> finisher() {
        return finisher != null ? finisher : a -> (R) a;
    }
    public Set<Characteristics> characteristics() {
        return traits;
    }
    // What `c` makes of its full container.
    static <A, R> R finish(Collector<?, A, R> c, Object box) {
        return c.characteristics().contains(Characteristics.IDENTITY_FINISH) ? (R) box : c.finisher().apply((A) box);
    }

    // The characteristics of a collector: CONCURRENT is 1, UNORDERED 2 and IDENTITY_FINISH 4.
    static class Traits extends AbstractSet<Characteristics> {
        final int bits;

        Traits(int bits) {
            this.bits = bits;
        }
        // Those that a collector over two others keeps when it has a finisher of its own.
        static Characteristics[] rest(Set<Characteristics> a, Set<Characteristics> b) {
            Traits all = new Traits(3);
            int bits = 0;
            for (Characteristics c : all.all()) if (a.contains(c) && b.contains(c)) bits |= 1 << c.ordinal();
            return new Traits(bits).all();
        }
        private Characteristics[] all() {
            Characteristics[] a = new Characteristics[size()];
            int n = 0;
            if ((bits & 1) != 0) a[n++] = Characteristics.CONCURRENT;
            if ((bits & 2) != 0) a[n++] = Characteristics.UNORDERED;
            if ((bits & 4) != 0) a[n] = Characteristics.IDENTITY_FINISH;
            return a;
        }
        public int size() {
            return Integer.bitCount(bits);
        }
        public boolean contains(Object o) {
            return o instanceof Characteristics && (bits >> ((Characteristics) o).ordinal() & 1) != 0;
        }
        public boolean remove(Object o) {
            Fail.unsupported(null);
            return false;
        }
        public void clear() {
            if (bits != 0) Fail.unsupported(null);
        }
        public Iterator<Characteristics> iterator() {
            return Arrays.asList(all()).iterator();
        }
    }
}
