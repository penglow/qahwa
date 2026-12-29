package java.util;

public final class Spliterators {
    private Spliterators() { }

    public static <T> Spliterator<T> spliteratorUnknownSize(Iterator<? extends T> iterator, int characteristics) {
        if (iterator == null) throw new NullPointerException();
        return new Steps<T>(null, iterator, Long.MAX_VALUE, characteristics & ~(Spliterator.SIZED | Spliterator.SUBSIZED));
    }
    public static <T> Spliterator<T> spliterator(Iterator<? extends T> iterator, long size, int characteristics) {
        if (iterator == null) throw new NullPointerException();
        if ((characteristics & Spliterator.CONCURRENT) == 0) characteristics |= Spliterator.SIZED | Spliterator.SUBSIZED;
        return new Steps<T>(null, iterator, size, characteristics);
    }
    public static <T> Spliterator<T> spliterator(Collection<? extends T> c, int characteristics) {
        if (c == null) throw new NullPointerException();
        if ((characteristics & Spliterator.CONCURRENT) == 0) characteristics |= Spliterator.SIZED | Spliterator.SUBSIZED;
        return new Steps<T>(c, null, -1, characteristics);
    }

    static class Steps<T> implements Spliterator<T> {
        final Collection<? extends T> c;
        Iterator<? extends T> it;
        long size;
        final int characteristics;
        // Does the size go down? It does in the JDK's lists and queues.
        final boolean counts;

        Steps(Collection<? extends T> c, Iterator<? extends T> it, long size, int characteristics) {
            this.c = c;
            this.it = it;
            this.size = size;
            this.characteristics = characteristics;
            counts = c instanceof List && c instanceof RandomAccess || c instanceof LinkedList || c instanceof ArrayDeque || c instanceof PriorityQueue;
        }
        private void ensure() {
            if (it == null) {
                it = c.iterator();
                size = c.size();
            }
        }
        public boolean tryAdvance(Consumer<? super T> action) {
            if (action == null) Fail.nothing(null);
            ensure();
            if (!it.hasNext()) return false;
            if (counts) size--;
            action.accept((T) it.next());
            return true;
        }
        public Spliterator<T> trySplit() {
            Fail.later("trySplit() of a spliterator");
            return null;
        }
        public long estimateSize() {
            ensure();
            return size;
        }
        public int characteristics() {
            return characteristics;
        }
        public Comparator<? super T> getComparator() {
            if ((characteristics & Spliterator.SORTED) != 0) return null;
            throw new IllegalStateException();
        }
        public void forEachRemaining(Consumer<? super T> action) {
            ensure();
            if (counts) size = 0;
            Source.each(it, action);
        }
    }

    public abstract static class AbstractSpliterator<T> implements Spliterator<T> {
        final long est;
        final int characteristics;

        protected AbstractSpliterator(long est, int additionalCharacteristics) {
            this.est = est;
            characteristics = additionalCharacteristics;
            if ((additionalCharacteristics & Spliterator.SIZED) != 0) characteristics |= Spliterator.SUBSIZED;
        }
        public Spliterator<T> trySplit() {
            Fail.later("trySplit() of a spliterator");
            return null;
        }
        public long estimateSize() {
            return est;
        }
        public int characteristics() {
            return characteristics;
        }
    }
}
