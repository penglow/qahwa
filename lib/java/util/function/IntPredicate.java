package java.util.function;

public interface IntPredicate {
    boolean test(int value);
    default IntPredicate and(IntPredicate other) {
        Objects.requireNonNull(other); //@69
        return value -> test(value) && other.test(value); //@70
    }
    default IntPredicate negate() {
        return value -> !test(value); //@81
    }
    default IntPredicate or(IntPredicate other) {
        Objects.requireNonNull(other); //@101
        return value -> test(value) || other.test(value); //@102
    }
}
