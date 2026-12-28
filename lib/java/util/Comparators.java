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
    static class Comparing<T, U> implements Comparator<T>, java.io.Serializable {
        private final Function<? super T, ? extends U> key;

        Comparing(Function<? super T, ? extends U> f) {
            key = f;
        }
        public int compare(T a, T b) {
            return Comparator.lambda$comparing$77a9974f$1((Function) key, a, b);
        }
    }
    static class ComparingWith<T, U> implements Comparator<T>, java.io.Serializable {
        private final Function<? super T, ? extends U> key;
        private final Comparator<? super U> cmp;

        ComparingWith(Function<? super T, ? extends U> f, Comparator<? super U> c) {
            key = f;
            cmp = c;
        }
        public int compare(T a, T b) {
            return Comparator.lambda$comparing$ea9a8b3a$1((Function) key, (Comparator) cmp, a, b);
        }
    }
    static class ComparingInt<T> implements Comparator<T>, java.io.Serializable {
        private final ToIntFunction<? super T> key;

        ComparingInt(ToIntFunction<? super T> f) {
            key = f;
        }
        public int compare(T a, T b) {
            return Comparator.lambda$comparingInt$7b0bb60$1((ToIntFunction) key, a, b);
        }
    }
    static class ComparingLong<T> implements Comparator<T>, java.io.Serializable {
        private final ToLongFunction<? super T> key;

        ComparingLong(ToLongFunction<? super T> f) {
            key = f;
        }
        public int compare(T a, T b) {
            return Comparator.lambda$comparingLong$6043328a$1((ToLongFunction) key, a, b);
        }
    }
    static class ComparingDouble<T> implements Comparator<T>, java.io.Serializable {
        private final ToDoubleFunction<? super T> key;

        ComparingDouble(ToDoubleFunction<? super T> f) {
            key = f;
        }
        public int compare(T a, T b) {
            return Comparator.lambda$comparingDouble$8dcf42ea$1((ToDoubleFunction) key, a, b);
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
    static class ByKey<K, V> implements Comparator<Map.Entry<K, V>>, java.io.Serializable {
        public int compare(Map.Entry<K, V> a, Map.Entry<K, V> b) {
            return Map.Entry.lambda$comparingByKey$bbdbfea9$1(a, b);
        }
    }
    static class ByValue<K, V> implements Comparator<Map.Entry<K, V>>, java.io.Serializable {
        public int compare(Map.Entry<K, V> a, Map.Entry<K, V> b) {
            return Map.Entry.lambda$comparingByValue$1065357e$1(a, b);
        }
    }
    static class ByKeyWith<K, V> implements Comparator<Map.Entry<K, V>>, java.io.Serializable {
        private final Comparator<? super K> cmp;

        ByKeyWith(Comparator<? super K> c) {
            cmp = c;
        }
        public int compare(Map.Entry<K, V> a, Map.Entry<K, V> b) {
            return Map.Entry.lambda$comparingByKey$6d558cbf$1(cmp, a, b);
        }
    }
    static class ByValueWith<K, V> implements Comparator<Map.Entry<K, V>>, java.io.Serializable {
        private final Comparator<? super V> cmp;

        ByValueWith(Comparator<? super V> c) {
            cmp = c;
        }
        public int compare(Map.Entry<K, V> a, Map.Entry<K, V> b) {
            return Map.Entry.lambda$comparingByValue$827a17d5$1(cmp, a, b);
        }
    }
}
