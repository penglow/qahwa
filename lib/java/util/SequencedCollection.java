package java.util;

public interface SequencedCollection<E> extends Collection<E> {
    default void addFirst(E e) {
        Fail.unsupported(null); //@107
    }
    default void addLast(E e) {
        Fail.unsupported(null); //@125
    }
    default E getFirst() {
        return iterator().next(); //@141
    }
    default E getLast() {
        return reversed().iterator().next(); //@157
    }
    default E removeFirst() {
        Iterator<E> it = iterator(); //@176
        E e = it.next(); //@177
        it.remove(); //@178
        return e;
    }
    default E removeLast() {
        Iterator<E> it = reversed().iterator(); //@198
        E e = it.next(); //@199
        it.remove(); //@200
        return e;
    }
    SequencedCollection<E> reversed();
}
