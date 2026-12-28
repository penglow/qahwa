package java.util.function;

public interface LongPredicate {
    boolean test(long value);
    default LongPredicate and(LongPredicate other) {
        Objects.requireNonNull(other); //@69
        return value -> test(value) && other.test(value); //@70
    }
    default LongPredicate negate() {
        return value -> !test(value); //@81
    }
    default LongPredicate or(LongPredicate other) {
        Objects.requireNonNull(other); //@101
        return value -> test(value) || other.test(value); //@102
    }
}
