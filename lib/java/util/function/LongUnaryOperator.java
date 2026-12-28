package java.util.function;

public interface LongUnaryOperator {
    long applyAsLong(long operand);
    default LongUnaryOperator compose(LongUnaryOperator before) {
        Objects.requireNonNull(before); //@65
        return value -> applyAsLong(before.applyAsLong(value)); //@66
    }
    default LongUnaryOperator andThen(LongUnaryOperator after) {
        Objects.requireNonNull(after); //@83
        return value -> after.applyAsLong(applyAsLong(value)); //@84
    }
    static LongUnaryOperator identity() {
        return value -> value;
    }
}
