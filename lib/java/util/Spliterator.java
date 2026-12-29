package java.util;

public interface Spliterator<T> {
    int DISTINCT = 0x00000001;
    int SORTED = 0x00000004;
    int ORDERED = 0x00000010;
    int SIZED = 0x00000040;
    int NONNULL = 0x00000100;
    int IMMUTABLE = 0x00000400;
    int CONCURRENT = 0x00001000;
    int SUBSIZED = 0x00004000;

    boolean tryAdvance(Consumer<? super T> action);
    Spliterator<T> trySplit();
    long estimateSize();
    int characteristics();
    default void forEachRemaining(Consumer<? super T> action) {
        while (tryAdvance(action)) { }
    }
    default long getExactSizeIfKnown() {
        return (characteristics() & SIZED) == 0 ? -1 : estimateSize();
    }
    default boolean hasCharacteristics(int c) {
        return (characteristics() & c) == c;
    }
    default Comparator<? super T> getComparator() {
        throw new IllegalStateException();
    }
}
