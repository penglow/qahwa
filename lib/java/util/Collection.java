package java.util;

public interface Collection<E> extends Iterable<E> {
    boolean add(E e);
    boolean addAll(Collection<? extends E> c);
    void clear();
    boolean contains(Object o);
    boolean containsAll(Collection<?> c);
    boolean equals(Object o);
    int hashCode();
    boolean isEmpty();
    Iterator<E> iterator();
    boolean remove(Object o);
    boolean removeAll(Collection<?> c);
    boolean retainAll(Collection<?> c);
    int size();
    Object[] toArray();
    <T> T[] toArray(T[] a);
    default <T> T[] toArray(IntFunction<T[]> generator) {
        return toArray(generator.apply(0)); //@418
    }
    default boolean removeIf(Predicate<? super E> filter) {
        Objects.requireNonNull(filter); //@577
        boolean removed = false;
        Iterator<E> each = iterator(); //@579
        while (each.hasNext()) { //@580
            if (filter.test(each.next())) { //@581
                each.remove(); //@582
                removed = true;
            }
        }
        return removed;
    }
    default Stream<E> stream() {
        return new Ref<E>(AbstractCollection.sourceOf(this));
    }
    default Stream<E> parallelStream() {
        return stream().parallel();
    }
    default Spliterator<E> spliterator() {
        int bits = Spliterator.SIZED;
        if (this instanceof Set) bits |= Spliterator.DISTINCT;
        if (this instanceof SortedSet) bits |= Spliterator.SORTED;
        if (this instanceof SequencedCollection) bits |= Spliterator.ORDERED;
        if (!(this instanceof Set) || this instanceof SequencedCollection && !(this instanceof SortedSet))
            bits |= Spliterator.SUBSIZED;
        return new Spliterators.Steps<E>(this, null, -1, bits);
    }
}
