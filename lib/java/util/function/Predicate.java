package java.util.function;

public interface Predicate<T> {
    boolean test(T t);
    default Predicate<T> and(Predicate<? super T> other) {
        Objects.requireNonNull(other); //@68
        return t -> test(t) && other.test(t); //@69
    }
    default Predicate<T> negate() {
        return t -> !test(t); //@80
    }
    default Predicate<T> or(Predicate<? super T> other) {
        Objects.requireNonNull(other); //@100
        return t -> test(t) || other.test(t); //@101
    }
    static <T> Predicate<T> isEqual(Object targetRef) {
        return targetRef == null ? t -> t == null : t -> targetRef.equals(t); //@117
    }
    static <T> Predicate<T> not(Predicate<? super T> target) {
        Objects.requireNonNull(target); //@137
        return (Predicate<T>) target.negate();
    }
}
