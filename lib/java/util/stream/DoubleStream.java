package java.util.stream;

public interface DoubleStream extends BaseStream<Double, DoubleStream> {
    static DoubleStream empty() {
        return new Doubles(new Source.DoubleArray(new double[0], 0, 0));
    }
    static DoubleStream of(double t) {
        return new Doubles(new Source.DoubleArray(new double[] { t }, 0, 1));
    }
    static DoubleStream of(double... values) {
        return Arrays.stream(values);
    }
    static DoubleStream iterate(double seed, DoubleUnaryOperator f) {
        Objects.requireNonNull(f);
        return doubles(Stream.<Double>iterate(Double.valueOf(seed), x -> Double.valueOf(f.applyAsDouble(x.doubleValue()))));
    }
    static DoubleStream iterate(double seed, DoublePredicate hasNext, DoubleUnaryOperator next) {
        Objects.requireNonNull(next);
        Objects.requireNonNull(hasNext);
        return doubles(Stream.<Double>iterate(Double.valueOf(seed), x -> hasNext.test(x.doubleValue()), x -> Double.valueOf(next.applyAsDouble(x.doubleValue()))));
    }
    static DoubleStream generate(DoubleSupplier s) {
        Objects.requireNonNull(s);
        return doubles(Stream.<Double>generate(() -> Double.valueOf(s.getAsDouble())));
    }
    private static DoubleStream doubles(Stream<Double> boxes) {
        return boxes.mapToDouble(x -> x.doubleValue());
    }
    static DoubleStream concat(DoubleStream a, DoubleStream b) {
        return new Doubles(new Source.Both(a, b));
    }
    static Builder builder() {
        return new BuildingDoubles();
    }

    interface Builder extends DoubleConsumer {
        void accept(double t);
        default Builder add(double t) {
            accept(t);
            return this;
        }
        DoubleStream build();
    }
    @FunctionalInterface
    interface DoubleMapMultiConsumer {
        void accept(double value, DoubleConsumer dc);
    }

    default DoubleStream filter(DoublePredicate predicate) {
        return test(new Steps.Filter(), predicate, 0);
    }
    default DoubleStream takeWhile(DoublePredicate predicate) {
        return test(new Steps.While(true), predicate, Pipe.SHORT);
    }
    default DoubleStream dropWhile(DoublePredicate predicate) {
        return test(new Steps.While(false), predicate, 0);
    }
    private DoubleStream test(Steps.Filter s, DoublePredicate predicate, int won) {
        s.d = Objects.requireNonNull(predicate);
        return new Doubles(this, s, Pipe.SIZED, won);
    }
    default DoubleStream map(DoubleUnaryOperator mapper) {
        Steps.ToDouble s = new Steps.ToDouble();
        s.d = Objects.requireNonNull(mapper);
        return new Doubles(this, s, Pipe.SORTED | Pipe.DISTINCT, 0);
    }
    default <U> Stream<U> mapToObj(DoubleFunction<? extends U> mapper) {
        Steps.ToObject s = new Steps.ToObject();
        s.d = (DoubleFunction<Object>) Objects.requireNonNull(mapper);
        return new Ref<U>(this, s, Pipe.SORTED | Pipe.DISTINCT, 0);
    }
    default IntStream mapToInt(DoubleToIntFunction mapper) {
        Steps.ToInt s = new Steps.ToInt();
        s.d = Objects.requireNonNull(mapper);
        return new Ints(this, s, Pipe.SORTED | Pipe.DISTINCT, 0);
    }
    default LongStream mapToLong(DoubleToLongFunction mapper) {
        Steps.ToLong s = new Steps.ToLong();
        s.d = Objects.requireNonNull(mapper);
        return new Longs(this, s, Pipe.SORTED | Pipe.DISTINCT, 0);
    }
    default Stream<Double> boxed() {
        Steps.ToObject s = new Steps.ToObject();
        s.d = x -> Double.valueOf(x);
        return new Ref<Double>(this, s, 0, 0);
    }
    default DoubleStream flatMap(DoubleFunction<? extends DoubleStream> mapper) {
        Steps.Flat s = new Steps.Flat();
        s.d = (DoubleFunction<Object>) (Object) Objects.requireNonNull(mapper);
        return new Doubles(this, s, Pipe.KNOWN, 0);
    }
    default DoubleStream mapMulti(DoubleMapMultiConsumer mapper) {
        Steps.Multi s = new Steps.Multi();
        s.d = Objects.requireNonNull(mapper);
        return new Doubles(this, s, Pipe.KNOWN, 0);
    }
    default DoubleStream distinct() {
        return new Doubles(this, new Steps.Distinct(), Pipe.SIZED | Pipe.SORTED, 0);
    }
    default DoubleStream sorted() {
        boolean is = (((Pipe<?, ?>) this).flags & Pipe.SORTED) != 0;
        return new Doubles(this, is ? null : new Steps.SortedNumbers(Steps.SortedNumbers.DOUBLE, (((Pipe<?, ?>) this).flags & Pipe.SIZED) != 0), 0, Pipe.SORTED);
    }
    default DoubleStream peek(DoubleConsumer action) {
        Steps.Peek s = new Steps.Peek();
        s.d = Objects.requireNonNull(action);
        return new Doubles(this, s, 0, 0);
    }
    default DoubleStream limit(long maxSize) {
        return new Doubles(this, Steps.Slice.limit(maxSize), 0, Pipe.SHORT);
    }
    default DoubleStream skip(long n) {
        return n == 0 ? this : new Doubles(this, Steps.Slice.skip(n), 0, 0);
    }

