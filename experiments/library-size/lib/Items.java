package lib;

import java.util.Collection;
import java.util.Iterator;

/** Original implementation, from the public API documentation of ArrayList. */
public class Items<E> {
    Object[] data;
    int size;
    int changes;

    public Items() {
        data = new Object[10];
    }

    public Items(int capacity) {
        if (capacity < 0) {
            throw new IllegalArgumentException("Illegal Capacity: " + capacity);
        }
        data = new Object[capacity];
    }

    public int size() {
        return size;
    }

    public boolean isEmpty() {
        return size == 0;
    }

    void check(int i) {
        if (i < 0 || i >= size) {
            throw new IndexOutOfBoundsException("Index " + i + " out of bounds for length " + size);
        }
    }

    void grow(int needed) {
        if (needed > data.length) {
            Object[] bigger = new Object[Math.max(needed, data.length + (data.length >> 1) + 1)];
            System.arraycopy(data, 0, bigger, 0, size);
            data = bigger;
        }
    }

    @SuppressWarnings("unchecked")
    public E get(int i) {
        check(i);
        return (E) data[i];
    }

    @SuppressWarnings("unchecked")
    public E set(int i, E e) {
        check(i);
        E old = (E) data[i];
        data[i] = e;
        return old;
    }

    public boolean add(E e) {
        changes++;
        grow(size + 1);
        data[size] = e;
        size++;
        return true;
    }

    public void add(int i, E e) {
        if (i < 0 || i > size) {
            throw new IndexOutOfBoundsException("Index: " + i + ", Size: " + size);
        }
        changes++;
        grow(size + 1);
        System.arraycopy(data, i, data, i + 1, size - i);
        data[i] = e;
        size++;
    }

    public E remove(int i) {
        E old = get(i);
        changes++;
        size--;
        System.arraycopy(data, i + 1, data, i, size - i);
        data[size] = null;
        return old;
    }

    public boolean remove(Object o) {
        int i = indexOf(o);
        if (i < 0) {
            return false;
        }
        remove(i);
        return true;
    }

    public int indexOf(Object o) {
        for (int i = 0; i < size; i++) {
            if (o == null ? data[i] == null : o.equals(data[i])) {
                return i;
            }
        }
        return -1;
    }

    public boolean contains(Object o) {
        return indexOf(o) >= 0;
    }

    public void clear() {
        changes++;
        for (int i = 0; i < size; i++) {
            data[i] = null;
        }
        size = 0;
    }

    public boolean addAll(Collection<? extends E> c) {
        Object[] more = c.toArray();
        changes++;
        grow(size + more.length);
        System.arraycopy(more, 0, data, size, more.length);
        size += more.length;
        return more.length != 0;
    }

    public int hashCode() {
        int h = 1;
        for (int i = 0; i < size; i++) {
            Object o = data[i];
            h = 31 * h + (o == null ? 0 : o.hashCode());
        }
        return h;
    }

    public String toString() {
        Text t = new Text();
        t.append('[');
        for (int i = 0; i < size; i++) {
            if (i > 0) {
                t.append(", ");
            }
            t.append(data[i]);
        }
        return t.append(']').toString();
    }

    public Iterator<E> iterator() {
        return new Cursor<E>(this);
    }

    static final class Cursor<E> implements Iterator<E> {
        final Items<E> list;
        int next;
        int last;
        int expected;

        Cursor(Items<E> list) {
            this.list = list;
            last = -1;
            expected = list.changes;
        }

        public boolean hasNext() {
            return next != list.size;
        }

        public E next() {
            if (expected != list.changes) {
                throw new java.util.ConcurrentModificationException();
            }
            if (next >= list.size) {
                throw new java.util.NoSuchElementException();
            }
            last = next;
            next++;
            return list.get(last);
        }

        public void remove() {
            if (last < 0) {
                throw new IllegalStateException();
            }
            if (expected != list.changes) {
                throw new java.util.ConcurrentModificationException();
            }
            list.remove(last);
            next = last;
            last = -1;
            expected = list.changes;
        }
    }
}
