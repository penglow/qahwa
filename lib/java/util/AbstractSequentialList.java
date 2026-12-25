package java.util;

public abstract class AbstractSequentialList<E> extends AbstractList<E> {
    protected AbstractSequentialList() { }
    public void add(int i, E e) {
        listIterator(i).add(e); //@148
    }
    public boolean addAll(int i, Collection<? extends E> c) {
        boolean changed = false;
        ListIterator<E> to = listIterator(i); //@217
        for (Iterator it = c.iterator(); it.hasNext(); ) { //@218
            E e = (E) it.next(); //@218
            to.add(e); //@219
            changed = true;
        }
        return changed;
    }
    public E get(int i) {
        return listIterator(i).next(); //@90
    }
    public Iterator<E> iterator() {
        return listIterator(); //@240
    }
    public abstract ListIterator<E> listIterator(int i);
    public E remove(int i) {
        ListIterator<E> it = listIterator(i); //@173
        E e = it.next(); //@174
        it.remove(); //@175
        return e;
    }
    public E set(int i, E e) {
        ListIterator<E> it = listIterator(i); //@117
        E old = it.next(); //@118
        it.set(e); //@119
        return old;
    }
}
