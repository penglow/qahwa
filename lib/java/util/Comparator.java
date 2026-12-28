package java.util;

public interface Comparator<T> {
    int compare(T a, T b);
    boolean equals(Object o);
    static <T extends Comparable<? super T>> Comparator<T> naturalOrder() {
        return (Comparator<T>) Comparators.NATURAL;
    }
    static <T> Comparator<T> nullsFirst(Comparator<? super T> c) {
        return new Comparators.NullComparator<T>(true, c);
    }
    static <T> Comparator<T> nullsLast(Comparator<? super T> c) {
        return new Comparators.NullComparator<T>(false, c);
    }
    static <T extends Comparable<? super T>> Comparator<T> reverseOrder() {
        return Collections.reverseOrder();
    }
    default Comparator<T> reversed() {
        return Collections.reverseOrder(this);
    }
    default Comparator<T> thenComparing(Comparator<? super T> other) {
        Objects.requireNonNull(other); //@218
        return new Comparators.Then<T>(this, other);
    }
    default <U> Comparator<T> thenComparing(Function<? super T, ? extends U> keyExtractor, Comparator<? super U> keyComparator) {
        return thenComparing(comparing(keyExtractor, keyComparator)); //@246
    }
    default <U extends Comparable<? super U>> Comparator<T> thenComparing(Function<? super T, ? extends U> keyExtractor) {
        return thenComparing(comparing(keyExtractor)); //@269
    }
    default Comparator<T> thenComparingInt(ToIntFunction<? super T> keyExtractor) {
        return thenComparing(comparingInt(keyExtractor)); //@288
    }
    default Comparator<T> thenComparingLong(ToLongFunction<? super T> keyExtractor) {
        return thenComparing(comparingLong(keyExtractor)); //@307
    }
    default Comparator<T> thenComparingDouble(ToDoubleFunction<? super T> keyExtractor) {
        return thenComparing(comparingDouble(keyExtractor)); //@326
    }
    static <T, U> Comparator<T> comparing(Function<? super T, ? extends U> keyExtractor, Comparator<? super U> keyComparator) {
        Objects.requireNonNull(keyExtractor); //@437
        Objects.requireNonNull(keyComparator); //@438
        return new Comparators.ComparingWith<T, U>(keyExtractor, keyComparator);
    }
    static <T, U extends Comparable<? super U>> Comparator<T> comparing(Function<? super T, ? extends U> keyExtractor) {
        Objects.requireNonNull(keyExtractor); //@471
        return new Comparators.Comparing<T, U>(keyExtractor);
    }
    static <T> Comparator<T> comparingInt(ToIntFunction<? super T> keyExtractor) {
        Objects.requireNonNull(keyExtractor); //@492
        return new Comparators.ComparingInt<T>(keyExtractor);
    }
    static <T> Comparator<T> comparingLong(ToLongFunction<? super T> keyExtractor) {
        Objects.requireNonNull(keyExtractor); //@513
        return new Comparators.ComparingLong<T>(keyExtractor);
    }
    static <T> Comparator<T> comparingDouble(ToDoubleFunction<? super T> keyExtractor) {
        Objects.requireNonNull(keyExtractor); //@534
        return new Comparators.ComparingDouble<T>(keyExtractor);
    }
    // What `Comparators.Then` does, with the name that the JDK shows.
    static int lambda$thenComparing$36697e65$1(Comparator<Object> first, Comparator<Object> other, Object a, Object b) {
        int r = first.compare(a, b); //@220
        return r != 0 ? r : other.compare(a, b); //@221
    }
    static int lambda$comparing$77a9974f$1(Function<Object, Comparable<Object>> key, Object a, Object b) {
        return key.apply(a).compareTo(key.apply(b)); //@473
    }
    static int lambda$comparing$ea9a8b3a$1(Function<Object, Object> key, Comparator<Object> cmp, Object a, Object b) {
        return cmp.compare(key.apply(a), key.apply(b)); //@440
    }
    static int lambda$comparingInt$7b0bb60$1(ToIntFunction<Object> key, Object a, Object b) {
        return Integer.compare(key.applyAsInt(a), key.applyAsInt(b)); //@494
    }
    static int lambda$comparingLong$6043328a$1(ToLongFunction<Object> key, Object a, Object b) {
        return Long.compare(key.applyAsLong(a), key.applyAsLong(b)); //@515
    }
    static int lambda$comparingDouble$8dcf42ea$1(ToDoubleFunction<Object> key, Object a, Object b) {
        return Double.compare(key.applyAsDouble(a), key.applyAsDouble(b)); //@536
    }
}
