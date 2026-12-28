package java.util;

public interface Iterator<E> {
    boolean hasNext();
    E next();
    default void remove() {
        Fail.unsupported("remove"); //@102
    }
    default void forEachRemaining(Consumer<? super E> action) {
        Objects.requireNonNull(action); //@131
        while (hasNext()) //@132
            action.accept(next()); //@133
    }
}
