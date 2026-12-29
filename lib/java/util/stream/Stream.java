package java.util.stream;

public interface Stream<T> extends BaseStream<T, Stream<T>> {
    static <T> Stream<T> empty() {
        return new Ref<T>(new Source.Array(new Object[0], 0, 0));
    }
    static <T> Stream<T> of(T t) {
        return new Ref<T>(new Source.Array(new Object[] { t }, 0, 1));
    }
    @SafeVarargs
    static <T> Stream<T> of(T... values) {
        return Arrays.stream(values);
    }
    static <T> Stream<T> ofNullable(T t) {
        return t == null ? Stream.<T>empty() : Stream.<T>of(t);
    }
    static <T> Stream<T> iterate(T seed, UnaryOperator<T> f) {
        Objects.requireNonNull(f);
        return new Ref<T>(new Source.Iterate<T>(seed, null, f));
    }
    static <T> Stream<T> iterate(T seed, Predicate<? super T> hasNext, UnaryOperator<T> next) {
        Objects.requireNonNull(next);
        Objects.requireNonNull(hasNext);
        return new Ref<T>(new Source.Iterate<T>(seed, hasNext, next));
    }
    static <T> Stream<T> generate(Supplier<? extends T> s) {
        Objects.requireNonNull(s);
        return new Ref<T>(new Source.Generate(s));
    }
    static <T> Stream<T> concat(Stream<? extends T> a, Stream<? extends T> b) {
        return new Ref<T>(new Source.Both(a, b));
    }
    static <T> Builder<T> builder() {
        return new Building<T>();
    }

    interface Builder<T> extends Consumer<T> {
        void accept(T t);
        default Builder<T> add(T t) {
            accept(t);
            return this;
        }
        Stream<T> build();
    }

    default Stream<T> filter(Predicate<? super T> predicate) {
        return new Ref<T>(this, new Steps.Filter().with(predicate), Pipe.SIZED, 0);
    }
    default Stream<T> takeWhile(Predicate<? super T> predicate) {
        return new Ref<T>(this, new Steps.While(true).with(predicate), Pipe.SIZED, Pipe.SHORT);
    }
    default Stream<T> dropWhile(Predicate<? super T> predicate) {
        return new Ref<T>(this, new Steps.While(false).with(predicate), Pipe.SIZED, 0);
    }
    default <R> Stream<R> map(Function<? super T, ? extends R> mapper) {
        Steps.ToObject s = new Steps.ToObject();
        s.o = (Function<Object, Object>) Objects.requireNonNull(mapper);
        return new Ref<R>(this, s, Pipe.SORTED | Pipe.DISTINCT, 0);
    }
    default IntStream mapToInt(ToIntFunction<? super T> mapper) {
        Steps.ToInt s = new Steps.ToInt();
        s.o = (ToIntFunction<Object>) Objects.requireNonNull(mapper);
        return new Ints(this, s, Pipe.SORTED | Pipe.DISTINCT, 0);
    }
    default LongStream mapToLong(ToLongFunction<? super T> mapper) {
        Steps.ToLong s = new Steps.ToLong();
        s.o = (ToLongFunction<Object>) Objects.requireNonNull(mapper);
        return new Longs(this, s, Pipe.SORTED | Pipe.DISTINCT, 0);
    }
    default DoubleStream mapToDouble(ToDoubleFunction<? super T> mapper) {
        Steps.ToDouble s = new Steps.ToDouble();
        s.o = (ToDoubleFunction<Object>) Objects.requireNonNull(mapper);
        return new Doubles(this, s, Pipe.SORTED | Pipe.DISTINCT, 0);
    }
    default <R> Stream<R> flatMap(Function<? super T, ? extends Stream<? extends R>> mapper) {
        return new Ref<R>(this, new Steps.Flat(mapper), Pipe.KNOWN, 0);
    }
    default IntStream flatMapToInt(Function<? super T, ? extends IntStream> mapper) {
        return new Ints(this, new Steps.Flat(mapper), Pipe.KNOWN, 0);
    }
    default LongStream flatMapToLong(Function<? super T, ? extends LongStream> mapper) {
        return new Longs(this, new Steps.Flat(mapper), Pipe.KNOWN, 0);
    }
    default DoubleStream flatMapToDouble(Function<? super T, ? extends DoubleStream> mapper) {
        return new Doubles(this, new Steps.Flat(mapper), Pipe.KNOWN, 0);
    }
    default <R> Stream<R> mapMulti(BiConsumer<? super T, ? super Consumer<R>> mapper) {
        return new Ref<R>(this, new Steps.Multi(mapper), Pipe.KNOWN, 0);
    }
    default IntStream mapMultiToInt(BiConsumer<? super T, ? super IntConsumer> mapper) {
        return new Ints(this, new Steps.Multi(mapper), Pipe.KNOWN, 0);
    }
    default LongStream mapMultiToLong(BiConsumer<? super T, ? super LongConsumer> mapper) {
        return new Longs(this, new Steps.Multi(mapper), Pipe.KNOWN, 0);
    }
    default DoubleStream mapMultiToDouble(BiConsumer<? super T, ? super DoubleConsumer> mapper) {
        return new Doubles(this, new Steps.Multi(mapper), Pipe.KNOWN, 0);
    }
    default Stream<T> distinct() {
        int flags = ((Pipe<?, ?>) this).flags;
        Sink s = (flags & Pipe.DISTINCT) != 0 ? null : (flags & Pipe.SORTED) != 0 ? new Steps.Neighbours() : new Steps.Distinct();
        return new Ref<T>(this, s, Pipe.SIZED, Pipe.DISTINCT);
    }
    default Stream<T> sorted() {
        int flags = ((Pipe<?, ?>) this).flags;
        boolean is = (flags & Pipe.SORTED) != 0;
        return new Ref<T>(this, is ? null : new Steps.Sorted((Comparator<Object>) (Object) Comparator.naturalOrder(), (flags & Pipe.SIZED) != 0), 0, Pipe.SORTED);
    }
    default Stream<T> sorted(Comparator<? super T> comparator) {
        int flags = ((Pipe<?, ?>) this).flags;
        Stream<T> s = new Ref<T>(this, new Steps.Sorted((Comparator<Object>) comparator, (flags & Pipe.SIZED) != 0), Pipe.SORTED, 0);
        Objects.requireNonNull(comparator);
        return s;
    }
    default Stream<T> peek(Consumer<? super T> action) {
        Steps.Peek s = new Steps.Peek();
        s.o = (Consumer<Object>) Objects.requireNonNull(action);
        return new Ref<T>(this, s, 0, 0);
    }
    default Stream<T> limit(long maxSize) {
        return new Ref<T>(this, Steps.Slice.limit(maxSize), 0, Pipe.SHORT);
    }
    default Stream<T> skip(long n) {
        return n == 0 ? this : new Ref<T>(this, Steps.Slice.skip(n), 0, 0);
    }

