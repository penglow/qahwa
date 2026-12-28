package java.util.function;

public interface BinaryOperator<T> extends BiFunction<T, T, T> {
    static <T> BinaryOperator<T> minBy(Comparator<? super T> comparator) {
        Objects.requireNonNull(comparator); //@58
        return (a, b) -> comparator.compare(a, b) <= 0 ? a : b; //@59
    }
    static <T> BinaryOperator<T> maxBy(Comparator<? super T> comparator) {
        Objects.requireNonNull(comparator); //@73
        return (a, b) -> comparator.compare(a, b) >= 0 ? a : b; //@74
    }
}
