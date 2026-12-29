package java.util;

interface SortedSet<E> extends Set<E> {
    Comparator<? super E> comparator();
}