    default void forEach(Consumer<? super T> action) {
        Ends.Each end = new Ends.Each();
        end.o = (Consumer<Object>) action;
        ((Pipe<?, ?>) this).each(end, action);
    }
    default void forEachOrdered(Consumer<? super T> action) {
        forEach(action);
    }
    default Object[] toArray() {
        return toArray(n -> new Object[n]);
    }
    default <A> A[] toArray(IntFunction<A[]> generator) {
        Pipe<?, ?> p = (Pipe<?, ?>) this;
        p.use();
        Ends.ToArray end = new Ends.ToArray(generator, p.size());
        p.go(end, 0);
        return (A[]) end.all();
    }
    default List<T> toList() {
        return (List<T>) ImmutableCollections.listOfAny(toArray());
    }
    default T reduce(T identity, BinaryOperator<T> accumulator) {
        return this.<T>reduce(identity, accumulator, accumulator);
    }
    default Optional<T> reduce(BinaryOperator<T> accumulator) {
        Objects.requireNonNull(accumulator);
        Ends.Reduce end = new Ends.Reduce((BiFunction<Object, Object, Object>) (Object) accumulator);
        ((Pipe<?, ?>) this).run(end, 0);
        return end.some ? Optional.of((T) end.x) : Optional.<T>empty();
    }
    default <U> U reduce(U identity, BiFunction<U, ? super T, U> accumulator, BinaryOperator<U> combiner) {
        Objects.requireNonNull(accumulator);
        Objects.requireNonNull(combiner);
        Ends.Reduce end = new Ends.Reduce((BiFunction<Object, Object, Object>) (Object) accumulator);
        end.some = true;
        end.x = identity;
        return (U) ((Pipe<?, ?>) this).run(end, 0).x;
    }
    default <R> R collect(Supplier<R> supplier, BiConsumer<R, ? super T> accumulator, BiConsumer<R, R> combiner) {
        Objects.requireNonNull(supplier);
        Objects.requireNonNull(accumulator);
        Objects.requireNonNull(combiner);
        return (R) collected(this, supplier, accumulator);
    }
    default <R, A> R collect(Collector<? super T, A, R> collector) {
        Objects.requireNonNull(collector);
        Supplier<?> supplier = collector.supplier();
        BiConsumer<?, ?> accumulator = collector.accumulator();
        // Here all elements go into one container, but a collector of the program can notice the questions.
        collector.combiner();
        ((Pipe<?, ?>) this).check();
        collector.characteristics();
        Object box = collected(this, supplier, accumulator);
        return CollectorImpl.finish(collector, box);
    }
    private static Object collected(Object stream, Supplier<?> supplier, BiConsumer<?, ?> accumulator) {
        Pipe<?, ?> p = (Pipe<?, ?>) stream;
        p.use();
        Ends.Collect end = new Ends.Collect(supplier);
        end.o = (BiConsumer<Object, Object>) accumulator;
        p.go(end, 0);
        return end.box;
    }
    default Optional<T> min(Comparator<? super T> comparator) {
        return reduce(BinaryOperator.<T>minBy(comparator));
    }
    default Optional<T> max(Comparator<? super T> comparator) {
        return reduce(BinaryOperator.<T>maxBy(comparator));
    }
    default long count() {
        return ((Pipe<?, ?>) this).number();
    }
    default boolean anyMatch(Predicate<? super T> predicate) {
        return match(this, true, predicate);
    }
    default boolean allMatch(Predicate<? super T> predicate) {
        return !match(this, false, predicate);
    }
    default boolean noneMatch(Predicate<? super T> predicate) {
        return !match(this, true, predicate);
    }
    private static boolean match(Object stream, boolean what, Predicate<?> predicate) {
        Ends.Match end = new Ends.Match(what);
        end.o = (Predicate<Object>) Objects.requireNonNull(predicate);
        return ((Pipe<?, ?>) stream).run(end, Pipe.SHORT).found;
    }
    default Optional<T> findFirst() {
        Ends.Find end = ((Pipe<?, ?>) this).run(new Ends.Find(), Pipe.SHORT);
        return end.found ? Optional.of((T) end.x) : Optional.<T>empty();
    }
    default Optional<T> findAny() {
        return findFirst();
    }
}
