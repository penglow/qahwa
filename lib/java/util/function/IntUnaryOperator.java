package java.util.function;

public interface IntUnaryOperator {
    int applyAsInt(int operand);
    default IntUnaryOperator compose(IntUnaryOperator before) {
        Objects.requireNonNull(before); //@65
        return value -> applyAsInt(before.applyAsInt(value)); //@66
    }
    default IntUnaryOperator andThen(IntUnaryOperator after) {
        Objects.requireNonNull(after); //@83
        return value -> after.applyAsInt(applyAsInt(value)); //@84
    }
    static IntUnaryOperator identity() {
        return value -> value;
    }
}
