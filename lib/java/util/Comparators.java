package java.util;

class Comparators {
    static final Comparator<?> NATURAL = new NaturalOrderComparator();

    static class NaturalOrderComparator implements Comparator<Object> {
        public int compare(Object a, Object b) {
            return compare((Comparable) a, (Comparable) b); //@47
        }
        private int compare(Comparable<Object> c1, Comparable<Object> c2) {
            return c1.compareTo(c2); //@52
        }
        public Comparator<Object> reversed() {
            return (Comparator<Object>) Collections.REVERSE;
        }
        public String toString() {
            return "INSTANCE";
        }
    }

    static class Then<T> implements Comparator<T>, java.io.Serializable {
        private final Comparator<Object> first, other;

        Then(Comparator<? super T> a, Comparator<? super T> b) {
            first = (Comparator<Object>) a;
            other = (Comparator<Object>) b;
        }
        public int compare(T a, T b) {
            return Comparator.lambda$thenComparing$36697e65$1(first, other, a, b);
        }
    }

    static final class NullComparator<T> implements Comparator<T>, java.io.Serializable {
        private final boolean nullFirst;
        private final Comparator<T> real;

        NullComparator(boolean n, Comparator<? super T> c) {
            nullFirst = n;
            real = (Comparator<T>) c;
        }
        public int compare(T a, T b) {
            if (a == null) return b == null ? 0 : nullFirst ? -1 : 1;
            if (b == null) return nullFirst ? 1 : -1;
            return real == null ? 0 : real.compare(a, b); //@85
        }
        public Comparator<T> thenComparing(Comparator<? super T> other) {
            Objects.requireNonNull(other);
            return new NullComparator<T>(nullFirst, real == null ? other : real.thenComparing(other));
        }
        public Comparator<T> reversed() {
            return new NullComparator<T>(!nullFirst, real == null ? null : real.reversed());
        }
    }
}
