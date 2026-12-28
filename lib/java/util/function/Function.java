package java.util.function;

public interface Function<T, R> {
    R apply(T t);
    default <V> Function<V, R> compose(Function<? super V, ? extends T> before) {
        Objects.requireNonNull(before); //@67
        return v -> apply(before.apply(v)); //@68
    }
    default <V> Function<T, V> andThen(Function<? super R, ? extends V> after) {
        Objects.requireNonNull(after); //@87
        return t -> after.apply(apply(t)); //@88
    }
    static <T> Function<T, T> identity() {
        return t -> t;
    }
}