    default void forEach(DoubleConsumer action) {
        Ends.Each end = new Ends.Each();
        end.d = action;
        ((Pipe<?, ?>) this).each(end, action);
    }
    default void forEachOrdered(DoubleConsumer action) {
        forEach(action);
    }
    default double[] toArray() {
        Pipe<?, ?> p = (Pipe<?, ?>) this;
        p.use();
        Ends.ToDoubles end = new Ends.ToDoubles(p.size());
        p.go(end, 0);
        return end.all();
    }
    default double reduce(double identity, DoubleBinaryOperator op) {
        Ends.ReduceDouble end = new Ends.ReduceDouble(op);
        end.some = true;
        end.x = identity;
        return ((Pipe<?, ?>) this).run(end, 0).x;
    }
    default OptionalDouble reduce(DoubleBinaryOperator op) {
        Ends.ReduceDouble end = ((Pipe<?, ?>) this).run(new Ends.ReduceDouble(op), 0);
        return end.some ? OptionalDouble.of(end.x) : OptionalDouble.empty();
    }
    default <R> R collect(Supplier<R> supplier, ObjDoubleConsumer<R> accumulator, BiConsumer<R, R> combiner) {
        Objects.requireNonNull(supplier);
        Objects.requireNonNull(accumulator);
        Objects.requireNonNull(combiner);
        Pipe<?, ?> p = (Pipe<?, ?>) this;
        p.use();
        Ends.Collect end = new Ends.Collect(supplier);
        end.d = (ObjDoubleConsumer<Object>) accumulator;
        p.go(end, 0);
        return (R) end.box;
    }
    default double sum() {
        return ((Pipe<?, ?>) this).run(new Ends.DoubleTotal(), 0).total();
    }
    default OptionalDouble min() {
        return reduce((a, b) -> Math.min(a, b));
    }
    default OptionalDouble max() {
        return reduce((a, b) -> Math.max(a, b));
    }
    default long count() {
        return ((Pipe<?, ?>) this).number();
    }
    default OptionalDouble average() {
        Ends.DoubleTotal end = ((Pipe<?, ?>) this).run(new Ends.DoubleTotal(), 0);
        return end.count > 0 ? OptionalDouble.of(end.total() / end.count) : OptionalDouble.empty();
    }
    default DoubleSummaryStatistics summaryStatistics() {
        DoubleSummaryStatistics all = new DoubleSummaryStatistics();
        forEach(all);
        return all;
    }
    default boolean anyMatch(DoublePredicate predicate) {
        return match(true, predicate);
    }
    default boolean allMatch(DoublePredicate predicate) {
        return !match(false, predicate);
    }
    default boolean noneMatch(DoublePredicate predicate) {
        return !match(true, predicate);
    }
    private boolean match(boolean what, DoublePredicate predicate) {
        Ends.Match end = new Ends.Match(what);
        end.d = Objects.requireNonNull(predicate);
        return ((Pipe<?, ?>) this).run(end, Pipe.SHORT).found;
    }
    default OptionalDouble findFirst() {
        Ends.Find end = ((Pipe<?, ?>) this).run(new Ends.Find(), Pipe.SHORT);
        return end.found ? OptionalDouble.of(((Double) end.x).doubleValue()) : OptionalDouble.empty();
    }
    default OptionalDouble findAny() {
        return findFirst();
    }
    PrimitiveIterator.OfDouble iterator();
}
