package java.util.function;

public interface Consumer<T> {
    void accept(T t);
    default Consumer<T> andThen(Consumer<? super T> after) {
        Objects.requireNonNull(after); //@64
        return t -> { accept(t); after.accept(t); }; //@65
    }
}
