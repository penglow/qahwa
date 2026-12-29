package java.util;

public interface SortedSet<E> extends Set<E>, SequencedSet<E> {
    Comparator<? super E> comparator();
    SortedSet<E> subSet(E fromElement, E toElement);
    SortedSet<E> headSet(E toElement);
    SortedSet<E> tailSet(E fromElement);
    E first();
    E last();

    default void addFirst(E e) {
        Fail.unsupported(null);
    }
    default void addLast(E e) {
        Fail.unsupported(null);
    }
    default E getFirst() {
        return first(); //@307
    }
    default E getLast() {
        return last(); //@320
    }
    default E removeFirst() {
        E e = first();
        remove(e);
        return e;
    }
    default E removeLast() {
        E e = last();
        remove(e);
        return e;
    }
    default SortedSet<E> reversed() {
        Fail.later("reversed of this SortedSet");
        return null;
    }
}
