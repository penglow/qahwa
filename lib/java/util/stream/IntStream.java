package java.util.stream;

public interface IntStream extends BaseStream<Integer, IntStream> {
    static IntStream empty() {
        return range(0, 0);
    }
    static IntStream of(int t) {
        return new Ints(new Source.IntArray(new int[] { t }, 0, 1));
    }
    static IntStream of(int... values) {
        return Arrays.stream(values);
    }
    static IntStream range(int startInclusive, int endExclusive) {
        return new Ints(new Source.Range(startInclusive, endExclusive, false));
    }
    static IntStream rangeClosed(int startInclusive, int endInclusive) {
        return new Ints(new Source.Range(startInclusive, endInclusive, true));
    }
    static IntStream iterate(int seed, IntUnaryOperator f) {
        Objects.requireNonNull(f);
        return ints(Stream.<Integer>iterate(Integer.valueOf(seed), x -> Integer.valueOf(f.applyAsInt(x.intValue()))));
    }
    static IntStream iterate(int seed, IntPredicate hasNext, IntUnaryOperator next) {
        Objects.requireNonNull(next);
        Objects.requireNonNull(hasNext);
        return ints(Stream.<Integer>iterate(Integer.valueOf(seed), x -> hasNext.test(x.intValue()), x -> Integer.valueOf(next.applyAsInt(x.intValue()))));
    }
    static IntStream generate(IntSupplier s) {
        Objects.requireNonNull(s);
        return ints(Stream.<Integer>generate(() -> Integer.valueOf(s.getAsInt())));
    }
    private static IntStream ints(Stream<Integer> boxes) {
        return boxes.mapToInt(x -> x.intValue());
    }
    static IntStream concat(IntStream a, IntStream b) {
        return new Ints(new Source.Both(a, b));
    }
    static Builder builder() {
        return new BuildingInts();
    }

    interface Builder extends IntConsumer {
        void accept(int t);
        default Builder add(int t) {
            accept(t);
            return this;
        }
        IntStream build();
    }
    @FunctionalInterface
    interface IntMapMultiConsumer {
        void accept(int value, IntConsumer ic);
    }

    default IntStream filter(IntPredicate predicate) {
        return test(new Steps.Filter(), predicate, 0);
    }
    default IntStream takeWhile(IntPredicate predicate) {
        return test(new Steps.While(true), predicate, Pipe.SHORT);
    }
    default IntStream dropWhile(IntPredicate predicate) {
        return test(new Steps.While(false), predicate, 0);
    }
    private IntStream test(Steps.Filter s, IntPredicate predicate, int won) {
        s.i = Objects.requireNonNull(predicate);
        return new Ints(this, s, Pipe.SIZED, won);
    }
    default IntStream map(IntUnaryOperator mapper) {
        Steps.ToInt s = new Steps.ToInt();
        s.i = Objects.requireNonNull(mapper);
        return new Ints(this, s, Pipe.SORTED | Pipe.DISTINCT, 0);
    }
    default <U> Stream<U> mapToObj(IntFunction<? extends U> mapper) {
        Steps.ToObject s = new Steps.ToObject();
        s.i = (IntFunction<Object>) Objects.requireNonNull(mapper);
        return new Ref<U>(this, s, Pipe.SORTED | Pipe.DISTINCT, 0);
    }
    default LongStream asLongStream() {
        Steps.ToLong s = new Steps.ToLong();
        s.i = x -> (long) x;
        return new Longs(this, s, 0, 0);
    }
    default DoubleStream asDoubleStream() {
        Steps.ToDouble s = new Steps.ToDouble();
        s.i = x -> (double) x;
        return new Doubles(this, s, Pipe.DISTINCT, 0);
    }
    default LongStream mapToLong(IntToLongFunction mapper) {
        Steps.ToLong s = new Steps.ToLong();
        s.i = Objects.requireNonNull(mapper);
        return new Longs(this, s, Pipe.SORTED | Pipe.DISTINCT, 0);
    }
    default DoubleStream mapToDouble(IntToDoubleFunction mapper) {
        Steps.ToDouble s = new Steps.ToDouble();
        s.i = Objects.requireNonNull(mapper);
        return new Doubles(this, s, Pipe.SORTED | Pipe.DISTINCT, 0);
    }
    default Stream<Integer> boxed() {
        Steps.ToObject s = new Steps.ToObject();
        s.i = x -> Integer.valueOf(x);
        return new Ref<Integer>(this, s, 0, 0);
    }
    default IntStream flatMap(IntFunction<? extends IntStream> mapper) {
        Steps.Flat s = new Steps.Flat();
        s.i = (IntFunction<Object>) (Object) Objects.requireNonNull(mapper);
        return new Ints(this, s, Pipe.KNOWN, 0);
    }
    default IntStream mapMulti(IntMapMultiConsumer mapper) {
        Steps.Multi s = new Steps.Multi();
        s.i = Objects.requireNonNull(mapper);
        return new Ints(this, s, Pipe.KNOWN, 0);
    }
    default IntStream distinct() {
        return new Ints(this, new Steps.Distinct(), Pipe.SIZED | Pipe.SORTED, 0);
    }
    default IntStream sorted() {
        boolean is = (((Pipe<?, ?>) this).flags & Pipe.SORTED) != 0;
        return new Ints(this, is ? null : new Steps.SortedNumbers(Steps.SortedNumbers.INT, (((Pipe<?, ?>) this).flags & Pipe.SIZED) != 0), 0, Pipe.SORTED);
    }
    default IntStream peek(IntConsumer action) {
        Steps.Peek s = new Steps.Peek();
        s.i = Objects.requireNonNull(action);
        return new Ints(this, s, 0, 0);
    }
    default IntStream limit(long maxSize) {
        return new Ints(this, Steps.Slice.limit(maxSize), 0, Pipe.SHORT);
    }
    default IntStream skip(long n) {
        return n == 0 ? this : new Ints(this, Steps.Slice.skip(n), 0, 0);
    }

