package java.util;

public class LinkedHashSet<E> extends HashSet<E> implements SequencedSet<E>, Cloneable, java.io.Serializable {
    public LinkedHashSet() {
        super(new LinkedHashMap<E, Object>());
    }
    public LinkedHashSet(int initialCapacity) {
        super(initialCapacity, 0.75f, true); //@159
    }
    public LinkedHashSet(int initialCapacity, float loadFactor) {
        super(initialCapacity, loadFactor, true); //@143
    }
    public LinkedHashSet(Collection<? extends E> c) {
        super(new LinkedHashMap<E, Object>(Math.max(HashMap.roomFor(c.size()), 16))); //@182
        addAll(c);
    }
    Source source() {
        return new Source.Fresh((Collection<Object>) (Object) this);
    }
    private SequencedSet<E> keys() {
        return (SequencedSet<E>) (Object) ((LinkedHashMap<E, Object>) map).keySet();
    }
    public void addFirst(E e) {
        ((LinkedHashMap<E, Object>) map).putFirst(e, PRESENT);
    }
    public void addLast(E e) {
        ((LinkedHashMap<E, Object>) map).putLast(e, PRESENT);
    }
    public E getFirst() {
        return keys().getFirst(); //@264
    }
    public E getLast() {
        return keys().getLast(); //@274
    }
    public E removeFirst() {
        return keys().removeFirst(); //@284
    }
    public E removeLast() {
        return keys().removeLast(); //@294
    }
    public SequencedSet<E> reversed() {
        return new ReverseLinkedHashSetView<E>(this);
    }
    public static <T> LinkedHashSet<T> newLinkedHashSet(int numElements) {
        if (numElements < 0) Fail.argument("Negative number of elements: " + numElements); //@224
        return new LinkedHashSet<T>(HashMap.roomFor(numElements));
    }
}
