package java.util.function;

public interface IntConsumer {
    void accept(int value);
    default IntConsumer andThen(IntConsumer after) {
        Objects.requireNonNull(after); //@64
        return value -> { accept(value); after.accept(value); }; //@65
    }
}
