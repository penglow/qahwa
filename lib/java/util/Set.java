package java.util;

public interface Set<E> extends Collection<E> {
    int size();
    boolean isEmpty();
    boolean contains(Object o);
    Iterator<E> iterator();
    Object[] toArray();
    <T> T[] toArray(T[] a);
    boolean add(E e);
    boolean remove(Object o);
    boolean containsAll(Collection<?> c);
    boolean addAll(Collection<? extends E> c);
    boolean retainAll(Collection<?> c);
    boolean removeAll(Collection<?> c);
    void clear();
    boolean equals(Object o);
    int hashCode();

    static <E> Set<E> of() {
        return new ImmutableCollections.SetN<E>(new Object[0]);
    }
    static <E> Set<E> of(E e1) {
        return new ImmutableCollections.Set12<E>(e1); //@470
    }
    static <E> Set<E> of(E e1, E e2) {
        return new ImmutableCollections.Set12<E>(e1, e2); //@487
    }
    static <E> Set<E> of(E e1, E e2, E e3) {
        return new ImmutableCollections.SetN<E>(new Object[] { e1, e2, e3 }); //@505
    }
    static <E> Set<E> of(E e1, E e2, E e3, E e4) {
        return new ImmutableCollections.SetN<E>(new Object[] { e1, e2, e3, e4 }); //@524
    }
    static <E> Set<E> of(E e1, E e2, E e3, E e4, E e5) {
        return new ImmutableCollections.SetN<E>(new Object[] { e1, e2, e3, e4, e5 }); //@544
    }
    static <E> Set<E> of(E e1, E e2, E e3, E e4, E e5, E e6) {
        return new ImmutableCollections.SetN<E>(new Object[] { e1, e2, e3, e4, e5, e6 }); //@565
    }
    static <E> Set<E> of(E e1, E e2, E e3, E e4, E e5, E e6, E e7) {
        return new ImmutableCollections.SetN<E>(new Object[] { e1, e2, e3, e4, e5, e6, e7 }); //@588
    }
    static <E> Set<E> of(E e1, E e2, E e3, E e4, E e5, E e6, E e7, E e8) {
        return new ImmutableCollections.SetN<E>(new Object[] { e1, e2, e3, e4, e5, e6, e7, e8 }); //@612
    }
    static <E> Set<E> of(E e1, E e2, E e3, E e4, E e5, E e6, E e7, E e8, E e9) {
        return new ImmutableCollections.SetN<E>(new Object[] { e1, e2, e3, e4, e5, e6, e7, e8, e9 }); //@637
    }
    static <E> Set<E> of(E e1, E e2, E e3, E e4, E e5, E e6, E e7, E e8, E e9, E e10) {
        return new ImmutableCollections.SetN<E>(new Object[] { e1, e2, e3, e4, e5, e6, e7, e8, e9, e10 }); //@663
    }
    static <E> Set<E> of(E... elements) {
        int n = elements.length; //@696
        if (n == 0) return Set.of();
        if (n == 1) return new ImmutableCollections.Set12<E>(elements[0]); //@702
        if (n == 2) return new ImmutableCollections.Set12<E>(elements[0], elements[1]); //@704
        return new ImmutableCollections.SetN<E>(elements); //@706
    }
    static <E> Set<E> copyOf(Collection<? extends E> coll) {
        if (coll.isEmpty()) return Set.of(); //@731
        if (coll instanceof ImmutableCollections.AbstractImmutableSet) return (Set<E>) coll;
        return (Set<E>) Set.of(new HashSet<E>(coll).toArray()); //@734
    }
}
