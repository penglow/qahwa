package java.util.function;

public interface BiConsumer<T, U> {
    void accept(T t, U u);
    default BiConsumer<T, U> andThen(BiConsumer<? super T, ? super U> after) {
        Objects.requireNonNull(after); //@68
        return (t, u) -> {
            accept(t, u); //@71
            after.accept(t, u); //@72
        };
    }
}
