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
    // What `Comparators.Then` does, with the name that the JDK shows.
    static int lambda$thenComparing$36697e65$1(Comparator<Object> first, Comparator<Object> other, Object a, Object b) {
        int r = first.compare(a, b); //@220
        return r != 0 ? r : other.compare(a, b); //@221
    }
}
