package java.util.stream;

public interface Collector<T, A, R> {
    Supplier<A> supplier();
    BiConsumer<A, T> accumulator();
    BinaryOperator<A> combiner();
    Function<A, R> finisher();
    Set<Characteristics> characteristics();

    static <T, R> Collector<T, R, R> of(Supplier<R> supplier, BiConsumer<R, T> accumulator, BinaryOperator<R> combiner, Characteristics... characteristics) {
        return new CollectorImpl<T, R, R>(supplier, accumulator, combiner, null, characteristics);
    }
    static <T, A, R> Collector<T, A, R> of(Supplier<A> supplier, BiConsumer<A, T> accumulator, BinaryOperator<A> combiner, Function<A, R> finisher, Characteristics... characteristics) {
        Objects.requireNonNull(finisher);
        return new CollectorImpl<T, A, R>(supplier, accumulator, combiner, finisher, characteristics);
    }

    enum Characteristics { CONCURRENT, UNORDERED, IDENTITY_FINISH }
}
