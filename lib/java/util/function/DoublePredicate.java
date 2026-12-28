package java.util.function;

public interface DoublePredicate {
    boolean test(double value);
    default DoublePredicate and(DoublePredicate other) {
        Objects.requireNonNull(other); //@69
        return value -> test(value) && other.test(value); //@70
    }
    default DoublePredicate negate() {
        return value -> !test(value); //@81
    }
    default DoublePredicate or(DoublePredicate other) {
        Objects.requireNonNull(other); //@101
        return value -> test(value) || other.test(value); //@102
    }
}