    default void forEach(IntConsumer action) {
        Ends.Each end = new Ends.Each();
        end.i = action;
        ((Pipe<?, ?>) this).each(end, action);
    }
    default void forEachOrdered(IntConsumer action) {
        forEach(action);
    }
    default int[] toArray() {
        Pipe<?, ?> p = (Pipe<?, ?>) this;
        p.use();
        Ends.ToInts end = new Ends.ToInts(p.size());
        p.go(end, 0);
        return end.all();
    }
    default int reduce(int identity, IntBinaryOperator op) {
        Ends.ReduceInt end = new Ends.ReduceInt(op);
        end.some = true;
        end.x = identity;
        return ((Pipe<?, ?>) this).run(end, 0).x;
    }
    default OptionalInt reduce(IntBinaryOperator op) {
        Ends.ReduceInt end = ((Pipe<?, ?>) this).run(new Ends.ReduceInt(op), 0);
        return end.some ? OptionalInt.of(end.x) : OptionalInt.empty();
    }
    default <R> R collect(Supplier<R> supplier, ObjIntConsumer<R> accumulator, BiConsumer<R, R> combiner) {
        Objects.requireNonNull(supplier);
        Objects.requireNonNull(accumulator);
        Objects.requireNonNull(combiner);
        Pipe<?, ?> p = (Pipe<?, ?>) this;
        p.use();
        Ends.Collect end = new Ends.Collect(supplier);
        end.i = (ObjIntConsumer<Object>) accumulator;
        p.go(end, 0);
        return (R) end.box;
    }
    default int sum() {
        return (int) ((Pipe<?, ?>) this).run(new Ends.Total(), 0).sum;
    }
    default OptionalInt min() {
        return reduce((a, b) -> a <= b ? a : b);
    }
    default OptionalInt max() {
        return reduce((a, b) -> a >= b ? a : b);
    }
    default long count() {
        return ((Pipe<?, ?>) this).number();
    }
    default OptionalDouble average() {
        Ends.Total end = ((Pipe<?, ?>) this).run(new Ends.Total(), 0);
        return end.count > 0 ? OptionalDouble.of((double) end.sum / end.count) : OptionalDouble.empty();
    }
    default IntSummaryStatistics summaryStatistics() {
        IntSummaryStatistics all = new IntSummaryStatistics();
        forEach(all);
        return all;
    }
    default boolean anyMatch(IntPredicate predicate) {
        return match(true, predicate);
    }
    default boolean allMatch(IntPredicate predicate) {
        return !match(false, predicate);
    }
    default boolean noneMatch(IntPredicate predicate) {
        return !match(true, predicate);
    }
    private boolean match(boolean what, IntPredicate predicate) {
        Ends.Match end = new Ends.Match(what);
        end.i = Objects.requireNonNull(predicate);
        return ((Pipe<?, ?>) this).run(end, Pipe.SHORT).found;
    }
    default OptionalInt findFirst() {
        Ends.Find end = ((Pipe<?, ?>) this).run(new Ends.Find(), Pipe.SHORT);
        return end.found ? OptionalInt.of(((Integer) end.x).intValue()) : OptionalInt.empty();
    }
    default OptionalInt findAny() {
        return findFirst();
    }
    PrimitiveIterator.OfInt iterator();
}
