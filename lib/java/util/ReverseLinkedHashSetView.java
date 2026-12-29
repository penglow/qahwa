package java.util;

// The reverse-ordered view of a LinkedHashSet.
class ReverseLinkedHashSetView<E> extends AbstractSet<E> implements SequencedSet<E> {
    private final LinkedHashSet<E> set;

    ReverseLinkedHashSetView(LinkedHashSet<E> s) {
        set = s;
    }
    private SequencedSet<E> keys() {
        return (SequencedSet<E>) (Object) ((LinkedHashMap<E, Object>) set.map).keySet();
    }
    public Iterator<E> iterator() {
        return keys().reversed().iterator();
    }
    public int size() {
        return set.size();
    }
    public boolean isEmpty() {
        return set.isEmpty();
    }
    public boolean contains(Object o) {
        return set.contains(o);
    }
    public boolean add(E e) {
        return set.add(e);
    }
    public boolean remove(Object o) {
        return set.remove(o);
    }
    public void clear() {
        set.clear();
    }
    public void addFirst(E e) {
        set.addLast(e);
    }
    public void addLast(E e) {
        set.addFirst(e);
    }
    public E getFirst() {
        return set.getLast();
    }
    public E getLast() {
        return set.getFirst();
    }
    public E removeFirst() {
        return set.removeLast();
    }
    public E removeLast() {
        return set.removeFirst();
    }
    public SequencedSet<E> reversed() {
        return set;
    }
}
