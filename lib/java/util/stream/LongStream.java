package java.util.stream;

public interface LongStream extends BaseStream<Long, LongStream> {
    static LongStream empty() {
        return range(0, 0);
    }
    static LongStream of(long t) {
        return new Longs(new Source.LongArray(new long[] { t }, 0, 1));
    }
    static LongStream of(long... values) {
        return Arrays.stream(values);
    }
    static LongStream range(long startInclusive, long endExclusive) {
        return new Longs(new Source.LongRange(startInclusive, endExclusive, false));
    }
    static LongStream rangeClosed(long startInclusive, long endInclusive) {
        return new Longs(new Source.LongRange(startInclusive, endInclusive, true));
    }
    static LongStream iterate(long seed, LongUnaryOperator f) {
        Objects.requireNonNull(f);
        return longs(Stream.<Long>iterate(Long.valueOf(seed), x -> Long.valueOf(f.applyAsLong(x.longValue()))));
    }
    static LongStream iterate(long seed, LongPredicate hasNext, LongUnaryOperator next) {
        Objects.requireNonNull(next);
        Objects.requireNonNull(hasNext);
        return longs(Stream.<Long>iterate(Long.valueOf(seed), x -> hasNext.test(x.longValue()), x -> Long.valueOf(next.applyAsLong(x.longValue()))));
    }
    static LongStream generate(LongSupplier s) {
        Objects.requireNonNull(s);
        return longs(Stream.<Long>generate(() -> Long.valueOf(s.getAsLong())));
    }
    private static LongStream longs(Stream<Long> boxes) {
        return boxes.mapToLong(x -> x.longValue());
    }
    static LongStream concat(LongStream a, LongStream b) {
        return new Longs(new Source.Both(a, b));
    }
    static Builder builder() {
        return new BuildingLongs();
    }

    interface Builder extends LongConsumer {
        void accept(long t);
        default Builder add(long t) {
            accept(t);
            return this;
        }
        LongStream build();
    }
    @FunctionalInterface
    interface LongMapMultiConsumer {
        void accept(long value, LongConsumer lc);
    }

    default LongStream filter(LongPredicate predicate) {
        return test(new Steps.Filter(), predicate, 0);
    }
    default LongStream takeWhile(LongPredicate predicate) {
        return test(new Steps.While(true), predicate, Pipe.SHORT);
    }
    default LongStream dropWhile(LongPredicate predicate) {
        return test(new Steps.While(false), predicate, 0);
    }
    private LongStream test(Steps.Filter s, LongPredicate predicate, int won) {
        s.l = Objects.requireNonNull(predicate);
        return new Longs(this, s, Pipe.SIZED, won);
    }
    default LongStream map(LongUnaryOperator mapper) {
        Steps.ToLong s = new Steps.ToLong();
        s.l = Objects.requireNonNull(mapper);
        return new Longs(this, s, Pipe.SORTED | Pipe.DISTINCT, 0);
    }
    default <U> Stream<U> mapToObj(LongFunction<? extends U> mapper) {
        Steps.ToObject s = new Steps.ToObject();
        s.l = (LongFunction<Object>) Objects.requireNonNull(mapper);
        return new Ref<U>(this, s, Pipe.SORTED | Pipe.DISTINCT, 0);
    }
    default IntStream mapToInt(LongToIntFunction mapper) {
        Steps.ToInt s = new Steps.ToInt();
        s.l = Objects.requireNonNull(mapper);
        return new Ints(this, s, Pipe.SORTED | Pipe.DISTINCT, 0);
    }
    default DoubleStream mapToDouble(LongToDoubleFunction mapper) {
        Steps.ToDouble s = new Steps.ToDouble();
        s.l = Objects.requireNonNull(mapper);
        return new Doubles(this, s, Pipe.SORTED | Pipe.DISTINCT, 0);
    }
    default Stream<Long> boxed() {
        Steps.ToObject s = new Steps.ToObject();
        s.l = x -> Long.valueOf(x);
        return new Ref<Long>(this, s, 0, 0);
    }
    default LongStream flatMap(LongFunction<? extends LongStream> mapper) {
        Steps.Flat s = new Steps.Flat();
        s.l = (LongFunction<Object>) (Object) Objects.requireNonNull(mapper);
        return new Longs(this, s, Pipe.KNOWN, 0);
    }
    default LongStream mapMulti(LongMapMultiConsumer mapper) {
        Steps.Multi s = new Steps.Multi();
        s.l = Objects.requireNonNull(mapper);
        return new Longs(this, s, Pipe.KNOWN, 0);
    }
    default LongStream distinct() {
        return new Longs(this, new Steps.Distinct(), Pipe.SIZED | Pipe.SORTED, 0);
    }
    default LongStream sorted() {
        boolean is = (((Pipe<?, ?>) this).flags & Pipe.SORTED) != 0;
        return new Longs(this, is ? null : new Steps.SortedNumbers(Steps.SortedNumbers.LONG, (((Pipe<?, ?>) this).flags & Pipe.SIZED) != 0), 0, Pipe.SORTED);
    }
    default LongStream peek(LongConsumer action) {
        Steps.Peek s = new Steps.Peek();
        s.l = Objects.requireNonNull(action);
        return new Longs(this, s, 0, 0);
    }
    default LongStream limit(long maxSize) {
        return new Longs(this, Steps.Slice.limit(maxSize), 0, Pipe.SHORT);
    }
    default LongStream skip(long n) {
        return n == 0 ? this : new Longs(this, Steps.Slice.skip(n), 0, 0);
    }
    default DoubleStream asDoubleStream() {
        Steps.ToDouble s = new Steps.ToDouble();
        s.l = x -> (double) x;
        return new Doubles(this, s, Pipe.DISTINCT, 0);
    }

