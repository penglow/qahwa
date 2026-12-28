package java.util.function;

public interface DoubleConsumer {
    void accept(double value);
    default DoubleConsumer andThen(DoubleConsumer after) {
        Objects.requireNonNull(after); //@64
        return value -> { accept(value); after.accept(value); }; //@65
    }
}
