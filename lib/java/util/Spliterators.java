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
        Source source;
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
            if (source != null) return;
            if (c instanceof PriorityQueue || c instanceof ArrayDeque) {
                source = AbstractCollection.sourceOf(c);
                source.snapshot();
                size = source.size();
            } else if (it == null) {
                it = c.iterator();
                size = c.size();
            }
        }
        private Ends.Each sink(Consumer<? super T> action) {
            Ends.Each s = new Ends.Each();
            s.o = (Consumer<Object>) action;
            return s;
        }
        public boolean tryAdvance(Consumer<? super T> action) {
            if (action == null) Fail.nothing(null);
            ensure();
            if (source != null) {
                if (size == 0) return false;
                size--;
                return source.one(sink(action));
            }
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
            if (source != null) source.all(sink(Objects.requireNonNull(action)));
            else Source.each(it, action);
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
    public static native <T> Spliterator<T> spliterator(Object[] a, int characteristics);
    public static native <T> Spliterator<T> spliterator(Object[] a, int from, int to, int characteristics);
    public static native Object spliterator(int[] a, int characteristics);
    public static native Object spliterator(int[] a, int from, int to, int characteristics);
    public static native Object spliterator(PrimitiveIterator.OfInt i, long size, int characteristics);
    public static native Object spliteratorUnknownSize(PrimitiveIterator.OfInt i, int characteristics);
    public static native Object spliterator(long[] a, int characteristics);
    public static native Object spliterator(long[] a, int from, int to, int characteristics);
    public static native Object spliterator(PrimitiveIterator.OfLong i, long size, int characteristics);
    public static native Object spliteratorUnknownSize(PrimitiveIterator.OfLong i, int characteristics);
    public static native Object spliterator(double[] a, int characteristics);
    public static native Object spliterator(double[] a, int from, int to, int characteristics);
    public static native Object spliterator(PrimitiveIterator.OfDouble i, long size, int characteristics);
    public static native Object spliteratorUnknownSize(PrimitiveIterator.OfDouble i, int characteristics);
}