    default void forEach(LongConsumer action) {
        Ends.Each end = new Ends.Each();
        end.l = action;
        ((Pipe<?, ?>) this).each(end, action);
    }
    default void forEachOrdered(LongConsumer action) {
        forEach(action);
    }
    default long[] toArray() {
        Pipe<?, ?> p = (Pipe<?, ?>) this;
        p.use();
        Ends.ToLongs end = new Ends.ToLongs(p.size());
        p.go(end, 0);
        return end.all();
    }
    default long reduce(long identity, LongBinaryOperator op) {
        Ends.ReduceLong end = new Ends.ReduceLong(op);
        end.some = true;
        end.x = identity;
        return ((Pipe<?, ?>) this).run(end, 0).x;
    }
    default OptionalLong reduce(LongBinaryOperator op) {
        Ends.ReduceLong end = ((Pipe<?, ?>) this).run(new Ends.ReduceLong(op), 0);
        return end.some ? OptionalLong.of(end.x) : OptionalLong.empty();
    }
    default <R> R collect(Supplier<R> supplier, ObjLongConsumer<R> accumulator, BiConsumer<R, R> combiner) {
        Objects.requireNonNull(supplier);
        Objects.requireNonNull(accumulator);
        Objects.requireNonNull(combiner);
        Pipe<?, ?> p = (Pipe<?, ?>) this;
        p.use();
        Ends.Collect end = new Ends.Collect(supplier);
        end.l = (ObjLongConsumer<Object>) accumulator;
        p.go(end, 0);
        return (R) end.box;
    }
    default long sum() {
        return ((Pipe<?, ?>) this).run(new Ends.Total(), 0).sum;
    }
    default OptionalLong min() {
        return reduce((a, b) -> a <= b ? a : b);
    }
    default OptionalLong max() {
        return reduce((a, b) -> a >= b ? a : b);
    }
    default long count() {
        return ((Pipe<?, ?>) this).number();
    }
    default OptionalDouble average() {
        Ends.Total end = ((Pipe<?, ?>) this).run(new Ends.Total(), 0);
        return end.count > 0 ? OptionalDouble.of((double) end.sum / end.count) : OptionalDouble.empty();
    }
    default LongSummaryStatistics summaryStatistics() {
        LongSummaryStatistics all = new LongSummaryStatistics();
        forEach(all);
        return all;
    }
    default boolean anyMatch(LongPredicate predicate) {
        return match(true, predicate);
    }
    default boolean allMatch(LongPredicate predicate) {
        return !match(false, predicate);
    }
    default boolean noneMatch(LongPredicate predicate) {
        return !match(true, predicate);
    }
    private boolean match(boolean what, LongPredicate predicate) {
        Ends.Match end = new Ends.Match(what);
        end.l = Objects.requireNonNull(predicate);
        return ((Pipe<?, ?>) this).run(end, Pipe.SHORT).found;
    }
    default OptionalLong findFirst() {
        Ends.Find end = ((Pipe<?, ?>) this).run(new Ends.Find(), Pipe.SHORT);
        return end.found ? OptionalLong.of(((Long) end.x).longValue()) : OptionalLong.empty();
    }
    default OptionalLong findAny() {
        return findFirst();
    }
    PrimitiveIterator.OfLong iterator();
}
