package java.util.stream;

// A collector out of its functions. Without a finisher the container is the result.
final class CollectorImpl<T, A, R> implements Collector<T, A, R> {
    private final Supplier<A> supplier;
    private final BiConsumer<A, T> accumulator;
    private final BinaryOperator<A> combiner;
    private final Function<A, R> finisher;
    private final Characteristics[] more;

    CollectorImpl(Supplier<A> supplier, BiConsumer<A, T> accumulator, BinaryOperator<A> combiner, Function<A, R> finisher, Characteristics... more) {
        this.supplier = Objects.requireNonNull(supplier);
        this.accumulator = Objects.requireNonNull(accumulator);
        this.combiner = Objects.requireNonNull(combiner);
        this.finisher = finisher;
        this.more = Objects.requireNonNull(more);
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
        HashSet<Characteristics> all = new HashSet<Characteristics>(Arrays.asList(more));
        if (finisher == null) all.add(Characteristics.IDENTITY_FINISH);
        return Collections.unmodifiableSet(all);
    }
    // What `c` makes of its full container.
    static <A, R> R finish(Collector<?, A, R> c, Object box) {
        boolean same = c instanceof CollectorImpl ? ((CollectorImpl<?, A, R>) c).finisher == null
            : c.characteristics().contains(Characteristics.IDENTITY_FINISH);
        return same ? (R) box : c.finisher().apply((A) box);
    }
}
