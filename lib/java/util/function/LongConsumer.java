package java.util.function;

public interface LongConsumer {
    void accept(long value);
    default LongConsumer andThen(LongConsumer after) {
        Objects.requireNonNull(after); //@64
        return value -> { accept(value); after.accept(value); }; //@65
    }
}
