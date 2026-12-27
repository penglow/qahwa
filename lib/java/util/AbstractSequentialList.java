package java.util;

public abstract class AbstractSequentialList<E> extends AbstractList<E> {
    protected AbstractSequentialList() { }
    public void add(int i, E e) {
        try {
            listIterator(i).add(e); //@148
        } catch (NoSuchElementException x) {
            throw outside(i); //@150
        }
    }
    public boolean addAll(int i, Collection<? extends E> c) {
        try {
            boolean changed = false;
            ListIterator<E> to = listIterator(i); //@217
            for (Iterator it = c.iterator(); it.hasNext(); ) { //@218
                E e = (E) it.next(); //@218
                to.add(e); //@219
                changed = true;
            }
            return changed;
        } catch (NoSuchElementException x) {
            throw outside(i); //@224
        }
    }
    public E get(int i) {
        try {
            return listIterator(i).next(); //@90
        } catch (NoSuchElementException x) {
            throw outside(i); //@92
        }
    }
    public Iterator<E> iterator() {
        return listIterator(); //@240
    }
    public abstract ListIterator<E> listIterator(int i);
    public E remove(int i) {
        try {
            ListIterator<E> it = listIterator(i); //@173
            E e = it.next(); //@174
            it.remove(); //@175
            return e;
        } catch (NoSuchElementException x) {
            throw outside(i); //@178
        }
    }
    public E set(int i, E e) {
        try {
            ListIterator<E> it = listIterator(i); //@117
            E old = it.next(); //@118
            it.set(e); //@119
            return old;
        } catch (NoSuchElementException x) {
            throw outside(i); //@122
        }
    }
    private static IndexOutOfBoundsException outside(int i) {
        return new IndexOutOfBoundsException("Index: " + i);
    }
}
