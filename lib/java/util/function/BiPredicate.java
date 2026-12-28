package java.util.function;

public interface BiPredicate<T, U> {
    boolean test(T t, U u);
    default BiPredicate<T, U> and(BiPredicate<? super T, ? super U> other) {
        Objects.requireNonNull(other); //@72
        return (t, u) -> test(t, u) && other.test(t, u); //@73
    }
    default BiPredicate<T, U> negate() {
        return (t, u) -> !test(t, u); //@84
    }
    default BiPredicate<T, U> or(BiPredicate<? super T, ? super U> other) {
        Objects.requireNonNull(other); //@104
        return (t, u) -> test(t, u) || other.test(t, u); //@105
    }
}
