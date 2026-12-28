package java.util;

public interface List<E> extends SequencedCollection<E> {
    boolean add(E e);
    void add(int i, E e);
    boolean addAll(Collection<? extends E> c);
    boolean addAll(int i, Collection<? extends E> c);
    default void addFirst(E e) {
        add(0, e); //@794
    }
    default void addLast(E e) {
        add(e); //@808
    }
    void clear();
    boolean contains(Object o);
    boolean containsAll(Collection<?> c);
    static <E> List<E> copyOf(Collection<? extends E> c) {
        return ImmutableCollections.listCopy(c); //@1191
    }
    boolean equals(Object o);
    E get(int i);
    default E getFirst() {
        if (isEmpty()) //@822
            Fail.element(); //@823
        return get(0); //@825
    }
    default E getLast() {
        if (isEmpty()) //@840
            Fail.element(); //@841
        return get(size() - 1); //@843
    }
    int hashCode();
    int indexOf(Object o);
    boolean isEmpty();
    Iterator<E> iterator();
    int lastIndexOf(Object o);
    ListIterator<E> listIterator();
    ListIterator<E> listIterator(int i);
    static <E> List<E> of() {
        return (List<E>) ImmutableCollections.EMPTY_LIST;
    }
    static <E> List<E> of(E a) {
        return new ImmutableCollections.List12<E>(a); //@935
    }
    static <E> List<E> of(E a, E b) {
        return new ImmutableCollections.List12<E>(a, b); //@952
    }
    static <E> List<E> of(E a, E b, E c) {
        return ImmutableCollections.listFromTrustedArray(a, b, c); //@970
    }
    static <E> List<E> of(E a, E b, E c, E d) {
        return ImmutableCollections.listFromTrustedArray(a, b, c, d); //@989
    }
    static <E> List<E> of(E a, E b, E c, E d, E e) {
        return ImmutableCollections.listFromTrustedArray(a, b, c, d, e); //@1009
    }
    static <E> List<E> of(E a, E b, E c, E d, E e, E f) {
        return ImmutableCollections.listFromTrustedArray(a, b, c, d, e, f); //@1030
    }
    static <E> List<E> of(E a, E b, E c, E d, E e, E f, E g) {
        return ImmutableCollections.listFromTrustedArray(a, b, c, d, e, f, g); //@1053
    }
    static <E> List<E> of(E a, E b, E c, E d, E e, E f, E g, E h) {
        return ImmutableCollections.listFromTrustedArray(a, b, c, d, e, f, g, h); //@1077
    }
    static <E> List<E> of(E a, E b, E c, E d, E e, E f, E g, E h, E i) {
        return ImmutableCollections.listFromTrustedArray(a, b, c, d, e, f, g, h, i); //@1102
    }
    static <E> List<E> of(E a, E b, E c, E d, E e, E f, E g, E h, E i, E j) {
        return ImmutableCollections.listFromTrustedArray(a, b, c, d, e, f, g, h, i, j); //@1128
    }
    static <E> List<E> of(E... elements) {
        int n = elements.length; //@1160
        if (n == 0) return of();
        if (n == 1) return new ImmutableCollections.List12<E>(elements[0]); //@1166
        if (n == 2) return new ImmutableCollections.List12<E>(elements[0], elements[1]); //@1168
        return ImmutableCollections.listFromArray(elements); //@1170
    }
    E remove(int i);
    boolean remove(Object o);
    boolean removeAll(Collection<?> c);
    default E removeFirst() {
        if (isEmpty()) //@859
            Fail.element(); //@860
        return remove(0); //@862
    }
    default E removeLast() {
        if (isEmpty()) //@878
            Fail.element(); //@879
        return remove(size() - 1); //@881
    }
    boolean retainAll(Collection<?> c);
    default void replaceAll(UnaryOperator<E> operator) {
        Objects.requireNonNull(operator); //@438
        ListIterator<E> li = listIterator(); //@439
        while (li.hasNext()) { //@440
            li.set(operator.apply(li.next())); //@441
        }
    }
    default List<E> reversed() {
        return ReverseOrderListView.of(this, true);
    }
    E set(int i, E e);
    int size();
    default void sort(Comparator<? super E> c) {
        Object[] a = toArray(); //@506
        Arrays.sort(a, (Comparator) c); //@507
        ListIterator<E> i = listIterator(); //@508
        for (int k = 0; k < a.length; k++) {
            i.next(); //@510
            i.set((E) a[k]); //@511
        }
    }
    List<E> subList(int a, int b);
    Object[] toArray();
    <T> T[] toArray(T[] a);
}
