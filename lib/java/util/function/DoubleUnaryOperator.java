package java.util.function;

public interface DoubleUnaryOperator {
    double applyAsDouble(double operand);
    default DoubleUnaryOperator compose(DoubleUnaryOperator before) {
        Objects.requireNonNull(before); //@65
        return value -> applyAsDouble(before.applyAsDouble(value)); //@66
    }
    default DoubleUnaryOperator andThen(DoubleUnaryOperator after) {
        Objects.requireNonNull(after); //@83
        return value -> after.applyAsDouble(applyAsDouble(value)); //@84
    }
    static DoubleUnaryOperator identity() {
        return value -> value;
    }
}
